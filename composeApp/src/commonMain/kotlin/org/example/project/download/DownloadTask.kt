package org.example.project.download

import kotlinx.coroutines.Job
import org.example.project.download.TransferState

data class DownloadTask(
    val url: String,
    val state: TransferState = TransferState.Idle,
    val progress: Float = 0f,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val displaySpeed: String = "0 B/s",
    val displaySize: String = "0 B / 0 B",
    val job: Job? = null
)