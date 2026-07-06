package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import com.example.payment.RazorpayPaymentManager
import com.example.analytics.AnalyticsHelper
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.viewmodel.AuthState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.Screen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.explore.ExploreScreen
import com.example.ui.screens.product.ProductDetailScreen
import com.example.ui.screens.cart.CartScreen
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.checkout.CheckoutScreen
import com.example.ui.screens.orders.OrderHistoryScreen
import com.example.ui.screens.wishlist.WishlistScreen
import com.example.ui.screens.tasbih.TasbihScreen
import com.example.ui.theme.ZafroxTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.CartViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.ProductViewModel
import com.example.ui.viewmodel.CheckoutViewModel
import com.example.ui.viewmodel.OrderViewModel
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.WishlistViewModel
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.mapSaver
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.BengaliStrings
import com.example.ui.theme.EnglishStrings
import com.example.data.remote.SupabaseManager
import io.github.jan.supabase.auth.handleDeeplinks
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.util.NetworkMonitor
import com.example.ui.screens.OfflineScreen


sealed class BottomNavItem(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Home : BottomNavItem("Home", Icons.Filled.Home, Icons.Outlined.Home)
    object Categories : BottomNavItem("Categories", Icons.Filled.GridView, Icons.Outlined.GridView)
    object Cart : BottomNavItem("Cart", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart)
    object Profile : BottomNavItem("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity(), PaymentResultListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AnalyticsHelper.initialize(applicationContext)
        com.example.notifications.NotificationHelper.createNotificationChannel(applicationContext)
        Checkout.preload(applicationContext)
        SupabaseManager.client.handleDeeplinks(intent)
        enableEdgeToEdge()
        setContent {
            MainApp()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        SupabaseManager.client.handleDeeplinks(intent)
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        RazorpayPaymentManager.onSuccess(razorpayPaymentId ?: "")
    }

    override fun onPaymentError(code: Int, response: String?) {
        RazorpayPaymentManager.onError(code, response ?: "")
    }
}

@Composable
fun MainApp() {
    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel()
    val cartViewModel: CartViewModel = viewModel()
    val authViewModel: AuthViewModel = viewModel()
    val wishlistViewModel: WishlistViewModel = viewModel()

    val isChecking by authViewModel.isChecking.collectAsState()
    val userProfile by authViewModel.userProfile.collectAsState()

    val currentLanguage = rememberSaveable { mutableStateOf(AppLanguage.EN) }
    val systemInDarkTheme = isSystemInDarkTheme()
    val manualDarkMode = rememberSaveable { mutableStateOf<Boolean?>(null) }
    val isDarkMode = manualDarkMode.value ?: systemInDarkTheme
    val strings = if (currentLanguage.value == AppLanguage.BN) BengaliStrings else EnglishStrings

    val context = LocalContext.current
    val networkMonitor = remember { NetworkMonitor(context) }
    val isOnline by networkMonitor.isOnline.collectAsState(initial = true)

    // Removed forced redirect to login screen to allow guest browsing.
    // Login can be initiated from Profile or when required for actions.
    
    if (isChecking && isOnline) {
        ZafroxTheme(darkTheme = isDarkMode) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        ZafroxTheme(darkTheme = isDarkMode) {
            if (!isOnline) {
                OfflineScreen(
                    onRetry = {
                        val connectivityManager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
                        val connected = capabilities?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                        if (!connected) {
                            android.widget.Toast.makeText(
                                context,
                                if (currentLanguage.value == AppLanguage.BN) "আপনি এখনও অফলাইনে আছেন" else "You are still offline",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
                return@ZafroxTheme
            }

            // Enforce mandatory login before showing the rest of the application
            if (userProfile == null) {
                LoginScreen(
                    viewModel = authViewModel,
                    onLoginSuccess = {
                        // User logged in, state updates to non-null and renders the main app.
                    },
                    onClose = {
                        // Login is mandatory, so there is no onClose/back action.
                    }
                )
                return@ZafroxTheme
            }

            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            LaunchedEffect(currentDestination) {
                currentDestination?.route?.let { route ->
                    val cleanRoute = route.substringAfterLast(".")
                        .substringBefore("?")
                        .substringBefore("/")
                        .substringBefore("{")
                    if (cleanRoute.isNotBlank()) {
                        AnalyticsHelper.logScreenView(cleanRoute, cleanRoute)
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    val bottomNavScreens = listOf(
                        BottomNavItem.Home,
                        BottomNavItem.Categories,
                        BottomNavItem.Cart,
                        BottomNavItem.Profile
                    )
                    
                    if (currentDestination?.hasRoute<Screen.Home>() == true || 
                        currentDestination?.hasRoute<Screen.Explore>() == true ||
                        currentDestination?.hasRoute<Screen.Cart>() == true ||
                        currentDestination?.hasRoute<Screen.Profile>() == true ||
                        currentDestination?.hasRoute<Screen.OrderHistory>() == true) {
                        
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            bottomNavScreens.forEach { item ->
                                val isSelected = when(item) {
                                    BottomNavItem.Home -> currentDestination.hasRoute<Screen.Home>()
                                    BottomNavItem.Categories -> currentDestination.hasRoute<Screen.Explore>()
                                    BottomNavItem.Cart -> currentDestination.hasRoute<Screen.Cart>()
                                    BottomNavItem.Profile -> currentDestination.hasRoute<Screen.Profile>() || currentDestination.hasRoute<Screen.OrderHistory>()
                                }
                                
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = {
                                        val route = when(item) {
                                            BottomNavItem.Home -> Screen.Home
                                            BottomNavItem.Categories -> Screen.Explore()
                                            BottomNavItem.Cart -> Screen.Cart
                                            BottomNavItem.Profile -> Screen.Profile
                                        }
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(if (isSelected) item.selectedIcon else item.unselectedIcon, contentDescription = item.title) },
                                    label = { 
                                        val label = when(item) {
                                            BottomNavItem.Home -> strings.home
                                            BottomNavItem.Categories -> strings.categories
                                            BottomNavItem.Cart -> strings.shoppingBag
                                            BottomNavItem.Profile -> strings.profile
                                        }
                                        Text(label, style = MaterialTheme.typography.labelSmall) 
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                        unselectedIconColor = Color.Gray,
                                        unselectedTextColor = Color.Gray
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home,
            modifier = Modifier.padding(
                bottom = innerPadding.calculateBottomPadding()
            )
        ) {
            composable<Screen.Home> {
                HomeScreen(
                    viewModel = homeViewModel,
                    wishlistViewModel = wishlistViewModel,
                    onProductClick = { id -> navController.navigate(Screen.ProductDetail(id)) },
                    onProfileClick = { navController.navigate(Screen.Profile) },
                    onCartClick = { navController.navigate(Screen.Cart) },
                    onWishlistClick = { navController.navigate(Screen.Wishlist) },
                    onCategoryClick = { category -> navController.navigate(Screen.Explore(category)) }
                )
            }
            composable<Screen.ProductDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.ProductDetail>()
                val productViewModel: ProductViewModel = viewModel()
                ProductDetailScreen(
                    productId = route.productId,
                    viewModel = productViewModel,
                    cartViewModel = cartViewModel,
                    wishlistViewModel = wishlistViewModel,
                    authViewModel = authViewModel,
                    onBack = { navController.popBackStack() },
                    onBuyNow = { navController.navigate(Screen.Checkout) },
                    onProductClick = { id -> navController.navigate(Screen.ProductDetail(id)) }
                )
            }
            composable<Screen.Wishlist> {
                WishlistScreen(
                    viewModel = wishlistViewModel,
                    cartViewModel = cartViewModel,
                    onProductClick = { id -> navController.navigate(Screen.ProductDetail(id)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable<Screen.Cart> {
                CartScreen(
                    viewModel = cartViewModel,
                    onBack = { navController.popBackStack() },
                    onCheckout = { navController.navigate(Screen.Checkout) }
                )
            }
            composable<Screen.Login> {
                LoginScreen(
                    viewModel = authViewModel,
                    onLoginSuccess = { 
                        navController.navigate(Screen.Home) {
                            popUpTo(Screen.Login) { inclusive = true }
                        }
                    },
                    onClose = {
                        navController.popBackStack()
                    }
                )
            }
            composable<Screen.Profile> {
                ProfileScreen(
                    viewModel = authViewModel,
                    onBack = { navController.popBackStack() },
                    onAdminClick = { navController.navigate(Screen.AdminDashboard) },
                    onLoginClick = { navController.navigate(Screen.Login) },
                    onOrdersClick = { navController.navigate(Screen.OrderHistory) },
                    onTasbihClick = { navController.navigate(Screen.Tasbih) },
                    onLanguageToggle = {
                        currentLanguage.value = if (currentLanguage.value == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                    },
                    currentLanguage = currentLanguage.value,
                    onThemeToggle = {
                        manualDarkMode.value = !(manualDarkMode.value ?: systemInDarkTheme)
                    },
                    isDarkMode = isDarkMode
                )
            }
            composable<Screen.Tasbih> {
                TasbihScreen(
                    onBack = { navController.popBackStack() }
                )
            }
            composable<Screen.Checkout> {
                val checkoutViewModel: CheckoutViewModel = viewModel()
                CheckoutScreen(
                    cartViewModel = cartViewModel,
                    authViewModel = authViewModel,
                    checkoutViewModel = checkoutViewModel,
                    onBack = { navController.popBackStack() },
                    onOrderSuccess = { 
                        cartViewModel.clearCart()
                        navController.popBackStack(Screen.Home, inclusive = false) 
                    }
                )
            }
            composable<Screen.OrderHistory> {
                val orderViewModel: OrderViewModel = viewModel()
                OrderHistoryScreen(
                    authViewModel = authViewModel,
                    orderViewModel = orderViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable<Screen.Explore> { backStackEntry ->
                val route = backStackEntry.toRoute<Screen.Explore>()
                ExploreScreen(
                    initialCategoryName = route.initialCategory,
                    viewModel = homeViewModel,
                    wishlistViewModel = wishlistViewModel,
                    onProductClick = { id -> navController.navigate(Screen.ProductDetail(id)) }
                )
            }
            composable<Screen.AdminDashboard> {
                val adminViewModel: AdminViewModel = viewModel()
                AdminDashboardScreen(
                    viewModel = adminViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            }
        }
    }
    }
}
