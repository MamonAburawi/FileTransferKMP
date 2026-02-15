package org.example.project.download


data class FileMetaData(
    val name: String,
    val extension: String,
    val contentType: String,
    val size: Long // Total size in bytes
)
