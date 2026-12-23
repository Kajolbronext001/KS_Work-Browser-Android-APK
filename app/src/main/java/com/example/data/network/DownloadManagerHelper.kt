package com.example.data.network

import android.content.Context
import android.webkit.URLUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object DownloadManagerHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun downloadFile(
        context: Context,
        profileId: String,
        url: String,
        mimeType: String?,
        contentDisposition: String?
    ): Result<Triple<String, File, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "download_${System.currentTimeMillis()}" }
            val dir = File(context.filesDir, "profiles/$profileId/downloads").apply { mkdirs() }
            val targetFile = File(dir, guessedName)

            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code} downloading file")
                }
                val body = response.body ?: error("Empty response body")
                FileOutputStream(targetFile).use { output ->
                    body.byteStream().use { input ->
                        input.copyTo(output)
                    }
                }
                Triple(guessedName, targetFile, targetFile.length())
            }
        }
    }
}
