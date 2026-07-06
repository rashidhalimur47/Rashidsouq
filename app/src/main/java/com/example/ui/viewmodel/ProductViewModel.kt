package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.repository.SupabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductViewModel(private val repository: SupabaseRepository = SupabaseRepository()) : ViewModel() {
    private val _product = MutableStateFlow<Product?>(null)
    val product = _product.asStateFlow()

    private val _relatedProducts = MutableStateFlow<List<Product>>(emptyList())
    val relatedProducts = _relatedProducts.asStateFlow()

    private val _reviews = MutableStateFlow<List<ProductReview>>(emptyList())
    val reviews = _reviews.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isDeliveredToUser = MutableStateFlow(false)
    val isDeliveredToUser = _isDeliveredToUser.asStateFlow()

    fun checkProductDeliveryStatus(userId: String, productId: Long) {
        viewModelScope.launch {
            try {
                _isDeliveredToUser.value = repository.isProductDeliveredToUser(userId, productId)
            } catch (e: Exception) {
                _isDeliveredToUser.value = false
                e.printStackTrace()
            }
        }
    }

    fun fetchProduct(id: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val p = repository.getProductById(id)
                _product.value = p
                fetchReviews(id)
                if (p != null) {
                    p.id?.let { fetchRelatedProducts(p.category, it) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchRelatedProducts(category: String?, currentProductId: Long) {
        viewModelScope.launch {
            try {
                val list = repository.getProducts(category = category)
                _relatedProducts.value = list.filter { it.id != currentProductId }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun fetchReviews(productId: Long) {
        viewModelScope.launch {
            try {
                _reviews.value = repository.getProductReviews(productId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun submitReview(review: ProductReview, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                repository.submitProductReview(review)
                fetchReviews(review.product_id)
                onComplete(true)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false)
            }
        }
    }
}
