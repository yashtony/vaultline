package com.yashtony.vaultline.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yashtony.vaultline.data.repository.AuthRepository
import com.yashtony.vaultline.domain.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email:     String  = "",
    val password:  String  = "",
    val fullName:  String  = "",
    val isLoading: Boolean = false,
    val error:     String? = null,
    val signedIn:  Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            if (repo.isLoggedIn()) _state.update { it.copy(signedIn = true) }
        }
    }

    fun onEmail(v: String)    = _state.update { it.copy(email    = v, error = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, error = null) }
    fun onFullName(v: String) = _state.update { it.copy(fullName = v, error = null) }

    fun login() {
        val s = _state.value
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val r = repo.login(s.email, s.password)) {
                is Outcome.Success -> _state.update { it.copy(isLoading = false, signedIn = true) }
                is Outcome.Failure -> _state.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }

    fun register() {
        val s = _state.value
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val r = repo.register(s.email, s.password, s.fullName)) {
                is Outcome.Success -> _state.update { it.copy(isLoading = false, signedIn = true) }
                is Outcome.Failure -> _state.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _state.value = AuthUiState()
        }
    }
}
