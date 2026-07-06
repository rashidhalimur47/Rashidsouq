package com.example.ui.screens.product

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Product

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.example.ui.viewmodel.ProductViewModel
import com.example.ui.viewmodel.CartViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.theme.LocalAppStrings
import com.example.data.model.ProductReview
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextOverflow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: Long,
    viewModel: ProductViewModel,
    cartViewModel: CartViewModel,
    wishlistViewModel: com.example.ui.viewmodel.WishlistViewModel,
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onBuyNow: () -> Unit,
    onProductClick: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val product by viewModel.product.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val wishlistItems by wishlistViewModel.items.collectAsState()
    val isFavorite = product?.let { p -> wishlistItems.any { it.id == p.id } } ?: false
    val userProfile by authViewModel.userProfile.collectAsState()
    val isDeliveredToUser by viewModel.isDeliveredToUser.collectAsState()

    var selectedImageUrl by remember(productId) { mutableStateOf<String?>(null) }
    var selectedSize by remember(productId) { mutableStateOf<String?>(null) }

    LaunchedEffect(productId, userProfile) {
        viewModel.fetchProduct(productId)
        userProfile?.id?.let { userId ->
            viewModel.checkProductDeliveryStatus(userId, productId)
        }
    }

    LaunchedEffect(product) {
        product?.let { p ->
            if (selectedImageUrl == null) {
                selectedImageUrl = p.image_url
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.details, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    product?.let { p ->
                        IconButton(onClick = { wishlistViewModel.toggleWishlist(p) }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) Color.Red else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background, 
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            product?.let { p ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Add to Bag Button
                    OutlinedButton(
                        onClick = { cartViewModel.addToCart(p) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addToBag, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    // Buy Now Button
                    Button(
                        onClick = { 
                            cartViewModel.addToCart(p)
                            onBuyNow() 
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(strings.buyNow, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (product == null) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(strings.productNotFound, color = MaterialTheme.colorScheme.onBackground)
                }
            } else {
                product?.let { p ->
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 1. Beautiful Elevated Image Card with Clickable Thumbnail Gallery
                    val allImages = p.allImages
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = selectedImageUrl ?: p.image_url ?: R.drawable.img_placeholder_jaiynamaj_1782727665616,
                            contentDescription = p.safeNameEn,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (allImages.size > 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            allImages.forEach { imgUrl ->
                                val isSelected = selectedImageUrl == imgUrl
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedImageUrl = imgUrl }
                                ) {
                                    AsyncImage(
                                        model = imgUrl,
                                        contentDescription = "Thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2. Beautiful Elevated Info Card
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            // Category Tag & Stock Status Badges
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Category Badge
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = p.safeCategory,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Stock Status Badge
                                val isAvailable = p.safeStock > 0
                                Surface(
                                    color = if (isAvailable) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isAvailable) {
                                            if (strings.home == "Home") "In Stock (${p.safeStock})" else "স্টকে আছে (${p.safeStock})"
                                        } else {
                                            if (strings.home == "Home") "Out of Stock" else "স্টক খালি"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isAvailable) Color(0xFF2E7D32) else Color(0xFFC62828),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Product Title
                            val currentName = if (strings.home == "Home") p.safeNameEn else p.safeNameBn
                            Text(
                                text = currentName,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Price Tag with optional discount
                            val discountPercent = p.parsedDiscountPercent
                            val discountDays = p.parsedDiscountDays
                            
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (discountPercent > 0) {
                                    val discountedPrice = p.safePrice * (1.0 - (discountPercent / 100.0))
                                    Text(
                                        text = "₹${discountedPrice.toInt()}",
                                        style = MaterialTheme.typography.displayMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "₹${p.safePrice.toInt()}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                        ),
                                        color = Color.Gray,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = Color(0xFFFFEBEE),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "-$discountPercent%",
                                            color = Color(0xFFC62828),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "₹${p.safePrice.toInt()}",
                                        style = MaterialTheme.typography.displayMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            if (discountPercent > 0 && discountDays > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (strings.home == "Home") {
                                            "Discount active for next $discountDays days!"
                                        } else {
                                            "ডিসকাউন্ট অফার আরও $discountDays দিন থাকবে!"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            val sizesList = p.parsedSizes
                            if (sizesList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = if (strings.home == "Home") "Select Size:" else "সাইজ নির্বাচন করুন:",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    sizesList.forEach { size ->
                                        val isSelected = selectedSize == size
                                        Surface(
                                            modifier = Modifier
                                                .clickable { selectedSize = size }
                                                .border(
                                                    width = 2.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(8.dp)
                                                ),
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = size,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(16.dp))

                            // Description Section
                            Text(
                                text = strings.description,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = p.safeDescription,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 24.sp
                            )
                        }
                    }

                    // 3. Ratings & Reviews Card
                    val reviews by viewModel.reviews.collectAsState()
                    val context = LocalContext.current

                    // Local state to track which reviews have been liked by the user during this session
                    var likedReviews by remember { mutableStateOf(setOf<Long>()) }

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            // Title Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB300),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (strings.home == "Home") "Ratings & Reviews" else "রেটিংস ও রিভিউ",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Calculate statistics
                            val avgRating = if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average()
                            val formattedAvg = String.format(java.util.Locale.US, "%.1f", avgRating)
                            val totalReviewsCount = reviews.size

                            val ratingDistribution = IntArray(6) { 0 }
                            reviews.forEach { r ->
                                if (r.rating in 1..5) {
                                    ratingDistribution[r.rating]++
                                }
                            }

                            // Professional Rating Overview (Grid-like Row Layout)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left Side: Big Average Number
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (reviews.isEmpty()) "-" else formattedAvg,
                                        style = MaterialTheme.typography.displayLarge,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        val roundedAvg = Math.round(avgRating).toInt()
                                        for (i in 1..5) {
                                            Icon(
                                                imageVector = if (i <= roundedAvg) Icons.Filled.Star else Icons.Outlined.Star,
                                                contentDescription = null,
                                                tint = if (i <= roundedAvg) Color(0xFFFFB300) else Color.LightGray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (strings.home == "Home") "$totalReviewsCount reviews" else "${totalReviewsCount}টি রিভিউ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                // Right Side: Visual Rating distribution bars
                                Column(
                                    modifier = Modifier.weight(1.3f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (star in 5 downTo 1) {
                                        val count = ratingDistribution[star]
                                        val percentage = if (totalReviewsCount == 0) 0f else count.toFloat() / totalReviewsCount.toFloat()
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (strings.home == "Home") "$star ★" else "$star ★",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.width(24.dp)
                                            )
                                            LinearProgressIndicator(
                                                progress = percentage,
                                                color = Color(0xFFFFB300),
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .background(Color.Transparent, RoundedCornerShape(3.dp))
                                            )
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.Gray,
                                                modifier = Modifier.width(16.dp),
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }
                                }
                            }

                            if (userProfile != null && isDeliveredToUser) {
                                Spacer(modifier = Modifier.height(24.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                Spacer(modifier = Modifier.height(20.dp))

                                // --- Review Entry Form ---
                                Text(
                                    text = if (strings.home == "Home") "Share your experience" else "আপনার অভিজ্ঞতা শেয়ার করুন",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                
                                var selectedRating by remember { mutableStateOf(5) }
                                var commentText by remember { mutableStateOf("") }
                                var isSubmitting by remember { mutableStateOf(false) }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Dynamic Star Picker Row
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (strings.home == "Home") "Your overall rating:" else "আপনার রেটিং সিলেক্ট করুন:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        for (i in 1..5) {
                                            Icon(
                                                imageVector = if (i <= selectedRating) Icons.Filled.Star else Icons.Outlined.Star,
                                                contentDescription = "Rate $i stars",
                                                tint = if (i <= selectedRating) Color(0xFFFFB300) else Color.LightGray,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clickable { selectedRating = i }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    // dynamic friendly star quality indicator text
                                    val ratingQualityText = when (selectedRating) {
                                        5 -> if (strings.home == "Home") "Excellent! (অসাধারণ!)" else "চমৎকার! (অসাধারণ!)"
                                        4 -> if (strings.home == "Home") "Very Good (খুব ভালো)" else "খুব ভালো (Very Good)"
                                        3 -> if (strings.home == "Home") "Average (মোটামুটি)" else "মোটামুটি (Average)"
                                        2 -> if (strings.home == "Home") "Poor (ভালো না)" else "ভালো না (Poor)"
                                        else -> if (strings.home == "Home") "Terrible (খুবই খারাপ)" else "খুবই খারাপ (Terrible)"
                                    }
                                    Text(
                                        text = ratingQualityText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                OutlinedTextField(
                                    value = commentText,
                                    onValueChange = { commentText = it },
                                    label = { Text(if (strings.home == "Home") "Write review details..." else "রিভিউ এর বিস্তারিত লিখুন...") },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 4,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        if (commentText.isBlank()) {
                                            Toast.makeText(context, strings.emptyCommentError, Toast.LENGTH_SHORT).show()
                                        } else {
                                            isSubmitting = true
                                            val newReview = ProductReview(
                                                product_id = productId,
                                                user_id = userProfile!!.id,
                                                user_name = userProfile!!.name,
                                                rating = selectedRating,
                                                comment = commentText
                                            )
                                            viewModel.submitReview(newReview) { success ->
                                                isSubmitting = false
                                                if (success) {
                                                    Toast.makeText(context, strings.reviewSubmitted, Toast.LENGTH_SHORT).show()
                                                    commentText = ""
                                                    selectedRating = 5
                                                } else {
                                                    Toast.makeText(context, "রিভিউ জমা দিতে ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                    } else {
                                        Text(strings.submitReview, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(20.dp))

                            // --- List of Reviews ---
                            Text(
                                text = if (strings.home == "Home") "All Reviews (${reviews.size})" else "সব রিভিউ (${reviews.size}টি)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            if (reviews.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.noReviews,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.Gray,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                reviews.forEach { r ->
                                    val isLiked = likedReviews.contains(r.id ?: r.hashCode().toLong())
                                    
                                    // Professional custom review item card
                                    ElevatedCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.elevatedCardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                                        ),
                                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Initials Avatar with dynamic background color based on name
                                                val avatarColor = remember(r.user_name) {
                                                    val colors = listOf(
                                                        Color(0xFFE57373), Color(0xFFF06292), Color(0xFFBA68C8), Color(0xFF9575CD),
                                                        Color(0xFF7986CB), Color(0xFF64B5F6), Color(0xFF4FC3F7), Color(0xFF4DB6AC),
                                                        Color(0xFF81C784), Color(0xFFAED581), Color(0xFFD4E157), Color(0xFFFFD54F),
                                                        Color(0xFFFFB74D), Color(0xFFFF8A65)
                                                    )
                                                    val code = Math.abs(r.user_name.hashCode())
                                                    colors[code % colors.size]
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .background(avatarColor, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = r.user_name.firstOrNull()?.uppercase()?.toString() ?: "U",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.titleMedium
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(12.dp))

                                                // Name, verified buyer and ratings
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = r.user_name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        // Verified Buyer Badge
                                                        Surface(
                                                            color = Color(0xFFE8F5E9),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = Color(0xFF2E7D32),
                                                                    modifier = Modifier.size(10.dp)
                                                                )
                                                                Text(
                                                                    text = if (strings.home == "Home") "Verified" else "যাচাইকৃত ক্রেতা",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = Color(0xFF2E7D32),
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 8.sp
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(2.dp))

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                                            for (i in 1..5) {
                                                                Icon(
                                                                    imageVector = if (i <= r.rating) Icons.Filled.Star else Icons.Outlined.Star,
                                                                    contentDescription = null,
                                                                    tint = if (i <= r.rating) Color(0xFFFFB300) else Color.LightGray,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                            }
                                                        }
                                                        
                                                        val displayDate = r.created_at?.substringBefore("T") ?: ""
                                                        if (displayDate.isNotEmpty()) {
                                                            Text(
                                                                text = displayDate,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color.Gray
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Review Text
                                            Text(
                                                text = r.comment ?: "",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 20.sp
                                            )

                                            Spacer(modifier = Modifier.height(12.dp))

                                            // Helpful / Like Button Action Row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                // Dynamic text for helpfulness count
                                                val likesCount = if (isLiked) 1 else 0
                                                val helpfulText = if (isLiked) {
                                                    if (strings.home == "Home") "You found this helpful" else "আপনি এটিকে সাহায্যকারী মনে করেছেন"
                                                } else {
                                                    if (likesCount > 0) {
                                                        if (strings.home == "Home") "$likesCount found this helpful" else "$likesCount জন এটিকে সাহায্যকারী মনে করেছেন"
                                                    } else {
                                                        if (strings.home == "Home") "Was this review helpful?" else "এই রিভিউটি কি সাহায্য করেছে?"
                                                    }
                                                }

                                                Text(
                                                    text = helpfulText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isLiked) MaterialTheme.colorScheme.primary else Color.Gray,
                                                    fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Normal
                                                )

                                                // Upvote thumbs-up button
                                                TextButton(
                                                    onClick = {
                                                        val rId = r.id ?: r.hashCode().toLong()
                                                        likedReviews = if (likedReviews.contains(rId)) {
                                                            likedReviews - rId
                                                        } else {
                                                            likedReviews + rId
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Helpful",
                                                        modifier = Modifier.size(12.dp),
                                                        tint = if (isLiked) MaterialTheme.colorScheme.primary else Color.Gray
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isLiked) {
                                                            if (strings.home == "Home") "Helpful" else "ধন্যবাদ"
                                                        } else {
                                                            if (strings.home == "Home") "Helpful?" else "হ্যাঁ"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isLiked) MaterialTheme.colorScheme.primary else Color.Gray,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Related Products Section
                    val relatedProducts by viewModel.relatedProducts.collectAsState()
                    if (relatedProducts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = if (strings.home == "Home") "Related Products" else "একই ক্যাটাগরির অন্যান্য পণ্য",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                        ) {
                            items(relatedProducts) { relatedProduct ->
                                val isRelFavorite = wishlistItems.any { it.id == relatedProduct.id }
                                RelatedProductCard(
                                    product = relatedProduct,
                                    isFavorite = isRelFavorite,
                                    onFavoriteToggle = { wishlistViewModel.toggleWishlist(relatedProduct) },
                                    onClick = { onProductClick(relatedProduct.id!!) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun RelatedProductCard(
    product: Product,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currentName = if (strings.home == "Home") product.safeNameEn else product.safeNameBn
    ElevatedCard(
        modifier = modifier
            .width(160.dp)
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, Color(0xFF2E7D32).copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                 AsyncImage(
                    model = product.image_url ?: R.drawable.img_placeholder_jaiynamaj_1782727665616,
                    contentDescription = product.safeNameEn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onFavoriteToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50))
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Color.Red else Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = currentName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = product.safeCategory,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val discountPercent = product.parsedDiscountPercent
                    if (discountPercent > 0) {
                        val discountedPrice = product.safePrice * (1.0 - (discountPercent / 100.0))
                        Column {
                            Text(
                                text = "₹${discountedPrice.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Black
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "₹${product.safePrice.toInt()}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                    ),
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "-$discountPercent%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFC62828),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "₹${product.safePrice.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Black
                        )
                    }
                    
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Add to cart",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
