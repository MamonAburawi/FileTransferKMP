package org.example.project.download

sealed interface TransferState {
    data object Idle : TransferState
    data class Progress(val percentage: Float) : TransferState
    data class Success(val message: String) : TransferState
    data class Error(val error: String) : TransferState
    data object Paused : TransferState

    data object Canceled : TransferState
}