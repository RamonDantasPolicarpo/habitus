package dev.ramondantas.habitus.data.sync

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * Lightweight Google Drive v3 REST client scoped to the hidden `appDataFolder` space.
 */
class DriveAppDataClient {

    fun findBackupFileId(
        accessToken: String,
        fileName: String = DEFAULT_FILE_NAME
    ): String? {
        val escapedName = fileName.replace("\\", "\\\\").replace("'", "\\'")
        val query = URLEncoder.encode("name = '$escapedName' and trashed = false", "UTF-8")
        val endpoint = "$DRIVE_FILES_URL?spaces=appDataFolder&fields=files(id,name,modifiedTime)&q=$query"

        val response = executeRequest(
            url = endpoint,
            method = "GET",
            accessToken = accessToken
        )
        val files = JSONObject(response).optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
    }

    fun downloadBackupJson(
        accessToken: String,
        fileId: String
    ): String {
        val encodedId = URLEncoder.encode(fileId, "UTF-8")
        val endpoint = "$DRIVE_FILES_URL/$encodedId?alt=media"
        return executeRequest(
            url = endpoint,
            method = "GET",
            accessToken = accessToken
        )
    }

    fun uploadBackupJson(
        accessToken: String,
        existingFileId: String?,
        jsonContent: String,
        fileName: String = DEFAULT_FILE_NAME
    ): String {
        return if (existingFileId != null) {
            val encodedId = URLEncoder.encode(existingFileId, "UTF-8")
            val endpoint = "$DRIVE_UPLOAD_URL/$encodedId?uploadType=media&fields=id"
            val response = executeRequest(
                url = endpoint,
                method = "PATCH",
                accessToken = accessToken,
                contentType = "application/json; charset=UTF-8",
                body = jsonContent
            )
            JSONObject(response).optString("id", existingFileId)
        } else {
            val boundary = "habitus_boundary_${UUID.randomUUID()}"
            val metadata = JSONObject().apply {
                put("name", fileName)
                put("parents", JSONArray().put("appDataFolder"))
            }.toString()

            val multipartBody = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadata).append("\r\n")
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(jsonContent).append("\r\n")
                append("--").append(boundary).append("--\r\n")
            }

            val endpoint = "$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id"
            val response = executeRequest(
                url = endpoint,
                method = "POST",
                accessToken = accessToken,
                contentType = "multipart/related; boundary=$boundary",
                body = multipartBody
            )
            JSONObject(response).getString("id")
        }
    }

    private fun executeRequest(
        url: String,
        method: String,
        accessToken: String,
        contentType: String? = null,
        body: String? = null
    ): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            if (contentType != null) {
                setRequestProperty("Content-Type", contentType)
            }
            if (body != null) {
                doOutput = true
            }
        }

        return try {
            if (body != null) {
                connection.outputStream.use { stream ->
                    stream.write(body.toByteArray(StandardCharsets.UTF_8))
                }
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                throw IOException("Google Drive API error ($status): $responseText")
            }
            responseText
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_FILE_NAME = "habitus_sync.json"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
    }
}
