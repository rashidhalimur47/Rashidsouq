package com.example.data.repository

import com.example.data.model.*
import com.example.data.remote.SupabaseManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order as SupabaseOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseRepository {

    // --- Auth ---
    suspend fun signUp(email: String, pass: String, name: String) = withContext(Dispatchers.IO) {
        SupabaseManager.auth.signUpWith(Email) {
            this.email = email
            password = pass
            data = buildJsonObject { put("name", name) }
        }
        
        // After signup, attempt to create the user profile record in the public.profiles table
        // This helps avoid the "table not found" or missing profile issues later.
        try {
            val user = SupabaseManager.auth.currentUserOrNull()
            if (user != null) {
                val profile = UserProfile(
                    id = user.id,
                    name = name,
                    email = email,
                    role = "user"
                )
                SupabaseManager.db.from("profiles").upsert(profile) {
                    onConflict = "id"
                }
            }
        } catch (e: Exception) {
            // Ignore insert error if it fails (e.g. email confirmation required or RLS)
            // The synthetic profile fallback in getUserProfile will handle it
        }
    }

    suspend fun signIn(email: String, pass: String) = withContext(Dispatchers.IO) {
        SupabaseManager.auth.signInWith(Email) {
            this.email = email
            password = pass
        }
    }

    suspend fun signInWithGoogle() = withContext(Dispatchers.IO) {
        SupabaseManager.auth.signInWith(Google)
    }

    suspend fun sendOtp(email: String) = withContext(Dispatchers.IO) {
        SupabaseManager.auth.signInWith(OTP) {
            this.email = email
        }
    }

    suspend fun verifyOtp(email: String, token: String) = withContext(Dispatchers.IO) {
        SupabaseManager.auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL,
            email = email,
            token = token
        )
    }

    suspend fun resetPassword(email: String) = withContext(Dispatchers.IO) {
        SupabaseManager.auth.resetPasswordForEmail(email = email)
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        SupabaseManager.auth.signOut()
    }

    suspend fun deleteAccountByEmail(email: String) = withContext(Dispatchers.IO) {
        try {
            // Find the profile first to get the user ID
            val profile = SupabaseManager.db.from("profiles").select {
                filter { eq("email", email) }
            }.decodeSingleOrNull<UserProfile>()
            
            if (profile != null) {
                // Delete user addresses
                try {
                    SupabaseManager.db.from("user_addresses").delete {
                        filter { eq("user_id", profile.id) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                // Delete orders
                try {
                    SupabaseManager.db.from("orders").delete {
                        filter { eq("user_id", profile.id) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                // Delete profile
                SupabaseManager.db.from("profiles").delete {
                    filter { eq("id", profile.id) }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    suspend fun syncOldIdData(oldId: String, newId: String) = withContext(Dispatchers.IO) {
        if (oldId == newId || oldId.isBlank() || newId.isBlank()) return@withContext
        // 1. Sync user addresses
        try {
            SupabaseManager.db.from("user_addresses").update(
                buildJsonObject {
                    put("user_id", newId)
                }
            ) {
                filter { eq("user_id", oldId) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Sync orders
        try {
            SupabaseManager.db.from("orders").update(
                buildJsonObject {
                    put("user_id", newId)
                }
            ) {
                filter { eq("user_id", oldId) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun syncOldIdDataByEmail(email: String, newId: String) = withContext(Dispatchers.IO) {
        if (email.isBlank() || newId.isBlank()) return@withContext
        try {
            val oldProfiles = SupabaseManager.db.from("profiles").select {
                filter { eq("email", email) }
            }.decodeList<UserProfile>().filter { it.id != newId }
            
            for (oldProfile in oldProfiles) {
                syncOldIdData(oldId = oldProfile.id, newId = newId)
                try {
                    SupabaseManager.db.from("profiles").delete {
                        filter { eq("id", oldProfile.id) }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getUserProfile(): UserProfile? = withContext(Dispatchers.IO) {
        try {
            val user = SupabaseManager.auth.currentUserOrNull() ?: return@withContext null
            
            // Check if profile with user.id already exists
            val existingProfile = SupabaseManager.db.from("profiles").select {
                filter { eq("id", user.id) }
            }.decodeSingleOrNull<UserProfile>()

            if (existingProfile != null) {
                // If there is any old profile under the same email, sync its data to user.id
                if (!user.email.isNullOrBlank()) {
                    syncOldIdDataByEmail(user.email!!, user.id)
                }
                return@withContext existingProfile
            } else {
                // Profile under user.id doesn't exist yet. Let's see if we can find an old profile by email.
                val emailStr = user.email
                var mergedProfile: UserProfile? = null
                if (!emailStr.isNullOrBlank()) {
                    try {
                        val profileByEmail = SupabaseManager.db.from("profiles").select {
                            filter { eq("email", emailStr) }
                        }.decodeList<UserProfile>().firstOrNull { it.id != user.id }
                        
                        if (profileByEmail != null) {
                            // We found an old profile. Let's migrate/sync its data!
                            mergedProfile = UserProfile(
                                id = user.id,
                                email = emailStr,
                                name = profileByEmail.name,
                                role = profileByEmail.role,
                                phone = profileByEmail.phone,
                                address = profileByEmail.address,
                                house_no = profileByEmail.house_no,
                                street = profileByEmail.street,
                                city = profileByEmail.city,
                                state = profileByEmail.state,
                                pincode = profileByEmail.pincode
                            )
                            syncOldIdData(oldId = profileByEmail.id, newId = user.id)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                val finalProfile = mergedProfile ?: UserProfile(
                    id = user.id,
                    email = user.email ?: "",
                    name = user.userMetadata?.get("name")?.toString()?.replace("\"", "") ?: user.userMetadata?.get("full_name")?.toString()?.replace("\"", "") ?: "User",
                    role = "user"
                )

                try {
                    SupabaseManager.db.from("profiles").upsert(finalProfile) {
                        onConflict = "id"
                    }
                } catch (e: Exception) {
                    // Ignore upsert errors
                }
                return@withContext finalProfile
            }
        } catch (e: Exception) {
            // If table doesn't exist or query fails, return a synthetic profile from auth metadata
            val user = SupabaseManager.auth.currentUserOrNull() ?: return@withContext null
            UserProfile(
                id = user.id,
                email = user.email ?: "",
                name = user.userMetadata?.get("name")?.toString()?.replace("\"", "") ?: user.userMetadata?.get("full_name")?.toString()?.replace("\"", "") ?: "User",
                role = "user"
            )
        }
    }

    suspend fun updateUserProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        SupabaseManager.db.from("profiles").upsert(profile) {
            onConflict = "id"
        }
    }

    // --- Products ---
    suspend fun getProducts(category: String? = null, search: String? = null): List<Product> = withContext(Dispatchers.IO) {
        val categorySynonyms = when (category?.lowercase()?.trim()) {
            "jaiynamaj", "জায়নামাজ", "জায়নামাজ", "jaynamaj", "janamaz" -> listOf("জায়নামাজ", "জায়নামাজ", "jaiynamaj", "jaynamaj", "janamaz")
            "tasbih", "তসবিহ", "tasbeeh" -> listOf("তসবিহ", "tasbih", "tasbeeh")
            "ator", "আতর", "attar" -> listOf("আতর", "ator", "attar")
            "clothing", "পোশাক", "poshak" -> listOf("পোশাক", "clothing", "poshak")
            "cap", "টুপি", "tupi" -> listOf("টুপি", "cap", "tupi")
            "book", "বই", "boi" -> listOf("বই", "book", "boi")
            else -> category?.let { listOf(it) } ?: emptyList()
        }
        SupabaseManager.db.from("products").select {
            filter {
                if (categorySynonyms.isNotEmpty()) {
                    or {
                        categorySynonyms.forEach { synonym ->
                            ilike("category", synonym)
                        }
                    }
                }
                if (!search.isNullOrBlank()) {
                    or {
                        ilike("name_bn", "%$search%")
                        ilike("name_en", "%$search%")
                    }
                }
            }
            order(column = "created_at", order = SupabaseOrder.DESCENDING)
        }.decodeList<Product>()
    }

    suspend fun addProduct(product: Product) = withContext(Dispatchers.IO) {
        SupabaseManager.db.from("products").insert(product)
    }

    suspend fun getProductById(id: Long): Product? = withContext(Dispatchers.IO) {
        SupabaseManager.db.from("products").select {
            filter { eq("id", id) }
        }.decodeList<Product>().firstOrNull()
    }

    suspend fun getHeroBanners(): List<HeroBanner> = withContext(Dispatchers.IO) {
        try {
            SupabaseManager.db.from("hero_banners").select {
                order(column = "id", order = SupabaseOrder.ASCENDING)
            }.decodeList<HeroBanner>()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    // --- Orders ---
    suspend fun createOrder(order: com.example.data.model.Order, items: List<OrderItem>) = withContext(Dispatchers.IO) {
        val insertedOrder = SupabaseManager.db.from("orders").insert(order) {
            select()
        }.decodeSingle<com.example.data.model.Order>()
        
        val itemsWithId = items.map { it.copy(order_id = insertedOrder.id) }
        SupabaseManager.db.from("order_items").insert(itemsWithId)
    }

    suspend fun getMyOrders(userId: String): List<com.example.data.model.Order> = withContext(Dispatchers.IO) {
        SupabaseManager.db.from("orders").select {
            filter { eq("user_id", userId) }
            order(column = "created_at", order = SupabaseOrder.DESCENDING)
        }.decodeList<com.example.data.model.Order>()
    }

    suspend fun cancelOrder(orderId: Long) = withContext(Dispatchers.IO) {
        SupabaseManager.db.from("orders").update(
            buildJsonObject {
                put("status", "Cancelled")
            }
        ) {
            filter { eq("id", orderId) }
        }
    }

    // --- Reviews ---
    private val memoryReviews = mutableListOf<ProductReview>()

    suspend fun getProductReviews(productId: Long): List<ProductReview> = withContext(Dispatchers.IO) {
        try {
            SupabaseManager.db.from("product_reviews").select {
                filter { eq("product_id", productId) }
                order(column = "created_at", order = SupabaseOrder.DESCENDING)
            }.decodeList<ProductReview>()
        } catch (e: Exception) {
            e.printStackTrace()
            memoryReviews.filter { it.product_id == productId }
        }
    }

    suspend fun submitProductReview(review: ProductReview) = withContext(Dispatchers.IO) {
        try {
            SupabaseManager.db.from("product_reviews").insert(review)
        } catch (e: Exception) {
            e.printStackTrace()
            val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
            memoryReviews.add(0, review.copy(created_at = dateFormat.format(java.util.Date())))
        }
    }

    // --- User Addresses ---
    private val memoryAddresses = mutableListOf<UserAddress>()

    suspend fun getUserAddresses(userId: String): List<UserAddress> = withContext(Dispatchers.IO) {
        try {
            SupabaseManager.db.from("user_addresses").select {
                filter { eq("user_id", userId) }
                order(column = "created_at", order = SupabaseOrder.DESCENDING)
            }.decodeList<UserAddress>()
        } catch (e: Exception) {
            e.printStackTrace()
            memoryAddresses.filter { it.user_id == userId }
        }
    }

    suspend fun saveUserAddress(address: UserAddress) = withContext(Dispatchers.IO) {
        try {
            if (address.id != null) {
                SupabaseManager.db.from("user_addresses").update(address) {
                    filter { eq("id", address.id) }
                }
            } else {
                SupabaseManager.db.from("user_addresses").insert(address)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            if (address.id != null) {
                val index = memoryAddresses.indexOfFirst { it.id == address.id }
                if (index != -1) {
                    memoryAddresses[index] = address
                }
            } else {
                val newId = (memoryAddresses.maxOfOrNull { it.id ?: 0L } ?: 0L) + 1L
                memoryAddresses.add(0, address.copy(id = newId))
            }
        }
    }

    suspend fun deleteUserAddress(addressId: Long) = withContext(Dispatchers.IO) {
        try {
            SupabaseManager.db.from("user_addresses").delete {
                filter { eq("id", addressId) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            memoryAddresses.removeAll { it.id == addressId }
        }
    }

    suspend fun isProductDeliveredToUser(userId: String, productId: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            // 1. Get all delivered orders of this user
            val deliveredOrders = SupabaseManager.db.from("orders").select {
                filter {
                    eq("user_id", userId)
                    eq("status", "Delivered")
                }
            }.decodeList<com.example.data.model.Order>()

            if (deliveredOrders.isEmpty()) return@withContext false

            val deliveredOrderIds = deliveredOrders.mapNotNull { it.id }.toSet()
            if (deliveredOrderIds.isEmpty()) return@withContext false

            // 2. Fetch all order_items for this product_id
            val matchedItems = SupabaseManager.db.from("order_items").select {
                filter {
                    eq("product_id", productId)
                }
            }.decodeList<OrderItem>()

            // 3. See if any matched item belongs to a delivered order of this user
            matchedItems.any { item -> deliveredOrderIds.contains(item.order_id) }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
