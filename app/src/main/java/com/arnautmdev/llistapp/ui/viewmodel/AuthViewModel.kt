package com.arnautmdev.llistapp.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arnautmdev.llistapp.data.model.User
import com.arnautmdev.llistapp.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class Success(val user: FirebaseUser) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    val currentUser: FirebaseUser?
        get() = authRepository.currentUser

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _userProfile = MutableStateFlow<User?>(null)
    val userProfile: StateFlow<User?> = _userProfile.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.authStateFlow.collect { firebaseUser ->
                if (firebaseUser != null) {
                    _uiState.value = AuthUiState.Success(firebaseUser)
                    loadUserProfile(firebaseUser.uid)
                } else {
                    _uiState.value = AuthUiState.Idle
                    _userProfile.value = null
                }
            }
        }
    }

    fun signInWithGoogle(context: Context, webClientId: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signInWithGoogleCredential(context, webClientId)
            result.fold(
                onSuccess = { user ->
                    _uiState.value = AuthUiState.Success(user)
                    loadUserProfile(user.uid)
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(error.localizedMessage ?: "Sign in failed")
                }
            )
        }
    }

    fun loadUserProfile(uid: String) {
        viewModelScope.launch {
            val profile = authRepository.getUserProfile(uid)
            _userProfile.value = profile
        }
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.value = AuthUiState.Idle
        _userProfile.value = null
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}
