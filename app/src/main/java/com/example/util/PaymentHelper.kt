package com.example.util

import android.app.Activity
import com.razorpay.Checkout
import org.json.JSONObject

object PaymentHelper {
    fun startPayment(activity: Activity, amount: Double, email: String, contact: String) {
        val checkout = Checkout()
        checkout.setKeyID("rzp_test_YOUR_KEY") // User should replace this
        
        try {
            val options = JSONObject()
            options.put("name", "Zafrox")
            options.put("description", "Islamic Product Purchase")
            options.put("image", "https://s3.amazonaws.com/rzp-mobile/images/rzp.png")
            options.put("theme.color", "#D4AF37")
            options.put("currency", "INR") // Razorpay supports INR by default, can be changed
            options.put("amount", (amount * 100).toInt()) // amount in paise
            
            val retryObj = JSONObject()
            retryObj.put("enabled", true)
            retryObj.put("max_count", 4)
            options.put("retry", retryObj)
            
            val prefill = JSONObject()
            prefill.put("email", email)
            prefill.put("contact", contact)
            options.put("prefill", prefill)
            
            checkout.open(activity, options)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
