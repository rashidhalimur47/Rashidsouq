package com.example.ui.screens.checkout

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserAddress
import com.example.payment.RazorpayPaymentManager
import com.example.payment.RazorpayResult
import com.example.analytics.AnalyticsHelper
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CartItemState
import com.example.ui.viewmodel.CartViewModel
import com.example.ui.viewmodel.CheckoutState
import com.example.ui.viewmodel.CheckoutViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cartViewModel: CartViewModel,
    authViewModel: AuthViewModel,
    checkoutViewModel: CheckoutViewModel,
    onBack: () -> Unit,
    onOrderSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    
    val userProfile by authViewModel.userProfile.collectAsState()
    val cartItems by cartViewModel.items.collectAsState()
    val totalAmount = cartViewModel.totalAmount
    val checkoutState by checkoutViewModel.checkoutState.collectAsState()
    val savedAddresses by authViewModel.addresses.collectAsState()

    var selectedAddressId by remember { mutableStateOf<Long?>(null) }
    var showAddAddressDialog by remember { mutableStateOf(false) }

    var promoInput by remember { mutableStateOf("") }
    var discountAmount by remember { mutableStateOf(0.0) }
    var appliedPromoCode by remember { mutableStateOf<String?>(null) }
    var promoMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // Pair(Message, isSuccess)

    val finalTotal = (totalAmount - discountAmount).coerceAtLeast(0.0)

    var name by remember { mutableStateOf(userProfile?.name ?: "") }
    var phone by remember { mutableStateOf(userProfile?.phone ?: "") }
    var houseNo by remember { mutableStateOf(userProfile?.house_no ?: "") }
    var street by remember { mutableStateOf(userProfile?.street ?: "") }
    var city by remember { mutableStateOf(userProfile?.city ?: "") }
    var state by remember { mutableStateOf(userProfile?.state ?: "") }
    var pincode by remember { mutableStateOf(userProfile?.pincode ?: "") }

    var selectedPaymentMethod by remember { mutableStateOf("COD") } // "COD" or "RAZORPAY"

    // Auto select first address as default when loaded
    LaunchedEffect(savedAddresses) {
        if (savedAddresses.isNotEmpty() && selectedAddressId == null) {
            val defaultAddr = savedAddresses.firstOrNull { it.is_default } ?: savedAddresses.first()
            selectedAddressId = defaultAddr.id
            name = defaultAddr.name
            phone = defaultAddr.phone
            houseNo = defaultAddr.house_no
            street = defaultAddr.street
            city = defaultAddr.city
            state = defaultAddr.state
            pincode = defaultAddr.pincode
        }
    }

    LaunchedEffect(checkoutState) {
        if (checkoutState is CheckoutState.Success) {
            AnalyticsHelper.logPurchase(
                transactionId = "TXN_${System.currentTimeMillis()}",
                totalValue = finalTotal,
                paymentMethod = selectedPaymentMethod
            )
            onOrderSuccess()
        }
    }

    // Listen to Razorpay Payment results
    LaunchedEffect(Unit) {
        AnalyticsHelper.logBeginCheckout(totalAmount, cartItems.size)
        
        RazorpayPaymentManager.paymentResult.collect { result ->
            when (result) {
                is RazorpayResult.Success -> {
                    userProfile?.id?.let { userId ->
                        checkoutViewModel.placeOrder(userId, finalTotal, "Razorpay (ID: ${result.paymentId})", cartItems)
                    }
                }
                is RazorpayResult.Error -> {
                    Toast.makeText(context, "Payment Failed: ${result.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    if (showAddAddressDialog) {
        AddCheckoutAddressDialog(
            userId = userProfile?.id ?: "",
            onDismiss = { showAddAddressDialog = false },
            onSave = { newAddress ->
                authViewModel.saveAddress(newAddress) { success ->
                    if (success) {
                        showAddAddressDialog = false
                        Toast.makeText(context, strings.addressSaved, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.checkout, style = MaterialTheme.typography.headlineMedium) },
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
        bottomBar = {
            Button(
                onClick = { 
                    userProfile?.id?.let { userId ->
                        if (selectedPaymentMethod == "RAZORPAY") {
                            try {
                                val co = com.razorpay.Checkout()
                                val razorpayKey = if (com.example.BuildConfig.RAZORPAY_KEY_ID.isNotBlank() && !com.example.BuildConfig.RAZORPAY_KEY_ID.contains("dummy")) {
                                    com.example.BuildConfig.RAZORPAY_KEY_ID
                                } else {
                                    "rzp_test_pPlU1W1EorEor4" // Standard Razorpay test key
                                }
                                co.setKeyID(razorpayKey)
                                val options = org.json.JSONObject()
                                options.put("name", "Rashid Zafrox")
                                options.put("description", "Order Payment")
                                options.put("theme.color", "#008080")
                                options.put("currency", "INR")
                                options.put("amount", (finalTotal * 100).toInt()) // paise
                                options.put("prefill.email", userProfile?.email ?: "")
                                options.put("prefill.contact", phone.ifBlank { userProfile?.phone ?: "" })
                                
                                co.open(activity, options)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error launching Razorpay: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            checkoutViewModel.placeOrder(userId, finalTotal, "COD", cartItems)
                        }
                    }
                },
                enabled = checkoutState !is CheckoutState.Loading && userProfile != null && name.isNotBlank() && phone.isNotBlank() && city.isNotBlank() && state.isNotBlank() && pincode.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (checkoutState is CheckoutState.Loading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                } else {
                    Text("${strings.confirmOrder} (₹${finalTotal.toInt()})", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (userProfile == null) {
                Text(strings.orderLoginPrompt, color = Color.Red)
            }

            if (checkoutState is CheckoutState.Error) {
                Text((checkoutState as CheckoutState.Error).message, color = Color.Red)
            }

            // Delivery Address Section (Feature 7)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.deliveryInfo, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                TextButton(onClick = { showAddAddressDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addNewAddress, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (savedAddresses.isEmpty()) {
                OutlinedCard(
                    onClick = { showAddAddressDialog = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(strings.selectAddressPrompt, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showAddAddressDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(strings.addNewAddress)
                        }
                    }
                }
            } else {
                savedAddresses.forEach { addr ->
                    val isSelected = selectedAddressId == addr.id
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                selectedAddressId = addr.id
                                name = addr.name
                                phone = addr.phone
                                houseNo = addr.house_no
                                street = addr.street
                                city = addr.city
                                state = addr.state
                                pincode = addr.pincode
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedAddressId = addr.id
                                    name = addr.name
                                    phone = addr.phone
                                    houseNo = addr.house_no
                                    street = addr.street
                                    city = addr.city
                                    state = addr.state
                                    pincode = addr.pincode
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(addr.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(addr.phone, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(addr.displayFull, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { authViewModel.deleteAddress(addr.id!!) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(16.dp))

            // Payment Methods Section (Feature 6)
            Text(strings.paymentMethod, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(12.dp))
            
            // COD option
            val isCod = selectedPaymentMethod == "COD"
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCod) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, if (isCod) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPaymentMethod = "COD" }
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = isCod, 
                        onClick = { selectedPaymentMethod = "COD" }, 
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(strings.cashOnDelivery, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(if (strings.home == "Home") "Pay with cash on delivery" else "ডেলিভারি পাওয়ার পর ক্যাশ পেমেন্ট করুন", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Razorpay option
            val isRazorpay = selectedPaymentMethod == "RAZORPAY"
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isRazorpay) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, if (isRazorpay) MaterialTheme.colorScheme.primary else Color.LightGray.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPaymentMethod = "RAZORPAY" }
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = isRazorpay, 
                        onClick = { selectedPaymentMethod = "RAZORPAY" }, 
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(strings.paymentRazorpay, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(strings.cardUpiMbanking, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }
            }

            // Interactive Promo Code Section
            Spacer(modifier = Modifier.height(32.dp))
            Text(strings.promoCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(12.dp))

            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = promoInput,
                            onValueChange = { promoInput = it },
                            placeholder = { Text(if (strings.home == "Home") "e.g. SOUQ10, EID20" else "যেমন- SOUQ10, EID20", color = Color.Gray, fontSize = 14.sp) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = {
                                val trimmed = promoInput.trim().uppercase()
                                when (trimmed) {
                                    "SOUQ10" -> {
                                        discountAmount = totalAmount * 0.10
                                        appliedPromoCode = trimmed
                                        promoMessage = strings.promoApplied to true
                                    }
                                    "EID20" -> {
                                        discountAmount = totalAmount * 0.20
                                        appliedPromoCode = trimmed
                                        promoMessage = strings.promoApplied to true
                                    }
                                    "WELCOME" -> {
                                        if (totalAmount >= 100) {
                                            discountAmount = 50.0
                                            appliedPromoCode = trimmed
                                            promoMessage = strings.promoApplied to true
                                        } else {
                                            discountAmount = 0.0
                                            appliedPromoCode = null
                                            promoMessage = (if (strings.home == "Home") "Min order ₹100 required" else "ন্যূনতম অর্ডার ₹১০০ প্রয়োজন") to false
                                        }
                                    }
                                    else -> {
                                        discountAmount = 0.0
                                        appliedPromoCode = null
                                        promoMessage = strings.invalidPromo to false
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(strings.apply)
                        }
                    }

                    promoMessage?.let { (msg, isSuccess) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = msg,
                            color = if (isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    if (appliedPromoCode != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "★ $appliedPromoCode Applied",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Price Summary Section
            Spacer(modifier = Modifier.height(32.dp))
            Text(if (strings.home == "Home") "Order Summary" else "অর্ডার বিবরণ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(12.dp))

            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(if (strings.home == "Home") "Subtotal" else "উপ-মোট", color = Color.Gray)
                        Text("₹${totalAmount.toInt()}", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                    }
                    
                    if (discountAmount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.promoDiscount, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                            Text("- ₹${discountAmount.toInt()}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (strings.home == "Home") "Total Amount" else "মোট পরিশোধযোগ্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("₹${finalTotal.toInt()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCheckoutAddressDialog(
    userId: String,
    onDismiss: () -> Unit,
    onSave: (UserAddress) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var houseNo by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addNewAddress, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phoneNumber) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = houseNo, onValueChange = { houseNo = it }, label = { Text(strings.houseNo) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text(strings.streetAddress) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(strings.city) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text(strings.state) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text(strings.pinCode) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank() && city.isNotBlank() && state.isNotBlank() && pincode.isNotBlank()) {
                        onSave(
                            UserAddress(
                                user_id = userId,
                                name = name,
                                phone = phone,
                                house_no = houseNo,
                                street = street,
                                city = city,
                                state = state,
                                pincode = pincode,
                                is_default = false
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && phone.isNotBlank() && city.isNotBlank() && state.isNotBlank() && pincode.isNotBlank()
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
