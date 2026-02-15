package org.example.project.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun DownloadFile(
    task: DownloadTask,
    onSuccess: (String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit
) {
    // Trigger success callback safely when the state changes to Success
    LaunchedEffect(task.state) {
        if (task.state is TransferState.Success) {
            onSuccess(task.url)
        }
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = task.url.takeLast(40),
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                // High-Speed Indicator: Show speed only when progressing
                if (task.state is TransferState.Progress) {
                    Text(
                        text = task.displaySpeed,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val progressColor = when (task.state) {
                is TransferState.Success -> Color(0xFF4CAF50)
                is TransferState.Error -> MaterialTheme.colorScheme.error
                is TransferState.Canceled -> Color.Gray
                else -> MaterialTheme.colorScheme.primary
            }

            LinearProgressIndicator(
                progress = { task.progress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = progressColor,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = task.displaySize,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(task.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Text
                Text(
                    text = when (task.state) {
                        is TransferState.Success -> "Completed"
                        is TransferState.Paused -> "Paused"
                        is TransferState.Canceled -> "Canceled"
                        is TransferState.Error -> "Failed"
                        is TransferState.Progress -> "Downloading..."
                        else -> "Ready"
                    },
                    style = MaterialTheme.typography.labelSmall
                )

                Row {
                    when (task.state) {
                        is TransferState.Canceled -> {
                            TextButton(onClick = onStart) { Text("Retry") }
                            TextButton(onClick = onRemove, colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)) {
                                Text("Remove")
                            }
                        }

                        is TransferState.Success -> {
                            TextButton(onClick = onRemove) { Text("Remove") }
                        }

                        else -> {
                            if (task.state is TransferState.Progress) {
                                TextButton(onClick = onPause) { Text("Pause") }
                            } else {
                                TextButton(onClick = onStart) {
                                    Text(if (task.bytesDownloaded > 0) "Resume" else "Start")
                                }
                            }

                            TextButton(
                                onClick = onCancel,
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }
    }
}


/** * 1. Idle/Ready: The initial state when a task is added but not started.
 */
@Preview(name = "State: Idle", showBackground = true)
@Composable
fun PreviewDownloadIdle() {
    MaterialTheme {
        DownloadFile(
            task = DownloadTask(
                url = "https://example.com/project_specs.pdf",
                state = TransferState.Idle,
                displaySize = "0 B / 12.5 MB"
            ),
            onSuccess = {}, onStart = {}, onPause = {}, onCancel = {}, onRemove = {}
        )
    }
}

/** * 2. Progress: Active downloading. Shows speed and 'Pause' action.
 */
@Preview(name = "State: Downloading", showBackground = true)
@Composable
fun PreviewDownloadProgress() {
    MaterialTheme {
        DownloadFile(
            task = DownloadTask(
                url = "https://example.com/big_asset.zip",
                state = TransferState.Progress(0.65f),
                progress = 0.65f,
                displaySpeed = "4.2 MB/s",
                displaySize = "65 MB / 100 MB"
            ),
            onSuccess = {}, onStart = {}, onPause = {}, onCancel = {}, onRemove = {}
        )
    }
}

/** * 3. Paused/Resume: Task interrupted. Action text changes to 'Resume'.
 */
@Preview(name = "State: Paused", showBackground = true)
@Composable
fun PreviewDownloadPaused() {
    MaterialTheme {
        DownloadFile(
            task = DownloadTask(
                url = "https://example.com/update_patch.bin",
                state = TransferState.Paused,
                progress = 0.30f,
                bytesDownloaded = 3000, // Logic triggers 'Resume' text
                displaySize = "30 KB / 100 KB"
            ),
            onSuccess = {}, onStart = {}, onPause = {}, onCancel = {}, onRemove = {}
        )
    }
}

/** * 4. Error: Failed state. Progress bar turns red, shows 'Retry' option.
 */
@Preview(name = "State: Error", showBackground = true)
@Composable
fun PreviewDownloadError() {
    MaterialTheme {
        DownloadFile(
            task = DownloadTask(
                url = "https://example.com/missing_file.jpg",
                state = TransferState.Error("404 Not Found"),
                progress = 0.15f,
                displaySize = "150 KB / 1 MB"
            ),
            onSuccess = {}, onStart = {}, onPause = {}, onCancel = {}, onRemove = {}
        )
    }
}

/** * 5. Success: Completed state. Progress bar turns green, actions minimized to 'Remove'.
 */
@Preview(name = "State: Success", showBackground = true)
@Composable
fun PreviewDownloadSuccess() {
    MaterialTheme {
        DownloadFile(
            task = DownloadTask(
                url = "https://example.com/holiday_photo.png",
                state = TransferState.Success("Done"),
                progress = 1.0f,
                displaySize = "2.4 MB / 2.4 MB"
            ),
            onSuccess = {}, onStart = {}, onPause = {}, onCancel = {}, onRemove = {}
        )
    }
}

