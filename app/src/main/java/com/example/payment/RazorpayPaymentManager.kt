package com.example.payment

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class RazorpayResult {
    data class Success(val paymentId: String) : RazorpayResult()
    data class Error(val code: Int, val message: String) : RazorpayResult()
}

object RazorpayPaymentManager {
    private val _paymentResult = MutableSharedFlow<RazorpayResult>(extraBufferCapacity = 1)
    val paymentResult = _paymentResult.asSharedFlow()

    fun onSuccess(paymentId: String) {
        _paymentResult.tryEmit(RazorpayResult.Success(paymentId))
    }

    fun onError(code: Int, message: String) {
        _paymentResult.tryEmit(RazorpayResult.Error(code, message))
    }
}
