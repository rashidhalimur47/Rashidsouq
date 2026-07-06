package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.model.Product
import com.example.analytics.AnalyticsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CartItemState(
    val product: Product,
    val quantity: Int
)

class CartViewModel : ViewModel() {
    private val _items = MutableStateFlow<List<CartItemState>>(emptyList())
    val items = _items.asStateFlow()

    val totalAmount: Double
        get() = _items.value.sumOf { it.product.safePrice * it.quantity }

    fun addToCart(product: Product) {
        AnalyticsHelper.logAddToCart(
            productId = product.id.toString(),
            productName = product.safeNameEn,
            price = product.safePrice,
            category = product.category ?: "Unknown"
        )
        _items.update { currentItems ->
            val existing = currentItems.find { it.product.id == product.id }
            if (existing != null) {
                currentItems.map { 
                    if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it 
                }
            } else {
                currentItems + CartItemState(product, 1)
            }
        }
    }

    fun removeFromCart(productId: Long) {
        val item = _items.value.find { it.product.id == productId }
        item?.let {
            AnalyticsHelper.logRemoveFromCart(
                productId = it.product.id.toString(),
                productName = it.product.safeNameEn
            )
        }
        _items.update { it.filter { item -> item.product.id != productId } }
    }

    fun updateQuantity(productId: Long, increase: Boolean) {
        _items.update { currentItems ->
            currentItems.map { 
                if (it.product.id == productId) {
                    val newQty = if (increase) it.quantity + 1 else it.quantity - 1
                    it.copy(quantity = newQty.coerceAtLeast(1))
                } else it
            }
        }
    }

    fun clearCart() {
        _items.value = emptyList()
    }
}
