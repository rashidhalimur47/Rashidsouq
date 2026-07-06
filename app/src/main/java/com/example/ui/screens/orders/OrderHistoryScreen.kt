package com.example.ui.screens.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Order
import com.example.ui.viewmodel.OrderViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.theme.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderHistoryScreen(
    authViewModel: AuthViewModel,
    orderViewModel: OrderViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val userProfile by authViewModel.userProfile.collectAsState()
    val orders by orderViewModel.orders.collectAsState()
    val isLoading by orderViewModel.isLoading.collectAsState()

    var orderToCancel by remember { mutableStateOf<Order?>(null) }
    var isCancelling by remember { mutableStateOf(false) }

    LaunchedEffect(userProfile) {
        userProfile?.id?.let { userId ->
            orderViewModel.fetchMyOrders(userId)
        }
    }

    if (orderToCancel != null) {
        CancelOrderDialog(
            order = orderToCancel!!,
            onDismiss = { orderToCancel = null },
            onConfirm = { reason ->
                isCancelling = true
                userProfile?.id?.let { userId ->
                    orderViewModel.cancelOrder(orderToCancel!!.id!!, userId) { success, _ ->
                        isCancelling = false
                        if (success) {
                            orderToCancel = null
                        }
                    }
                }
            },
            isLoading = isCancelling
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.myOrders, style = MaterialTheme.typography.headlineMedium) },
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
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (isLoading && orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (orders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(strings.noOrders, color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(orders) { order ->
                    OrderCard(order = order, onCancelOrder = { orderToCancel = it })
                }
            }
        }
    }
}

data class StepInfo(val label: String, val statusValue: String, val stepIndex: Int)

@Composable
fun OrderCard(order: Order, onCancelOrder: (Order) -> Unit) {
    val strings = LocalAppStrings.current
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${strings.orderNumber} ${order.id}", 
                    color = MaterialTheme.colorScheme.onSurface, 
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = order.created_at?.split("T")?.firstOrNull() ?: "", 
                    color = Color.Gray, 
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${strings.total} ₹${order.total.toInt()}", 
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                StatusChip(order.status)
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ট্র্যাকিং আইডি (Tracking ID):",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = order.trackingId,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))
            
            // Beautiful Order Progress Stepper (Feature 5)
            OrderTrackingStepper(order.status)

            if (order.status == "Pending") {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onCancelOrder(order) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel Order",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "অর্ডার বাতিল করুন",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
fun OrderTrackingStepper(currentStatus: String) {
    if (currentStatus == "Cancelled") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Cancel,
                contentDescription = "Cancelled",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "অর্ডারটি বাতিল করা হয়েছে",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "এই অর্ডারের ট্র্যাকিং বন্ধ করা হয়েছে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
            )
        }
        return
    }

    val strings = LocalAppStrings.current
    val steps = listOf(
        StepInfo(strings.statusOrdered, "Pending", 0),
        StepInfo(strings.statusProcessing, "Confirmed", 1),
        StepInfo(strings.statusShipped, "Shipped", 2),
        StepInfo(strings.statusDelivered, "Delivered", 3)
    )

    val currentStepIndex = when (currentStatus) {
        "Pending" -> 0
        "Confirmed", "Processing" -> 1
        "Shipped" -> 2
        "Delivered" -> 3
        else -> 0
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.04f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = strings.orderStatus,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, step ->
                val isCompleted = index <= currentStepIndex
                val isActive = index == currentStepIndex

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Horizontal connector line (drawn behind the circles)
                        if (index < steps.lastIndex) {
                            val lineCompleted = index < currentStepIndex
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(3.dp)
                                    .background(
                                        if (lineCompleted) MaterialTheme.colorScheme.primary 
                                        else Color.LightGray.copy(alpha = 0.5f)
                                    )
                                    .align(Alignment.CenterEnd)
                            )
                        }
                        if (index > 0) {
                            val lineCompleted = index <= currentStepIndex
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(3.dp)
                                    .background(
                                        if (lineCompleted) MaterialTheme.colorScheme.primary 
                                        else Color.LightGray.copy(alpha = 0.5f)
                                    )
                                    .align(Alignment.CenterStart)
                            )
                        }

                        // Stepper Circle node
                        Surface(
                            shape = CircleShape,
                            color = if (isCompleted) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.4f),
                            modifier = Modifier.size(if (isActive) 26.dp else 20.dp),
                            border = if (isActive) BorderStroke(3.dp, MaterialTheme.colorScheme.primaryContainer) else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isCompleted) {
                                    Text(
                                        text = "✓",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = if (isActive) 12.sp else 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        text = "${index + 1}",
                                        color = Color.Gray,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        color = if (isActive) MaterialTheme.colorScheme.primary 
                                else if (isCompleted) MaterialTheme.colorScheme.onSurface 
                                else Color.Gray,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StatusChip(status: String) {
    val color = when (status) {
        "Pending" -> Color(0xFFFFB300)
        "Confirmed", "Processing" -> Color(0xFF00ACC1)
        "Shipped" -> Color(0xFF1E88E5)
        "Delivered" -> Color(0xFF43A047)
        "Cancelled" -> Color(0xFFE53935)
        else -> Color.Gray
    }
    Surface(
        color = color.copy(alpha = 0.12f),
        contentColor = color,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = status, 
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), 
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CancelOrderDialog(
    order: Order,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit,
    isLoading: Boolean
) {
    var selectedReason by remember { mutableStateOf("") }
    var confirmationText by remember { mutableStateOf("") }
    var countdownSeconds by remember { mutableStateOf(5) }
    
    LaunchedEffect(Unit) {
        while (countdownSeconds > 0) {
            kotlinx.coroutines.delay(1000)
            countdownSeconds--
        }
    }

    val reasons = listOf(
        "ভুল পণ্য অর্ডার করেছি",
        "অন্য কোথাও কম দামে পেয়েছি",
        "ডেলিভারি পেতে দেরি হচ্ছে",
        "অর্ডারটি আর প্রয়োজন নেই",
        "অন্যান্য"
    )

    val targetConfirmationPhrase = "বাতিল করুন"
    val isFormValid = selectedReason.isNotEmpty() && 
                      confirmationText.trim() == targetConfirmationPhrase && 
                      countdownSeconds == 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "অর্ডার বাতিলকরণ নিশ্চিত করুন",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "আপনি কি নিশ্চিতভাবে অর্ডার #${order.id} বাতিল করতে চান? বাতিল করার পর এই প্রক্রিয়াটি আর ফেরত আনা যাবে না।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "বাতিল করার কারণ নির্বাচন করুন:",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "নিশ্চিত করতে নিচে হুবহু \"$targetConfirmationPhrase\" টাইপ করুন:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = confirmationText,
                    onValueChange = { confirmationText = it },
                    placeholder = { Text("এখানে লিখুন...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                if (countdownSeconds > 0) {
                    Text(
                        text = "দয়া করে অপেক্ষা করুন: $countdownSeconds সেকেন্ড",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedReason) },
                enabled = isFormValid && !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onError, strokeWidth = 2.dp)
                } else {
                    Text("নিশ্চিত বাতিল করুন")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("ফিরে যান")
            }
        }
    )
}
