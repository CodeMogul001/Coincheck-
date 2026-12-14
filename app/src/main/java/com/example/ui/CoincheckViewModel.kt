package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CoinGeckoRepository
import com.example.data.MissingApiKeyException
import com.example.domain.SafetyAnalyzer
import com.example.model.SafetyReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CoincheckUiState {
    data object Idle : CoincheckUiState
    data object Loading : CoincheckUiState
    data class Success(val report: SafetyReport) : CoincheckUiState
    data class Error(val message: String, val isMissingApiKey: Boolean = false) : CoincheckUiState
}

data class CoincheckScreenState(
    val addressInput: String = "",
    val uiState: CoincheckUiState = CoincheckUiState.Idle
)

class CoincheckViewModel(
    private val repository: CoinGeckoRepository = CoinGeckoRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(CoincheckScreenState())
    val state: StateFlow<CoincheckScreenState> = _state.asStateFlow()

    fun onAddressChange(newAddress: String) {
        _state.update { it.copy(addressInput = newAddress) }
    }

    fun clearAddress() {
        _state.update { it.copy(addressInput = "", uiState = CoincheckUiState.Idle) }
    }

    fun checkToken(overrideAddress: String? = null) {
        val targetAddress = (overrideAddress ?: _state.value.addressInput).trim()
        if (overrideAddress != null) {
            _state.update { it.copy(addressInput = targetAddress) }
        }
        if (targetAddress.isEmpty()) {
            _state.update {
                it.copy(
                    uiState = CoincheckUiState.Error(
                        message = "Paste a Solana token address to check its safety."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(uiState = CoincheckUiState.Loading) }
            val result = repository.fetchTokenMetrics(targetAddress)
            result.fold(
                onSuccess = { metrics ->
                    val report = SafetyAnalyzer.analyze(metrics)
                    _state.update { it.copy(uiState = CoincheckUiState.Success(report)) }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            uiState = CoincheckUiState.Error(
                                message = throwable.message ?: "Unable to check token right now.",
                                isMissingApiKey = throwable is MissingApiKeyException
                            )
                        )
                    }
                }
            )
        }
    }
}
