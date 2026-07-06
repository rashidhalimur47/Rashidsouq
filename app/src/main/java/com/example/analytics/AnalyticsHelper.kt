package com.example.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import com.google.firebase.analytics.FirebaseAnalytics

object AnalyticsHelper {
    private var firebaseAnalytics: FirebaseAnalytics? = null
    
    // Live log of events for on-device visualizer
    val liveEventLogs = mutableStateListOf<String>()

    fun initialize(context: Context) {
        try {
            firebaseAnalytics = FirebaseAnalytics.getInstance(context)
            logEvent("app_initialized", Bundle().apply {
                putString("status", "success")
            })
            Log.d("AnalyticsHelper", "Firebase Analytics Initialized")
        } catch (e: Exception) {
            Log.e("AnalyticsHelper", "Failed to initialize Firebase Analytics", e)
            addLocalLog("Failed to initialize Firebase Analytics: ${e.message}")
        }
    }

    private fun addLocalLog(message: String) {
        val timeStr = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        liveEventLogs.add(0, "[$timeStr] $message")
        // Keep list size reasonable
        if (liveEventLogs.size > 50) {
            liveEventLogs.removeLast()
        }
    }

    fun logEvent(eventName: String, params: Bundle) {
        try {
            // Log to Firebase SDK (This automatically streams to Google Analytics 4)
            firebaseAnalytics?.logEvent(eventName, params)

            val paramKeys = params.keySet()
            val paramStr = paramKeys.joinToString { key -> "$key=${params.get(key)}" }
            addLocalLog("Logged Event: $eventName ($paramStr)")
            Log.d("AnalyticsHelper", "Logged Event: $eventName with params: $paramStr")
        } catch (e: Exception) {
            e.printStackTrace()
            addLocalLog("Error logging event: $eventName - ${e.message}")
        }
    }


    fun logScreenView(screenName: String, screenClass: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
        }
        logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
    }

    fun logAddToCart(productId: String, productName: String, price: Double, category: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.ITEM_ID, productId)
            putString(FirebaseAnalytics.Param.ITEM_NAME, productName)
            putDouble(FirebaseAnalytics.Param.PRICE, price)
            putString(FirebaseAnalytics.Param.ITEM_CATEGORY, category)
            putLong(FirebaseAnalytics.Param.QUANTITY, 1)
        }
        logEvent(FirebaseAnalytics.Event.ADD_TO_CART, bundle)
    }

    fun logRemoveFromCart(productId: String, productName: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.ITEM_ID, productId)
            putString(FirebaseAnalytics.Param.ITEM_NAME, productName)
        }
        logEvent("remove_from_cart", bundle)
    }

    fun logAddToWishlist(productId: String, productName: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.ITEM_ID, productId)
            putString(FirebaseAnalytics.Param.ITEM_NAME, productName)
        }
        logEvent(FirebaseAnalytics.Event.ADD_TO_WISHLIST, bundle)
    }

    fun logSearch(query: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.SEARCH_TERM, query)
        }
        logEvent(FirebaseAnalytics.Event.VIEW_SEARCH_RESULTS, bundle)
    }

    fun logBeginCheckout(totalValue: Double, itemCount: Int) {
        val bundle = Bundle().apply {
            putDouble(FirebaseAnalytics.Param.VALUE, totalValue)
            putString(FirebaseAnalytics.Param.CURRENCY, "INR")
            putLong("item_count", itemCount.toLong())
        }
        logEvent(FirebaseAnalytics.Event.BEGIN_CHECKOUT, bundle)
    }

    fun logPurchase(transactionId: String, totalValue: Double, paymentMethod: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.TRANSACTION_ID, transactionId)
            putDouble(FirebaseAnalytics.Param.VALUE, totalValue)
            putString(FirebaseAnalytics.Param.CURRENCY, "INR")
            putString("payment_method", paymentMethod)
        }
        logEvent(FirebaseAnalytics.Event.PURCHASE, bundle)
    }
}
