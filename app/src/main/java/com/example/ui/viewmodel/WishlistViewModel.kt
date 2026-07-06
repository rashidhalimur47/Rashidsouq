package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.model.Product
import com.example.analytics.AnalyticsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

class WishlistViewModel(application: Application) : AndroidViewModel(application) {
    private val sharedPrefs = application.getSharedPreferences("zafrox_wishlist", android.content.Context.MODE_PRIVATE)
    private val _items = MutableStateFlow<List<Product>>(emptyList())
    val items = _items.asStateFlow()

    init {
        loadWishlist()
    }

    private fun loadWishlist() {
        val jsonStr = sharedPrefs.getString("items_json", "[]") ?: "[]"
        try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<Product>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Product(
                        id = if (obj.has("id")) obj.getLong("id") else null,
                        name_bn = obj.optString("name_bn", ""),
                        name_en = obj.optString("name_en", ""),
                        description = obj.optString("description", ""),
                        price = obj.optDouble("price", 0.0),
                        stock = obj.optInt("stock", 0),
                        category = obj.optString("category", ""),
                        image_url = if (obj.isNull("image_url") || obj.optString("image_url") == "null") null else obj.optString("image_url", null)
                    )
                )
            }
            _items.value = list
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveWishlist(list: List<Product>) {
        try {
            val jsonArray = JSONArray()
            for (item in list) {
                val obj = JSONObject()
                obj.put("id", item.id)
                obj.put("name_bn", item.name_bn)
                obj.put("name_en", item.name_en)
                obj.put("description", item.description)
                obj.put("price", item.price)
                obj.put("stock", item.stock)
                obj.put("category", item.category)
                obj.put("image_url", item.image_url)
                jsonArray.put(obj)
            }
            sharedPrefs.edit().putString("items_json", jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun toggleWishlist(product: Product) {
        _items.update { currentItems ->
            val exists = currentItems.any { it.id == product.id }
            if (!exists) {
                AnalyticsHelper.logAddToWishlist(product.id.toString(), product.safeNameEn)
            }
            val newList = if (exists) {
                currentItems.filter { it.id != product.id }
            } else {
                currentItems + product
            }
            saveWishlist(newList)
            newList
        }
    }

    fun isInWishlist(productId: Long): Boolean {
        return _items.value.any { it.id == productId }
    }
}
