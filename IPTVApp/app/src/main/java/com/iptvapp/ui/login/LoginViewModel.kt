package com.iptvapp.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iptvapp.data.api.SessionManager
import com.iptvapp.data.repository.IPTVRepository
import com.iptvapp.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class LoginState {
    object Idle : LoginState()
    object Loading : LoginState()
    object Success : LoginState()
    data class Error(val message: String) : LoginState()
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: IPTVRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState

    fun checkSavedCredentials() {
        viewModelScope.launch {
            val username = sessionManager.username.first()
            val password = sessionManager.password.first()
            if (!username.isNullOrEmpty() && !password.isNullOrEmpty()) {
                login(username, password)
            }
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading
            when (val result = repository.authenticate(username, password)) {
                is Result.Success -> _loginState.value = LoginState.Success
                is Result.Error -> _loginState.value = LoginState.Error(result.message)
                else -> _loginState.value = LoginState.Error("Unknown error")
            }
        }
    }
}
