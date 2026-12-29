package com.fcitu.smartfix.data.remote.cloudinary

import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.repository.ImageUploader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Uploads images to Cloudinary through the plain REST multipart endpoint,
 * so no Cloudinary SDK dependency is needed — OkHttp is already in the
 * project. Auth uses an unsigned upload preset (see [CloudinaryConfig]).
 */
class CloudinaryImageUploader(
    okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
) : ImageUploader {

    private val client = okHttpClient
    private val json = Json { ignoreUnknownKeys = true }

    override val isConfigured: Boolean
        get() = CloudinaryConfig.isConfigured

    override suspend fun upload(file: File): String = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", CloudinaryConfig.UPLOAD_PRESET)
            .addFormDataPart("folder", CloudinaryConfig.FOLDER)
            .addFormDataPart(
                "file",
                file.name,
                file.asRequestBody("image/jpeg".toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/${CloudinaryConfig.CLOUD_NAME}/image/upload")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw SmartFixException("Photo upload failed (HTTP ${response.code})")
            }
            val secureUrl = runCatching {
                json.parseToJsonElement(responseBody)
                    .jsonObject["secure_url"]
                    ?.jsonPrimitive?.content
            }.getOrNull()
            if (secureUrl.isNullOrBlank()) {
                throw SmartFixException("Photo upload failed: unexpected server response")
            }
            secureUrl
        }
    }
}
