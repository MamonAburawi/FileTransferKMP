package org.example.project.download



@Suppress("ArrayInDataClass")
data class DownloadedFile(
    val metadata: FileMetaData,
    val bytes: ByteArray
)