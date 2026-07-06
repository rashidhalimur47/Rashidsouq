package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import com.example.data.model.Product
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AdminState

import com.example.ui.theme.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showAddDialog by remember { mutableStateOf(false) }
    val adminState by viewModel.adminState.collectAsState()

    LaunchedEffect(adminState) {
        if (adminState is AdminState.Success) {
            showAddDialog = false
            viewModel.resetState()
        }
    }

    if (showAddDialog) {
        AddProductDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { viewModel.addProduct(it) },
            isLoading = adminState is AdminState.Loading
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.adminPanel, style = MaterialTheme.typography.headlineMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background, 
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Product")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(strings.totalSales, "₹২৫,০০০", Modifier.weight(1f))
                StatCard(strings.orders, "১২ টি", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(strings.management, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)

            Spacer(modifier = Modifier.height(16.dp))
            
            if (adminState is AdminState.Loading) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("ডেটাবেসে পণ্য যোগ করা হচ্ছে...", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            } else if (adminState is AdminState.Error) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        text = "ব্যর্থ হয়েছে! ত্রুটি: ${(adminState as AdminState.Error).message}\n(টিপস: অনুগ্রহ করে আপনার Supabase-এ products টেবিলটি এবং RLS পলিসি তৈরি করেছেন কি না চেক করুন)",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            
            AdminActionCard(strings.productList, Icons.Default.List) { /* View/Edit Products */ }
            AdminActionCard("স্যাম্পল প্রোডাক্টস ডেটাবেসে লোড করুন (Seed Database)", Icons.Default.CloudUpload) {
                viewModel.seedSampleProducts()
            }
            AdminActionCard(strings.orderList, Icons.Default.ShoppingCart) { /* View Orders */ }
            AdminActionCard(strings.users, Icons.Default.Person) { /* View Users */ }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, color = Color.Gray, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AdminActionCard(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Text(text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge, fontSize = 18.sp)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
        }
    }
}

@Composable
fun AddProductDialog(onDismiss: () -> Unit, onConfirm: (Product) -> Unit, isLoading: Boolean) {
    var nameEn by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Jaiynamaj") }
    var sizes by remember { mutableStateOf("") }
    var discountPercent by remember { mutableStateOf("") }
    var discountDays by remember { mutableStateOf("") }
    var imageUrls by remember { mutableStateOf(listOf("")) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("নতুন পণ্য আপলোড করুন (Upload Product)", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                AdminTextField("পণ্যের নাম / Product Name (English)", nameEn) { nameEn = it }
                AdminTextField("পণ্যের বিবরণ / Description", desc) { desc = it }
                AdminTextField("মূল্য / Price (₹)", price) { price = it }
                AdminTextField("স্টক সংখ্যা / Stock (Quantity)", stock) { stock = it }
                AdminTextField("ক্যাটাগরি / Category (e.g., Jaiynamaj, Tasbih, Atar)", category) { category = it }
                
                Spacer(modifier = Modifier.height(8.dp))
                Text("সাইজ নির্বাচন (ঐচ্ছিক - খালি রাখতে পারেন):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                AdminTextField("Available Sizes (e.g., M, L, XL, XXL or Standard)", sizes) { sizes = it }
                Text("টিপস: যদি কোনো পণ্যের সাইজ না থাকে (যেমন: আতর, টুপি বা তসবিহ), তবে এটি খালি রাখুন। ক্রেতারা সাইজ অপশন দেখতে পাবেন না।", style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(vertical = 4.dp))
                
                Spacer(modifier = Modifier.height(8.dp))
                AdminTextField("ডিসকাউন্ট পারসেন্ট / Discount % (e.g., 10)", discountPercent) { discountPercent = it }
                AdminTextField("ডিসকাউন্ট মেয়াদ / Duration in Days (e.g., 7)", discountDays) { discountDays = it }
                
                Spacer(modifier = Modifier.height(12.dp))
                Text("পণ্যের ছবিসমূহ / Product Images (একাধিক ছবি যোগ করুন):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                
                // Primary Image Field
                AdminTextField("প্রধান ছবি / Primary Image URL (Required)", imageUrls.getOrElse(0) { "" }) { url ->
                    val newList = imageUrls.toMutableList()
                    if (newList.isEmpty()) {
                        newList.add(url)
                    } else {
                        newList[0] = url
                    }
                    imageUrls = newList
                }
                
                // Additional Images Fields
                imageUrls.drop(1).forEachIndexed { index, url ->
                    val actualIndex = index + 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            AdminTextField("অতিরিক্ত ছবি / Image URL ${actualIndex + 1} (Optional)", url) { newUrl ->
                                val newList = imageUrls.toMutableList()
                                newList[actualIndex] = newUrl
                                imageUrls = newList
                            }
                        }
                        IconButton(
                            onClick = {
                                val newList = imageUrls.toMutableList()
                                newList.removeAt(actualIndex)
                                imageUrls = newList
                            },
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove Image", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { imageUrls = imageUrls + "" },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("আরেকটি ছবি যোগ করুন (Add More Image)", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val priceVal = price.toDoubleOrNull()
                    if (priceVal == null || priceVal <= 0) {
                        errorMessage = "অনুগ্রহ করে একটি সঠিক মূল্য দিন।"
                        return@Button
                    }
                    if (category.isBlank()) {
                        errorMessage = "ক্যাটাগরি দেওয়া আবশ্যক।"
                        return@Button
                    }
                    if (nameEn.isBlank()) {
                        errorMessage = "পণ্যের নাম দেওয়া আবশ্যক।"
                        return@Button
                    }
                    val primaryImage = imageUrls.getOrNull(0) ?: ""
                    if (primaryImage.isBlank()) {
                        errorMessage = "কমপক্ষে প্রধান ছবিটির URL দেওয়া আবশ্যক।"
                        return@Button
                    }
                    
                    val discountPercentInt = discountPercent.toIntOrNull() ?: 0
                    if (discountPercent.isNotEmpty() && (discountPercentInt < 0 || discountPercentInt > 100)) {
                        errorMessage = "ডিসকাউন্ট পারসেন্ট অবশ্যই ০ থেকে ১০০ এর মধ্যে হতে হবে।"
                        return@Button
                    }

                    errorMessage = null

                    // Build metadata string for description
                    val metadataBuilder = StringBuilder()
                    metadataBuilder.append("\n\n[METADATA]\n")
                    metadataBuilder.append("sizes=").append(sizes.trim()).append("\n")
                    metadataBuilder.append("discount_percent=").append(discountPercent.trim()).append("\n")
                    metadataBuilder.append("discount_days=").append(discountDays.trim()).append("\n")
                    
                    val additionalImagesList = imageUrls.drop(1)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    metadataBuilder.append("images=").append(additionalImagesList.joinToString(",")).append("\n")
                    metadataBuilder.append("[/METADATA]")

                    val finalDescription = desc + metadataBuilder.toString()

                    onConfirm(
                        Product(
                            name_bn = nameEn, // Default to English to satisfy DB constraint and avoid crashes
                            name_en = nameEn,
                            description = finalDescription,
                            price = priceVal,
                            stock = stock.toIntOrNull() ?: 0,
                            category = category,
                            image_url = primaryImage.ifBlank { null }
                        )
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isLoading) CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                else Text("আপলোড পণ্য", color = MaterialTheme.colorScheme.onPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", color = Color.Gray) }
        }
    )
}

@Composable
fun AdminTextField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color.Gray) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}
