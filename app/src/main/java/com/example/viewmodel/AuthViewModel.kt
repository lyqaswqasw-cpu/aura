package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseManager
import com.example.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthState {
    object Idle : AuthState
    object Loading : AuthState
    data class Authenticated(val user: User) : AuthState
    object Unauthenticated : AuthState
    data class Error(val message: String) : AuthState
}

class AuthViewModel : ViewModel() {
    private val TAG = "AuthViewModel"
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        checkCurrentUser()
    }

    private fun checkCurrentUser() {
        _authState.value = AuthState.Loading
        val firebaseUser = FirebaseManager.auth.currentUser
        if (firebaseUser != null) {
            viewModelScope.launch {
                val profile = FirebaseManager.getProfile(firebaseUser.uid)
                if (profile != null) {
                    _authState.value = AuthState.Authenticated(profile)
                } else {
                    // Create default user if profile document didn't exist
                    val defaultUser = User(
                        uid = firebaseUser.uid,
                        username = firebaseUser.email?.substringBefore("@") ?: "aura_user_${firebaseUser.uid.take(4)}",
                        display_name = "Aura Enthusiast",
                        bio = "Experiencing the future of luxury social media.",
                        profile_pic_url = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150&h=150&fit=crop"
                    )
                    FirebaseManager.createOrUpdateUser(defaultUser)
                    _authState.value = AuthState.Authenticated(defaultUser)
                }
            }
        } else {
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun signInGuest() {
        _authState.value = AuthState.Loading
        FirebaseManager.auth.signInAnonymously()
            .addOnSuccessListener { result ->
                val firebaseUser = result.user
                if (firebaseUser != null) {
                    viewModelScope.launch {
                        val defaultUser = User(
                            uid = firebaseUser.uid,
                            username = "guest_${firebaseUser.uid.take(5)}",
                            display_name = "Elite Guest",
                            bio = "Exploring the next-generation Obsidian aesthetic.",
                            profile_pic_url = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&h=150&fit=crop"
                        )
                        FirebaseManager.createOrUpdateUser(defaultUser)
                        _authState.value = AuthState.Authenticated(defaultUser)
                    }
                } else {
                    _authState.value = AuthState.Error("Failed to initialize guest credentials")
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Anonymous auth failed", e)
                _authState.value = AuthState.Error(e.localizedMessage ?: "Failed to login as guest")
            }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Please enter valid email and password")
            return
        }
        _authState.value = AuthState.Loading
        FirebaseManager.auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                checkCurrentUser()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Login failed", e)
                _authState.value = AuthState.Error(e.localizedMessage ?: "Sign in failed")
            }
    }

    fun signUp(email: String, password: String, displayName: String, username: String, bio: String) {
        if (email.isBlank() || password.isBlank() || displayName.isBlank() || username.isBlank()) {
            _authState.value = AuthState.Error("All fields except bio are mandatory")
            return
        }
        _authState.value = AuthState.Loading
        FirebaseManager.auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val firebaseUser = result.user
                if (firebaseUser != null) {
                    viewModelScope.launch {
                        val newUser = User(
                            uid = firebaseUser.uid,
                            username = username.lowercase().trim(),
                            display_name = displayName.trim(),
                            bio = bio.trim(),
                            profile_pic_url = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150&h=150&fit=crop"
                        )
                        FirebaseManager.createOrUpdateUser(newUser)
                        _authState.value = AuthState.Authenticated(newUser)
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Registration failed", e)
                _authState.value = AuthState.Error(e.localizedMessage ?: "Sign up failed")
            }
    }

    fun signOut() {
        FirebaseManager.auth.signOut()
        _authState.value = AuthState.Unauthenticated
    }
}
