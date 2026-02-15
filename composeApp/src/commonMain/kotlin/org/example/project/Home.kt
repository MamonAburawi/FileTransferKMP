package org.example.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dokar.sonner.ToastType
import com.dokar.sonner.Toaster
import com.dokar.sonner.rememberToasterState
import com.mohamedrejeb.calf.core.LocalPlatformContext
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.getName
import com.mohamedrejeb.calf.io.readByteArray
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier



import kotlinx.coroutines.launch
import org.example.project.download.DownloadFile


import org.example.project.download.DownloadTask
import org.example.project.download.TransferState
import org.example.project.download.UploadFile


@Composable
fun Home(
     viewModel: FileTransferViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                FileTransferViewModel()
            }
        }
    )
) {

    val uploadState = viewModel.uploadState.collectAsState().value
    val tasks = viewModel.downloadTasks.values.toList()


    MaterialTheme {
        HomeContent(
            uploadState = uploadState,
            onUpload = { url, bytes, fileName ->
                viewModel.upload(url = url, bytes = bytes, name = fileName)
            },
            onAddDownload = { url ->
                viewModel.addDownload(url = url)
            },
            tasks = tasks,
            onStartDownload = { url ->
                viewModel.startDownload(url)
            },
            onPause = { url ->
                viewModel.pause(url = url)
            },
            onCancel = { url ->
                viewModel.cancel(url = url)
            },
            onRemove = { url ->
                viewModel.remove(url = url)
            }
        )
    }
}


@Composable
fun HomeContent(
    onUpload: (String, ByteArray, String) -> Unit,
    onAddDownload: (String) -> Unit,
    tasks: List<DownloadTask>,
    onStartDownload: (String) -> Unit,
    onPause: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRemove: (String) -> Unit,
    uploadState: TransferState
) {
    val scope = rememberCoroutineScope()
    val context = LocalPlatformContext.current
    val toaster = rememberToasterState()
    var uploadFile by remember { mutableStateOf<KmpFile?>(null) }

    // Upload Logic Effect
    LaunchedEffect(uploadFile) {
        uploadFile?.let { kmpFile ->
            val byteFile = kmpFile.readByteArray(context)
            val fileName = kmpFile.getName(context)
            onUpload("https://file.kiwi/", byteFile, "$fileName")
        }
    }

    val pickerLauncher = rememberFilePickerLauncher(
        type = FilePickerFileType.All,
        selectionMode = FilePickerSelectionMode.Single,
        onResult = { files ->
            scope.launch { files.firstOrNull()?.let { uploadFile = it } }
        }
    )

    Toaster(state = toaster)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        // 1. Upload Section
        UploadSection(
            uploadState = uploadState,
            onPickFile = { pickerLauncher.launch() }
        )

        Spacer(Modifier.height(24.dp))

        // 2. Input Section
        DownloadInputBar(onAddDownload = onAddDownload)

        Spacer(Modifier.height(16.dp))

        // 3. List Section
        DownloadHistoryList(
            tasks = tasks,
            onSuccess = { url ->
                scope.launch { toaster.show("$url complete downloaded", type = ToastType.Success) }
            },
            onStartDownload = onStartDownload,
            onPause = onPause,
            onCancel = onCancel,
            onRemove = onRemove
        )
    }
}

@Composable
private fun UploadSection(
    uploadState: TransferState,
    onPickFile: () -> Unit
) {
    UploadFile(
        state = uploadState,
        onActionClicked = onPickFile,
        onSuccess = { Text("✅ Uploaded!", color = MaterialTheme.colorScheme.primary) },
        onFail = { Text("❌ Fail: $it", color = MaterialTheme.colorScheme.error) }
    )
}


@Composable
private fun DownloadInputBar(onAddDownload: (String) -> Unit) {
    var urlInput by remember { mutableStateOf("") }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            modifier = Modifier.weight(1f),
            label = { Text("Download Link") },
            singleLine = true
        )

        TextButton(
            onClick = {
                if (urlInput.isNotBlank()) {
                    onAddDownload(urlInput)
                    urlInput = ""
                }
            }
        ) { Text("Add") }
    }
}


@Composable
private fun DownloadHistoryList(
    tasks: List<DownloadTask>,
    onSuccess: (String) -> Unit,
    onStartDownload: (String) -> Unit,
    onPause: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(items = tasks, key = { it.url }) { task ->
            DownloadFile(
                task = task,
                onSuccess = onSuccess,
                onStart = { onStartDownload(task.url) },
                onPause = { onPause(task.url) },
                onCancel = { onCancel(task.url) },
                onRemove = { onRemove(task.url) }
            )
        }
    }
}




@Preview(showBackground = true)
@Composable
fun HomePreview() {
    val dummyTasks = listOf(
        DownloadTask(
            url = "https://example.com/files/vacation_vlog_2024.mp4",
            state = TransferState.Progress(0.42f),
            progress = 0.42f,
            displaySpeed = "1.2 MB/s",
            displaySize = "45.0 MB / 107.2 MB"
        ),
        DownloadTask(
            url = "https://cdn.archive.org/linux_distro_image.iso",
            state = TransferState.Paused,
            progress = 0.75f,
            bytesDownloaded = 750000000,
            displaySize = "750 MB / 1.0 GB"
        ),
        DownloadTask(
            url = "https://unstable-server.io/patch_99.zip",
            state = TransferState.Error("Connection Timed Out"),
            progress = 0.12f,
            displaySize = "1.2 MB / 10.0 MB"
        ),
        DownloadTask(
            url = "https://my-cloud.storage/backup_01.rar",
            state = TransferState.Idle,
            displaySize = "0 B / 500 MB"
        )
    )

    HomeContent(
        uploadState = TransferState.Idle,
        onUpload = { _, _, _ -> },
        onAddDownload = {},
        tasks = dummyTasks,
        onStartDownload = {},
        onPause = {},
        onCancel = {},
        onRemove = {}
    )

}
