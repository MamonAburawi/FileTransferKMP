package org.example.project.download

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.onUpload
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentDisposition
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.contentType
import io.ktor.utils.io.cancel
import io.ktor.utils.io.core.BytePacketBuilder
import io.ktor.utils.io.core.build
import io.ktor.utils.io.core.readBytes
import io.ktor.utils.io.core.writeFully
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray


class FileTransferRepo(
    private val httpClient: HttpClient
) {

    suspend fun uploadFile(
        url: String,
        fileBytes: ByteArray,
        fileName: String,
        onProgress: (Float) -> Unit
    ): Result<String> = runCatching {

        httpClient.post(url) {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        append("file", fileBytes, Headers.build {
                            append(HttpHeaders.ContentType, "application/octet-stream")
                            append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                        })
                    }
                ))
            onUpload { bytesSent, totalBytes ->
                totalBytes?.let {
                    if (it > 0) {
                        onProgress(bytesSent.toFloat() / totalBytes)
                    }
                }
            }
        }.body()
    }



    suspend fun downloadFile(
        url: String,
        startByte: Long = 0L,
        onProgress: (Long, Long) -> Unit
    ): DownloadedFile = httpClient.prepareGet(url) {
        if (startByte > 0) header(HttpHeaders.Range, "bytes=$startByte-")
    }.execute { response ->
        // 1. Extract Metadata from Headers
        val contentDisposition = response.headers[HttpHeaders.ContentDisposition]
        val contentType = response.contentType()

        val fileName = contentDisposition?.let {
            ContentDisposition.parse(it).parameter("filename")
        } ?: url.substringAfterLast("/").substringBefore("?")

        val extension = fileName.substringAfterLast(".", contentType?.contentSubtype ?: "bin")
        val totalLength = (response.contentLength() ?: 0L) + startByte

        val metadata = FileMetaData(
            name = fileName,
            extension = extension,
            contentType = contentType?.toString() ?: "application/octet-stream",
            size = totalLength
        )

        // 2. Stream Data Efficiently
        val channel = response.bodyAsChannel()
        val packetBuilder = BytePacketBuilder()
        var currentBytes = startByte

        try {
            while (!channel.isClosedForRead) {
                val packet = channel.readRemaining(65536) // 64KB chunks
                while (!packet.exhausted()) {
                    val bytes = packet.readBytes()
                    packetBuilder.writeFully(bytes)
                    currentBytes += bytes.size
                    onProgress(currentBytes, totalLength)
                }
            }
        } finally {
            channel.cancel()
        }

        DownloadedFile(
            metadata = metadata,
            bytes = packetBuilder.build().readByteArray()
        )
    }


}