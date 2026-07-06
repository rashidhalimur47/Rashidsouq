package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Product
import com.example.data.repository.SupabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AdminState {
    object Idle : AdminState()
    object Loading : AdminState()
    object Success : AdminState()
    data class Error(val message: String) : AdminState()
}

class AdminViewModel(private val repository: SupabaseRepository = SupabaseRepository()) : ViewModel() {
    private val _adminState = MutableStateFlow<AdminState>(AdminState.Idle)
    val adminState = _adminState.asStateFlow()

    fun addProduct(product: Product) {
        viewModelScope.launch {
            _adminState.value = AdminState.Loading
            try {
                repository.addProduct(product)
                _adminState.value = AdminState.Success
            } catch (e: Exception) {
                _adminState.value = AdminState.Error(e.message ?: "Failed to add product")
            }
        }
    }

    fun seedSampleProducts() {
        viewModelScope.launch {
            _adminState.value = AdminState.Loading
            try {
                val sampleProducts = listOf(
                    Product(
                        name_bn = "প্রিমিয়াম তুর্কি ভেলভেট জায়নামাজ",
                        name_en = "Premium Turkish Velvet Jaiynamaj",
                        description = "তুর্কি মখমলের তৈরি প্রিমিয়াম কোয়ালিটির আরামদায়ক জায়নামাজ। দীর্ঘস্থায়ী এবং অত্যন্ত নরম ও আরামদায়ক।",
                        price = 1250.0,
                        stock = 25,
                        category = "জায়নামাজ",
                        image_url = "https://images.unsplash.com/photo-1609599006353-e629f1dca91c?auto=format&fit=crop&q=80&w=600"
                    ),
                    Product(
                        name_bn = "আকর্ষণীয় চন্দন কাঠের তসবিহ (১০০ দানা)",
                        name_en = "Chandan Wood Tasbih (100 Beads)",
                        description = "সুগন্ধি এবং প্রিমিয়াম কোয়ালিটির আসল চন্দন কাঠের তৈরি ১০০ দানার সুন্দর তসবিহ।",
                        price = 250.0,
                        stock = 50,
                        category = "তসবিহ",
                        image_url = "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&q=80&w=600"
                    ),
                    Product(
                        name_bn = "মদিনার খোশবু প্রিমিয়াম আতর",
                        name_en = "Scent of Madina Premium Atar",
                        description = "মনোমুগ্ধকর ও অত্যন্ত দীর্ঘস্থায়ী মদিনার ফুলের সুবাস যুক্ত ১০০% খাঁটি ও অ্যালকোহল মুক্ত আতর।",
                        price = 450.0,
                        stock = 30,
                        category = "আতর",
                        image_url = "https://images.unsplash.com/photo-1594035910387-fea47794261f?auto=format&fit=crop&q=80&w=600"
                    ),
                    Product(
                        name_bn = "প্রিমিয়াম সুতি পাঞ্জাবি ও পায়জামা সেট",
                        name_en = "Premium Cotton Punjabi & Payjama Set",
                        description = "আরামদায়ক সুতি কাপড়ের উপর আকর্ষণীয় কারুকাজ করা ডিজাইনের প্রিমিয়াম পাঞ্জাবি সেট।",
                        price = 2800.0,
                        stock = 15,
                        category = "পোশাক",
                        image_url = "https://images.unsplash.com/photo-1600091166818-472e6191b068?auto=format&fit=crop&q=80&w=600"
                    ),
                    Product(
                        name_bn = "হাতে বোনা তুর্কি নামাজের টুpi",
                        name_en = "Handcrafted Turkish Prayer Cap",
                        description = "চমৎকার ডিজাইন এবং নিখুঁতভাবে হাতে বোনা নামাজের জন্য আরামদায়ক সুতি টুপি।",
                        price = 150.0,
                        stock = 40,
                        category = "টুপি",
                        image_url = "https://images.unsplash.com/photo-1584447128309-b66b7a4f4b66?auto=format&fit=crop&q=80&w=600"
                    ),
                    Product(
                        name_bn = "সহীহ বুখারী শরীফ (সম্পূর্ণ খণ্ড)",
                        name_en = "Sahih Al-Bukhari Complete Set",
                        description = "সহীহ বুখারী হাদিস গ্রন্থের সহজ ও সাবলীল বাংলা অনুবাদ সমৃদ্ধ আকর্ষণীয় বাইন্ডিংয়ের সম্পূর্ণ খণ্ড সেট।",
                        price = 1950.0,
                        stock = 10,
                        category = "বই",
                        image_url = "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?auto=format&fit=crop&q=80&w=600"
                    )
                )

                for (prod in sampleProducts) {
                    repository.addProduct(prod)
                }
                _adminState.value = AdminState.Success
            } catch (e: Exception) {
                _adminState.value = AdminState.Error(e.message ?: "Failed to seed products")
            }
        }
    }

    fun resetState() {
        _adminState.value = AdminState.Idle
    }
}
