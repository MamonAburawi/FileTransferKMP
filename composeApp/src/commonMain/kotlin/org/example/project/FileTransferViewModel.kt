package org.example.project

import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aakira.napier.Napier
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.deprecated.openFileSaver
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.project.download.DownloadTask
import org.example.project.download.DownloadedFile
import org.example.project.download.FileTransferRepo
import org.example.project.download.TransferState
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.time.Clock



class FileTransferViewModel : ViewModel() {
    private val repository = FileTransferRepo(httpClient = HttpClient())
    val downloadTasks = mutableStateMapOf<String, DownloadTask>()

    private val _uploadState = MutableStateFlow<TransferState>(TransferState.Idle)
    val uploadState = _uploadState.asStateFlow()

    fun upload(url: String, bytes: ByteArray, name: String) {
        viewModelScope.launch {
            repository.uploadFile(url, bytes, name) {
                _uploadState.value = TransferState.Progress(it)
            }.onSuccess {
                _uploadState.value = TransferState.Success("Upload Complete!")
            }.onFailure {
                _uploadState.value = TransferState.Error(it.message ?: "Unknown Error")
            }
        }
    }

    fun addDownload(url: String) {
        if (url !in downloadTasks) downloadTasks[url] = DownloadTask(url)
    }


    fun startDownload(url: String) {
        val task = downloadTasks[url] ?: return
        val job = viewModelScope.launch {
            updateTask(url, task.copy(state = TransferState.Progress(task.progress)))
            runCatching {
                executeDownloadFlow(url, task)
            }.onSuccess {
                handleDownloadSuccess(url)
            }.onFailure { e ->
                handleDownloadFailure(url, e)
            }
        }
        updateTask(url, downloadTasks[url]?.copy(job = job))
    }

    fun pause(url: String) = cancelJob(url, TransferState.Paused)

    fun cancel(url: String) = cancelJob(url, TransferState.Canceled)

    fun remove(url: String) {
        downloadTasks[url]?.job?.cancel()
        downloadTasks.remove(url)
    }

    private fun cancelJob(url: String, targetState: TransferState) {
        downloadTasks[url]?.let {
            it.job?.cancel()
            updateTask(url, it.copy(state = targetState, job = null))
        }
    }

    private suspend fun executeDownloadFlow(url: String, task: DownloadTask) {
        var lastUpdate = Clock.System.now().toEpochMilliseconds()
        var lastByteCount = task.bytesDownloaded

        val downloadedFile = repository.downloadFile(url, task.bytesDownloaded) { read, total ->
            val now = Clock.System.now().toEpochMilliseconds()
            val timeDiff = now - lastUpdate

            // Only update UI every 500ms or when finished to save resources
            if (timeDiff >= 500 || read == total) {
                val speed = calculateSpeed(read - lastByteCount, timeDiff)
                val progressValue = if (total > 0) read.toFloat() / total else 0f

                updateTask(url, downloadTasks[url]?.copy(
                    state = TransferState.Progress(progressValue),
                    progress = progressValue,
                    bytesDownloaded = read,
                    totalBytes = total,
                    displaySpeed = "$speed/s",
                    displaySize = "${formatFileSize(read)} / ${formatFileSize(total)}"
                ))

                lastUpdate = now
                lastByteCount = read
            }
        }

        saveFileToDisk(downloadedFile)
    }

    private fun updateTask(url: String, newTask: DownloadTask?) {
        if (newTask != null) downloadTasks[url] = newTask
    }

    private fun calculateSpeed(bytes: Long, ms: Long) = formatFileSize((bytes * 1000) / ms)

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return "${(value * 100).roundToLong() / 100.0} ${units[digitGroups]}"
    }

    private suspend fun saveFileToDisk(file: DownloadedFile) {
        val fileMeta = file.metadata
        val bytes = file.bytes
        FileKit.openFileSaver(
            suggestedName = fileMeta.name,
            extension = fileMeta.extension,
            bytes = bytes
        )
    }

    private fun handleDownloadSuccess(url: String) {
        updateTask(url, downloadTasks[url]?.copy(
            state = TransferState.Success("Done"),
            job = null,
            displaySpeed = "0 B/s"
        ))
    }

    private fun handleDownloadFailure(url: String, e: Throwable) {
        Napier.e(tag = "FileTransferViewModel") { "Error downloading: ${e.message}" }
        if (e is CancellationException) return

        updateTask(url, downloadTasks[url]?.copy(
            state = TransferState.Error(e.message ?: "Unknown Error"),
            job = null
        ))
    }


}


