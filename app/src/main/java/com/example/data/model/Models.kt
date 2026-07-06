package com.example.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val role: String = "user",
    val phone: String? = null,
    val address: String? = null,
    val house_no: String? = null,
    val street: String? = null,
    val city: String? = null,
    val state: String? = null,
    val pincode: String? = null
)

@Serializable
data class Product(
    val id: Long? = null,
    val name_bn: String? = "",
    val name_en: String? = "",
    val description: String? = "",
    val price: Double? = 0.0,
    val stock: Int? = 0,
    val category: String? = "",
    val image_url: String? = null
) {
    val safeNameBn: String get() = name_bn ?: ""
    val safeNameEn: String get() = name_en ?: ""
    val safeDescription: String get() = cleanDescription
    val safePrice: Double get() = price ?: 0.0
    val safeStock: Int get() = stock ?: 0
    val safeCategory: String get() = category ?: ""

    val parsedSizes: List<String> get() {
        val desc = description ?: ""
        val startIndex = desc.indexOf("[METADATA]")
        if (startIndex == -1) return emptyList()
        val metaSection = desc.substring(startIndex)
        val match = Regex("sizes=(.*?)(?:\n|$)").find(metaSection)
        return match?.groupValues?.get(1)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    val parsedDiscountPercent: Int get() {
        val desc = description ?: ""
        val startIndex = desc.indexOf("[METADATA]")
        if (startIndex == -1) return 0
        val metaSection = desc.substring(startIndex)
        val match = Regex("discount_percent=(.*?)(?:\n|$)").find(metaSection)
        return match?.groupValues?.get(1)?.trim()?.toIntOrNull() ?: 0
    }

    val parsedDiscountDays: Int get() {
        val desc = description ?: ""
        val startIndex = desc.indexOf("[METADATA]")
        if (startIndex == -1) return 0
        val metaSection = desc.substring(startIndex)
        val match = Regex("discount_days=(.*?)(?:\n|$)").find(metaSection)
        return match?.groupValues?.get(1)?.trim()?.toIntOrNull() ?: 0
    }

    val parsedAdditionalImages: List<String> get() {
        val desc = description ?: ""
        val startIndex = desc.indexOf("[METADATA]")
        if (startIndex == -1) return emptyList()
        val metaSection = desc.substring(startIndex)
        val match = Regex("images=(.*?)(?:\n|$)").find(metaSection)
        return match?.groupValues?.get(1)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    val cleanDescription: String get() {
        val desc = description ?: ""
        val index = desc.indexOf("[METADATA]")
        return if (index != -1) {
            desc.substring(0, index).trim()
        } else {
            desc
        }
    }

    val allImages: List<String> get() {
        val list = mutableListOf<String>()
        image_url?.let { if (it.isNotBlank()) list.add(it) }
        list.addAll(parsedAdditionalImages)
        return list
    }
}

@Serializable
data class CartItem(
    val id: Long? = null,
    val user_id: String,
    val product_id: Long,
    val quantity: Int
)

@Serializable
data class Order(
    val id: Long? = null,
    val user_id: String,
    val total: Double,
    val status: String = "Pending",
    val payment_method: String,
    val created_at: String? = null
) {
    val trackingId: String get() = "TRK-${(id ?: 0L) + 382900L}-${user_id.take(4).uppercase()}"
}

@Serializable
data class OrderItem(
    val id: Long? = null,
    val order_id: Long? = null,
    val product_id: Long,
    val quantity: Int,
    val price: Double
)

@Serializable
data class ProductReview(
    val id: Long? = null,
    val product_id: Long,
    val user_id: String,
    val user_name: String,
    val rating: Int,
    val comment: String? = "",
    val created_at: String? = null
)

@Serializable
data class UserAddress(
    val id: Long? = null,
    val user_id: String,
    val name: String,
    val phone: String,
    val house_no: String,
    val street: String,
    val city: String,
    val state: String,
    val pincode: String,
    val is_default: Boolean = false,
    val created_at: String? = null
) {
    val displayFull: String get() = "$house_no, $street, $city, $state - $pincode"
}

@Serializable
data class HeroBanner(
    val id: Long? = null,
    val title: String? = "",
    val subtitle: String? = "",
    val image_url: String? = "",
    val category: String? = null
)

