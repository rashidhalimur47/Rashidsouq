package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {
    @Serializable data object Home : Screen()
    @Serializable data class ProductDetail(val productId: Long) : Screen()
    @Serializable data object Cart : Screen()
    @Serializable data object Checkout : Screen()
    @Serializable data object Login : Screen()
    @Serializable data object Profile : Screen()
    @Serializable data object AdminDashboard : Screen()
    @Serializable data object OrderHistory : Screen()
    @Serializable data class Explore(val initialCategory: String? = null) : Screen()
    @Serializable data object Wishlist : Screen()
    @Serializable data object Tasbih : Screen()
}
