package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserProfile
import com.example.data.model.UserAddress
import com.example.data.repository.SupabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val user: UserProfile?) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel(private val repository: SupabaseRepository = SupabaseRepository()) : ViewModel() {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState = _authState.asStateFlow()

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile = _userProfile.asStateFlow()

    private val _isChecking = MutableStateFlow(true)
    val isChecking = _isChecking.asStateFlow()

    private val _otpSent = MutableStateFlow(false)
    val otpSent = _otpSent.asStateFlow()

    init {
        checkSession()
        
        // Listen to session status changes (e.g. from deep links)
        viewModelScope.launch {
            com.example.data.remote.SupabaseManager.auth.sessionStatus.collect { status ->
                if (status is io.github.jan.supabase.auth.status.SessionStatus.Authenticated) {
                    checkSession()
                } else if (status is io.github.jan.supabase.auth.status.SessionStatus.NotAuthenticated) {
                    _userProfile.value = null
                    _authState.value = AuthState.Idle
                }
            }
        }
    }

    private fun checkSession() {
        viewModelScope.launch {
            try {
                val profile = repository.getUserProfile()
                _userProfile.value = profile
                if (profile != null) {
                    _authState.value = AuthState.Success(profile)
                    fetchAddresses()
                }
            } finally {
                _isChecking.value = false
            }
        }
    }

    fun signIn(email: String, pass: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                repository.signIn(email, pass)
                delay(500)
                checkSession()
            } catch (e: Exception) {
                _authState.value = AuthState.Error(getReadableErrorMessage(e))
            }
        }
    }

    fun signUp(email: String, pass: String, name: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                repository.signUp(email, pass, name)
                delay(500)
                checkSession()
            } catch (e: Exception) {
                _authState.value = AuthState.Error(getReadableErrorMessage(e))
            }
        }
    }

    fun signInWithGoogle() {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                repository.signInWithGoogle()
                // Session checking will be handled automatically by the sessionStatus collector 
                // when the deep link returns.
            } catch (e: Exception) {
                _authState.value = AuthState.Error("Google Login failed: ${getReadableErrorMessage(e)}")
            }
        }
    }

    private fun getReadableErrorMessage(e: Exception): String {
        val msg = e.message ?: ""
        return when {
            msg.contains("user_already_exists", ignoreCase = true) -> "এই ইমেলটি দিয়ে ইতিমধ্যে একটি অ্যাকাউন্ট তৈরি করা হয়েছে।"
            msg.contains("invalid_credentials", ignoreCase = true) -> "ইমেল বা পাসওয়ার্ড ভুল।"
            msg.contains("network", ignoreCase = true) -> "ইন্টারনেট সংযোগ নেই।"
            msg.contains("timeout", ignoreCase = true) -> "সার্ভার রেসপন্স দিচ্ছে না।"
            msg.contains("rate_limit", ignoreCase = true) -> "অতিরিক্ত চেষ্টা করেছেন, কিছুক্ষণ পর আবার চেষ্টা করুন।"
            else -> "দুঃখিত, কোনো একটি সমস্যা হয়েছে। আবার চেষ্টা করুন।"
        }
    }

    fun resetPassword(email: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.resetPassword(email)
                onComplete(true, null)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false, getReadableErrorMessage(e))
            }
        }
    }

    fun deleteAccountByEmail(email: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteAccountByEmail(email)
                signOut()
                onComplete(true, null)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false, e.message ?: "Failed to delete account from Supabase")
            }
        }
    }

    fun sendOtp(email: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.sendOtp(email)
                _otpSent.value = true
                onComplete(true, null)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false, getReadableErrorMessage(e))
            }
        }
    }

    fun verifyOtp(email: String, token: String, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                repository.verifyOtp(email, token)
                _otpSent.value = false
                delay(500)
                checkSession()
                onComplete(true, null)
            } catch (e: Exception) {
                e.printStackTrace()
                _authState.value = AuthState.Idle
                onComplete(false, getReadableErrorMessage(e))
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _userProfile.value = null
            _otpSent.value = false
            _authState.value = AuthState.Idle
        }
    }

    fun updateProfile(profile: UserProfile) {
        viewModelScope.launch {
            try {
                repository.updateUserProfile(profile)
                _userProfile.value = profile
            } catch (e: Exception) {
                // Handle error if needed
            }
        }
    }

    private val _addresses = MutableStateFlow<List<UserAddress>>(emptyList())
    val addresses = _addresses.asStateFlow()

    fun fetchAddresses() {
        val userId = _userProfile.value?.id ?: return
        viewModelScope.launch {
            try {
                _addresses.value = repository.getUserAddresses(userId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun saveAddress(address: UserAddress, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.saveUserAddress(address)
                fetchAddresses()
                onComplete(true)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false)
            }
        }
    }

    fun deleteAddress(addressId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteUserAddress(addressId)
                fetchAddresses()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
