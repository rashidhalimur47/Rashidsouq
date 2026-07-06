package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.repository.SupabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class CheckoutState {
    object Idle : CheckoutState()
    object Loading : CheckoutState()
    object Success : CheckoutState()
    data class Error(val message: String) : CheckoutState()
}

class CheckoutViewModel(private val repository: SupabaseRepository = SupabaseRepository()) : ViewModel() {
    private val _checkoutState = MutableStateFlow<CheckoutState>(CheckoutState.Idle)
    val checkoutState = _checkoutState.asStateFlow()

    fun placeOrder(userId: String, total: Double, paymentMethod: String, items: List<CartItemState>) {
        viewModelScope.launch {
            _checkoutState.value = CheckoutState.Loading
            try {
                val order = Order(
                    user_id = userId,
                    total = total,
                    payment_method = paymentMethod,
                    status = "Pending"
                )
                val orderItems = items.map { 
                    OrderItem(
                        product_id = it.product.id!!,
                        quantity = it.quantity,
                        price = it.product.safePrice,
                        order_id = null
                    )
                }
                repository.createOrder(order, orderItems)
                _checkoutState.value = CheckoutState.Success
            } catch (e: Exception) {
                _checkoutState.value = CheckoutState.Error(e.message ?: "Failed to place order")
            }
        }
    }
}
