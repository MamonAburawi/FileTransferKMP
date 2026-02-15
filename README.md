# File Transfer (KMP)

A high-performance, streaming file transfer  built for **Kotlin Multiplatform** and **Compose Multiplatform**. It handles concurrent downloads and uploads with low memory overhead and real-time UI feedback.

---

## ✨ Features

* **Chunked Streaming**: Uses 64KB buffers via Ktor `ByteReadChannel` to prevent `OutOfMemory` errors by processing data in small pieces rather than loading entire files into RAM.
* **Advanced Tracking**: Real-time speed calculation and human-readable progress strings.
* **Logic**: 



* **Resumable Downloads**: Supports HTTP `Range` headers, allowing users to pause and resume large transfers without losing progress.
* **Clean Architecture**: Refactor-ready Compose components separated into specific concerns (`UploadSection`, `DownloadInputBar`, `DownloadHistoryList`).
* **Cross-Platform Saving**: Deeply integrated with **FileKit** for native "Save-As" dialogs across Android, iOS, and Desktop.

---

## 📦 Installation

Add the following dependencies to your `build.gradle.kts`:

```kotlin
dependencies {
    // File Dialogs & Picking
    implementation("io.github.vinceglb:filekit-dialogs:0.12.0")
    implementation("com.mohamedrejeb.calf:calf-file-picker:0.8.0")

    // Ktor Networking
    implementation("io.ktor:ktor-client-cio:$ktor_version")

}


// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        // add this line
        maven { url = uri("https://jitpack.io") }
    }
}



```





Contributions are welcome! Please feel free to submit a Pull Request.

**Next Step:** Would you like me to generate a `CHANGELOG.md` or a `CONTRIBUTING.md` file to accompany this README?
