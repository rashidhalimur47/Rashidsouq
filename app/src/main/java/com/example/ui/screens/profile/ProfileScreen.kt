package com.example.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import com.example.ui.viewmodel.AuthViewModel

import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.AppLanguage

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.analytics.AnalyticsHelper
import com.example.data.model.UserProfile
import com.example.data.model.UserAddress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onAdminClick: () -> Unit,
    onLoginClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onTasbihClick: () -> Unit,
    onLanguageToggle: () -> Unit = {},
    currentLanguage: AppLanguage = AppLanguage.BN,
    onThemeToggle: () -> Unit = {},
    isDarkMode: Boolean = true
) {
    val userProfile by viewModel.userProfile.collectAsState()
    val isLoggedIn = userProfile != null
    val isAdmin = true // Set to true for development/testing so any user can populate and manage products!
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showAddressDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    if (showAddressDialog && userProfile != null) {
        AddressManagementDialog(
            viewModel = viewModel,
            onDismiss = { showAddressDialog = false }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(strings.settings, color = MaterialTheme.colorScheme.primary) },
            text = {
                Column {
                    Text("Zafrox App", style = MaterialTheme.typography.titleMedium)
                    Text("Version 1.0.0", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Managed by Rashid Zafrox Team", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text(strings.ok)
                }
            }
        )
    }

    if (showNotificationDialog) {
        var fcmTokenText by remember { mutableStateOf("Loading...") }
        
        androidx.compose.runtime.LaunchedEffect(showNotificationDialog) {
            com.example.notifications.NotificationHelper.getFcmToken { token ->
                fcmTokenText = token
            }
        }

        AlertDialog(
            onDismissRequest = { showNotificationDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.NotificationsActive, 
                        contentDescription = null, 
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.notifications, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Status:", fontWeight = FontWeight.SemiBold)
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (hasNotificationPermission) 
                                    MaterialTheme.colorScheme.primaryContainer 
                                else 
                                    MaterialTheme.colorScheme.errorContainer
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (hasNotificationPermission) strings.permissionGranted else strings.permissionDenied,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasNotificationPermission) 
                                    MaterialTheme.colorScheme.onPrimaryContainer 
                                else 
                                    MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    if (!hasNotificationPermission && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.requestPermission)
                        }
                    }

                    Button(
                        onClick = {
                            com.example.notifications.NotificationHelper.sendLocalNotification(
                                context = context,
                                title = "Zafrox Luxury Store 🎒",
                                message = "Your premium shopping companion is ready. Check out new arrivals now!"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.sendTestNotification)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.fcmToken, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            androidx.compose.foundation.text.selection.SelectionContainer {
                                Text(
                                    text = fcmTokenText,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                )
                            }
                        }
                        Text(
                            text = "You can copy this token to test push notifications directly from your Firebase console.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Gray
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationDialog = false }) {
                    Text(strings.ok)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.profile, style = MaterialTheme.typography.headlineMedium) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // User Info
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(60.dp), tint = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(userProfile?.name ?: strings.guestUser, style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(userProfile?.email ?: "", color = Color.Gray, style = MaterialTheme.typography.bodyLarge)

            Spacer(modifier = Modifier.height(32.dp))

            ProfileMenuItem(strings.myOrders, Icons.Default.List) { onOrdersClick() }
            ProfileMenuItem(strings.deliveryAddress, Icons.Default.LocationOn) { 
                if (isLoggedIn) showAddressDialog = true else onLoginClick()
            }
            ProfileMenuItem(strings.tasbihCounter, Icons.Default.Star) { 
                onTasbihClick()
            }
            ProfileMenuItem(strings.settings, Icons.Default.Settings) { 
                showSettingsDialog = true
            }
            ProfileMenuItem(strings.notifications, Icons.Default.Notifications) { 
                showNotificationDialog = true
            }
            ProfileMenuItem(strings.legalPolicy, Icons.Default.Info) { 
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://zafrox.netlify.app/"))
                    context.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            ProfileMenuItem(
                text = "${strings.currentLanguage}: ${if (currentLanguage == AppLanguage.BN) "বাংলা" else "English"}", 
                icon = Icons.Default.Language
            ) {
                onLanguageToggle()
            }

            ProfileMenuItem(
                text = "${strings.theme}: ${if (isDarkMode) strings.dark else strings.light}", 
                icon = if (isDarkMode) Icons.Default.Brightness4 else Icons.Default.BrightnessHigh
            ) {
                onThemeToggle()
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { 
                    if (isLoggedIn) viewModel.signOut() else onLoginClick() 
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (isLoggedIn) Color.Red else MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = if (isLoggedIn) strings.logout else strings.login,
                    color = if (isLoggedIn) Color.White else MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }


        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressManagementDialog(
    viewModel: AuthViewModel,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val addresses by viewModel.addresses.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    
    var showForm by remember { mutableStateOf(false) }
    
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var houseNo by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (showForm) strings.addNewAddress else strings.deliveryAddress,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showForm) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phoneNumber) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = houseNo, onValueChange = { houseNo = it }, label = { Text(strings.houseNo) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text(strings.streetAddress) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(strings.city) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text(strings.state) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text(strings.pinCode) }, modifier = Modifier.fillMaxWidth())
                } else {
                    if (addresses.isEmpty()) {
                        Text(
                            text = if (strings.home == "Home") "No saved addresses yet." else "এখনো কোনো সংরক্ষিত ঠিকানা নেই।",
                            color = Color.Gray,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        addresses.forEach { addr ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(addr.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text(addr.phone, color = Color.Gray, style = MaterialTheme.typography.labelMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(addr.displayFull, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { viewModel.deleteAddress(addr.id!!) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                    
                    Button(
                        onClick = { showForm = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.addNewAddress)
                    }
                }
            }
        },
        confirmButton = {
            if (showForm) {
                Button(
                    onClick = {
                        if (name.isNotBlank() && phone.isNotBlank() && city.isNotBlank() && state.isNotBlank() && pincode.isNotBlank()) {
                            val newAddr = UserAddress(
                                user_id = userProfile?.id ?: "",
                                name = name,
                                phone = phone,
                                house_no = houseNo,
                                street = street,
                                city = city,
                                state = state,
                                pincode = pincode,
                                is_default = false
                            )
                            viewModel.saveAddress(newAddr) { success ->
                                if (success) {
                                    showForm = false
                                    name = ""
                                    phone = ""
                                    houseNo = ""
                                    street = ""
                                    city = ""
                                    state = ""
                                    pincode = ""
                                }
                            }
                        }
                    },
                    enabled = name.isNotBlank() && phone.isNotBlank() && city.isNotBlank() && state.isNotBlank() && pincode.isNotBlank()
                ) {
                    Text(strings.save)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(strings.ok)
                }
            }
        },
        dismissButton = {
            if (showForm) {
                TextButton(onClick = { showForm = false }) {
                    Text(strings.cancel)
                }
            } else {
                null
            }
        }
    )
}

@Composable
fun ProfileMenuItem(text: String, icon: ImageVector, textColor: Color = MaterialTheme.colorScheme.onBackground, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (textColor == MaterialTheme.colorScheme.onBackground) MaterialTheme.colorScheme.onBackground else textColor, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(text, color = textColor, style = MaterialTheme.typography.bodyLarge, fontSize = 18.sp)
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant, thickness = 0.5.dp)
}
