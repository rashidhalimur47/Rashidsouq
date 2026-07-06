package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Product
import com.example.data.repository.SupabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: SupabaseRepository = SupabaseRepository()) : ViewModel() {
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()

    private val _heroBanners = MutableStateFlow<List<com.example.data.model.HeroBanner>>(emptyList())
    val heroBanners = _heroBanners.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        fetchProducts()
        fetchHeroBanners()
    }

    fun fetchHeroBanners() {
        viewModelScope.launch {
            try {
                val result = repository.getHeroBanners()
                _heroBanners.value = result
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun fetchProducts(category: String? = null, search: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val url = com.example.BuildConfig.SUPABASE_URL
                val key = com.example.BuildConfig.SUPABASE_ANON_KEY
                if (url.isBlank() || url.contains("your-project") || key.isBlank() || key.contains("your-anon-key")) {
                    _error.value = "Supabase API কী (Key) বা URL সেট আপ করা হয়নি! দয়া করে AI Studio-এর Secrets প্যানেলে SUPABASE_URL এবং SUPABASE_ANON_KEY যোগ করুন।"
                    return@launch
                }
                val result = repository.getProducts(category, search)
                _products.value = result
            } catch (e: Exception) {
                e.printStackTrace()
                val msg = e.localizedMessage ?: e.message ?: ""
                if (msg.contains("relation", ignoreCase = true) || msg.contains("does not exist", ignoreCase = true) || msg.contains("404")) {
                    _error.value = "আপনার Supabase ডেটাবেসে 'products' টেবিলটি পাওয়া যায়নি! অনুগ্রহ করে প্রোজেক্টের প্রধান ডিরেক্টরি থেকে 'SUPABASE_SETUP.sql' ফাইলের কোডটি কপি করে আপনার Supabase ড্যাশবোর্ডের SQL Editor-এ রান (Run) করুন।"
                } else {
                    _error.value = "সার্ভারের সাথে কানেক্ট করা যাচ্ছে না। ত্রুটি: $msg"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
}
