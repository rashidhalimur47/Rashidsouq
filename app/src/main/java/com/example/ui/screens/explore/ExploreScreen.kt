package com.example.ui.screens.explore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Product
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.HomeViewModel
import com.example.analytics.AnalyticsHelper

data class ExploreCategory(val id: String, val nameRes: (com.example.ui.theme.AppStrings) -> String, val imageRes: Int)

enum class SortOption(val labelBn: String, val labelEn: String) {
    DEFAULT("সরাসরি", "Default"),
    PRICE_LOW_HIGH("কম-বেশি", "Price: Low-High"),
    PRICE_HIGH_LOW("বেশি-কম", "Price: High-Low"),
    NEWEST("নতুন", "Newest")
}

enum class PriceFilter(val labelBn: String, val labelEn: String) {
    ALL("সব", "All"),
    UNDER_1000("< ১০০০", "< 1000"),
    BETWEEN_1000_5000("১০০০-৫০০০", "1000-5000"),
    OVER_5000("> ৫০০০", "> 5000")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    initialCategoryName: String? = null,
    viewModel: HomeViewModel,
    wishlistViewModel: com.example.ui.viewmodel.WishlistViewModel,
    onProductClick: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val wishlistItems by wishlistViewModel.items.collectAsState()
    
    // Define the list of categories with their specific IDs, labels, and icons
    val categories = remember {
        listOf(
            ExploreCategory("jaiynamaj", { it.catJaiynamaj }, R.drawable.ic_cat_jaiynamaj_teal_1782781875000_1782781914191),
            ExploreCategory("tasbih", { it.catTasbih }, R.drawable.ic_cat_tasbih_teal_1782781875001_1782781930439),
            ExploreCategory("ator", { it.catAtor }, R.drawable.ic_cat_ator_teal_1782781875002_1782781941499),
            ExploreCategory("clothing", { it.catClothing }, R.drawable.ic_cat_clothing_teal_1782781875003_1782781954747),
            ExploreCategory("cap", { it.catCap }, R.drawable.ic_cat_cap_teal_1782781875004_1782781965900),
            ExploreCategory("book", { it.catBook }, R.drawable.ic_cat_book_teal_1782781875005_1782781976889)
        )
    }

    // Determine the initially selected category based on passed parameter or default
    val initialId = remember(initialCategoryName) {
        if (initialCategoryName != null) {
            val matched = categories.find { cat ->
                val enName = cat.id // "jaiynamaj" etc
                val matchesEnglish = enName.equals(initialCategoryName, ignoreCase = true) ||
                                     initialCategoryName.contains(enName, ignoreCase = true)
                
                // Get the Bengali string for this category
                val bnName = when (enName) {
                    "jaiynamaj" -> "জায়নামাজ"
                    "tasbih" -> "তসবিহ"
                    "ator" -> "আতর"
                    "clothing" -> "পোশাক"
                    "cap" -> "টুপি"
                    "book" -> "বই"
                    else -> ""
                }
                
                matchesEnglish || 
                (bnName.isNotEmpty() && (initialCategoryName.contains(bnName) || bnName.contains(initialCategoryName))) ||
                // Also handle spelling variant of জায়নামাজ
                (enName == "jaiynamaj" && (initialCategoryName.contains("জায়নামাজ") || initialCategoryName.contains("জায়নামাজ")))
            }
            // Fallback match check
            matched?.id ?: when {
                initialCategoryName.contains("জায়নামাজ") || initialCategoryName.contains("জায়নামাজ") || initialCategoryName.contains("Jaiynamaj", true) -> "jaiynamaj"
                initialCategoryName.contains("তসবিহ") || initialCategoryName.contains("Tasbih", true) -> "tasbih"
                initialCategoryName.contains("আতর") || initialCategoryName.contains("Ator", true) -> "ator"
                initialCategoryName.contains("পোশাক") || initialCategoryName.contains("Clothing", true) -> "clothing"
                initialCategoryName.contains("টুপি") || initialCategoryName.contains("Cap", true) -> "cap"
                initialCategoryName.contains("বই") || initialCategoryName.contains("Book", true) -> "book"
                else -> "jaiynamaj"
            }
        } else {
            "jaiynamaj"
        }
    }

    var selectedCategoryId by remember { mutableStateOf(initialId) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSortOption by remember { mutableStateOf(SortOption.DEFAULT) }
    var selectedPriceFilter by remember { mutableStateOf(PriceFilter.ALL) }

    val products by viewModel.products.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    val sortedAndFilteredProducts = remember(products, selectedSortOption, selectedPriceFilter) {
        var list = products

        // Price filtering
        list = when (selectedPriceFilter) {
            PriceFilter.ALL -> list
            PriceFilter.UNDER_1000 -> list.filter { it.safePrice < 1000 }
            PriceFilter.BETWEEN_1000_5000 -> list.filter { it.safePrice in 1000.0..5000.0 }
            PriceFilter.OVER_5000 -> list.filter { it.safePrice > 5000 }
        }

        // Sorting
        when (selectedSortOption) {
            SortOption.DEFAULT -> list
            SortOption.PRICE_LOW_HIGH -> list.sortedBy { it.safePrice }
            SortOption.PRICE_HIGH_LOW -> list.sortedByDescending { it.safePrice }
            SortOption.NEWEST -> list.sortedByDescending { it.id ?: 0L }
        }
    }

    // Map selected category ID to exact Bengali Category string stored in the Database
    val dbCategory = remember(selectedCategoryId) {
        when (selectedCategoryId) {
            "jaiynamaj" -> "জায়নামাজ"
            "tasbih" -> "তসবিহ"
            "ator" -> "আতর"
            "clothing" -> "পোশাক"
            "cap" -> "টুপি"
            "book" -> "বই"
            else -> "জায়নামাজ"
        }
    }

    // Trigger product fetch whenever selected category or search changes
    LaunchedEffect(dbCategory, searchQuery) {
        viewModel.fetchProducts(dbCategory, searchQuery)
        if (searchQuery.trim().isNotBlank()) {
            AnalyticsHelper.logSearch(searchQuery.trim())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Simple elegant top-bar with custom padding
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.categories,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // Global Search bar inside Categories Screen
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchPlaceholder, color = Color.Gray, fontSize = 14.sp) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(24.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Split view: Left Sidebar (Categories) + Right Grid (Products)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Left Sidebar - Category Selection
            LazyColumn(
                modifier = Modifier
                    .width(90.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(categories) { category ->
                    val isSelected = category.id == selectedCategoryId
                    val activeColor = MaterialTheme.colorScheme.primary
                    val inactiveColor = MaterialTheme.colorScheme.onBackground
                    
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedCategoryId = category.id }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) activeColor.copy(alpha = 0.15f) else Color.Transparent,
                            border = if (isSelected) BorderStroke(2.dp, activeColor) else BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.4f)),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Image(
                                painter = painterResource(id = category.imageRes),
                                contentDescription = category.nameRes(strings),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(if (isSelected) 3.dp else 0.dp)
                                    .clip(CircleShape)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        Text(
                            text = category.nameRes(strings),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (isSelected) activeColor else inactiveColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }
            }

            // Divider between sidebar and products list
            VerticalDivider(color = Color.LightGray.copy(alpha = 0.15f))

            // Right Pane - Products List Grid with Sorting and Filtering Header
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                // Sorting & Filtering Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    // Row 1: Sorting
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SortOption.values().forEach { option ->
                            val isSelected = selectedSortOption == option
                            val label = if (strings.home == "Home") option.labelEn else option.labelBn
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { selectedSortOption = option }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Row 2: Price range filter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PriceFilter.values().forEach { filter ->
                            val isSelected = selectedPriceFilter == filter
                            val label = if (strings.home == "Home") filter.labelEn else filter.labelBn
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.secondary else Color.LightGray.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .clickable { selectedPriceFilter = filter }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else if (error != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.fetchProducts(dbCategory, searchQuery) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Retry")
                            }
                        }
                    } else if (sortedAndFilteredProducts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(strings.noProducts, color = Color.Gray, textAlign = TextAlign.Center)
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(sortedAndFilteredProducts) { product ->
                                val isFavorite = wishlistItems.any { it.id == product.id }
                                ExploreProductCard(
                                    product = product,
                                    isFavorite = isFavorite,
                                    onFavoriteToggle = { wishlistViewModel.toggleWishlist(product) },
                                    onClick = { onProductClick(product.id!!) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExploreProductCard(
    product: Product,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currentName = if (strings.home == "Home") product.safeNameEn else product.safeNameBn
    
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, Color(0xFF2E7D32).copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        .padding(4.dp)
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
                Text(
                    text = product.safeCategory,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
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
                                style = MaterialTheme.typography.bodyMedium,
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Black
                        )
                    }
                    
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Add",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
