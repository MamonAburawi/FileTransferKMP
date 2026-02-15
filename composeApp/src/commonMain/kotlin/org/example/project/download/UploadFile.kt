package org.example.project.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp


@Composable
fun UploadFile(
    state: TransferState,
    onActionClicked: () -> Unit,
    onSuccess: @Composable () -> Unit,
    onFail: @Composable (String) -> Unit,

    ) {
    Column(
        modifier = Modifier.padding(4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (state) {
            is TransferState.Idle -> {
                TextButton(onClick = onActionClicked) {
                    Text("Upload File")
                }
            }

            is TransferState.Progress -> {
                val progress = state.percentage


                Text("Uploading: ${(progress * 100).toInt()}%")

                Spacer(Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    strokeCap = StrokeCap.Round
                )
            }

            is TransferState.Success -> { onSuccess() }

            is TransferState.Error -> { onFail(state.error) }

            else -> {}

        }
    }
}





@Preview(showBackground = true)
@Composable
fun UploadFileFileIdlePreview(){
    UploadFile(state = TransferState.Idle,{},{},{})
}


@Preview(showBackground = true)
@Composable
fun UploadingFilePreview(){
    UploadFile(state = TransferState.Progress(0.3f),{},{},{})
}

