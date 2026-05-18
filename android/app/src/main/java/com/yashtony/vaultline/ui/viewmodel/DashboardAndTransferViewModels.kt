package com.yashtony.vaultline.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yashtony.vaultline.data.repository.AccountRepository
import com.yashtony.vaultline.data.repository.TransferRepository
import com.yashtony.vaultline.domain.model.Account
import com.yashtony.vaultline.domain.model.Outcome
import com.yashtony.vaultline.domain.model.Transaction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class DashboardUiState(
    val isLoading:    Boolean             = false,
    val accounts:     List<Account>       = emptyList(),
    val transactions: List<Transaction>   = emptyList(),
    val error:        String?             = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val accountRepo: AccountRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            when (val r = accountRepo.listAccounts()) {
                is Outcome.Success -> {
                    val accounts = r.value
                    _state.update { it.copy(isLoading = false, accounts = accounts) }
                    accounts.firstOrNull()?.let { primary ->
                        accountRepo.refreshTransactions(primary.accountNumber)
                        accountRepo.observeTransactions(primary.accountNumber).collect { txs ->
                            _state.update { it.copy(transactions = txs) }
                        }
                    }
                }
                is Outcome.Failure -> _state.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }
}

data class TransferUiState(
    val from:        String  = "",
    val to:          String  = "",
    val amount:      String  = "",
    val description: String  = "",
    val isLoading:   Boolean = false,
    val error:       String? = null,
    val done:        Boolean = false
)

@HiltViewModel
class TransferViewModel @Inject constructor(
    private val transferRepo: TransferRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TransferUiState())
    val state: StateFlow<TransferUiState> = _state.asStateFlow()

    fun setFrom(v: String)        = _state.update { it.copy(from = v,        error = null) }
    fun setTo(v: String)          = _state.update { it.copy(to = v,          error = null) }
    fun setAmount(v: String)      = _state.update { it.copy(amount = v,      error = null) }
    fun setDescription(v: String) = _state.update { it.copy(description = v, error = null) }

    fun submit() {
        val s = _state.value
        val amount = runCatching { BigDecimal(s.amount) }.getOrNull()
        if (amount == null || amount.signum() <= 0) {
            _state.update { it.copy(error = "Enter a positive amount") }
            return
        }
        _state.update { it.copy(isLoading = true, error = null) }
        val key = transferRepo.newIdempotencyKey()
        viewModelScope.launch {
            when (val r = transferRepo.transfer(key, s.from, s.to, amount, s.description.ifBlank { null })) {
                is Outcome.Success -> _state.update { it.copy(isLoading = false, done = true) }
                is Outcome.Failure -> _state.update { it.copy(isLoading = false, error = r.message) }
            }
        }
    }
}
