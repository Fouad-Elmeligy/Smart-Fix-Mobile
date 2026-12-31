package com.fcitu.smartfix.data.remote.cloudinary

import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.repository.ImageUploader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException

/**
 * Uploads images to Cloudinary through the plain REST multipart endpoint,
 * so no Cloudinary SDK dependency is needed — OkHttp is already in the
 * project. Auth uses an unsigned upload preset (see [CloudinaryConfig]).
 *
 * Hardening over the first version:
 * - the file is validated (exists, non-empty, <= 10 MB) before any network
 *   work, so bad inputs fail fast with a clear message;
 * - the real MIME type is sniffed from the file header (JPEG/PNG/WEBP — the
 *   formats the unsigned preset allows) instead of blindly claiming JPEG;
 * - Cloudinary's error message from the JSON body is surfaced instead of
 *   the bare HTTP code, and a JSON null is read as a real null
 *   (contentOrNull) instead of the string "null";
 * - enqueue() is bridged through suspendCancellableCoroutine — the OkHttp
 *   callback itself reads and closes the Response and resumes with a
 *   finished result, so cancelling the caller's coroutine cancels the
 *   underlying HTTP call and can never leak an open Response, and raw IO
 *   errors (offline / timeout) are mapped to one clear [SmartFixException]
 *   message here in the data layer instead of reaching the UI.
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
        validate(file)
        val mimeType = sniffImageMimeType(file)

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", CloudinaryConfig.UPLOAD_PRESET)
            .addFormDataPart("folder", CloudinaryConfig.FOLDER)
            .addFormDataPart("file", file.name, file.asRequestBody(mimeType.toMediaType()))
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/${CloudinaryConfig.CLOUD_NAME}/image/upload")
            .post(body)
            .build()

        try {
            executeUpload(request)
        } catch (e: CancellationException) {
            // The user left the screen — cancelling is not an upload failure,
            // so it propagates untouched instead of turning into an error.
            throw e
        } catch (e: IOException) {
            // Covers "no internet", connection timeout/reset and an
            // unreachable server alike: one clear domain message instead of
            // raw IO errors leaking to the presentation layer.
            throw SmartFixException(
                "Couldn't upload the photo, please check your internet connection and try again"
            )
        }
    }

    /**
     * Bridges OkHttp's async enqueue() into the coroutine world.
     *
     * Ownership of the [Response] stays entirely inside the OkHttp callback:
     * the callback reads the body, closes the response (via use {}) and
     * resumes the continuation with a finished [Result]. An open Response is
     * never handed across the suspension boundary, so cancelling the
     * coroutine mid-upload cannot leak it.
     */
    private suspend fun executeUpload(request: Request): String {
        val call = client.newCall(request)
        return suspendCancellableCoroutine { continuation ->
            // Leaving the booking screen cancels the caller's coroutine, which
            // also cancels the in-flight HTTP call and frees the connection.
            continuation.invokeOnCancellation { runCatching { call.cancel() } }

            call.enqueue(object : Callback {
                override fun onResponse(call: Call, response: Response) {
                    // Deliberately no isActive check: check-then-act would be a
                    // race by design. Resuming an already-cancelled continuation
                    // is handled atomically inside kotlinx.coroutines (the
                    // resume is silently ignored), and the response is closed
                    // by processResponse() either way — nothing leaks.
                    val outcome = processResponse(response)
                    continuation.resumeWith(outcome)
                }

                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(e)
                }
            })
        }
    }

    /**
     * Reads and closes the response exactly once and produces the final
     * outcome: the https URL on success, or a [SmartFixException] carrying
     * Cloudinary's own error message on failure.
     */
    private fun processResponse(response: Response): Result<String> = response.use { r ->
        // string() consumes the body — read it exactly once, before the status
        // check, so the error branch can also parse it.
        val responseBody = r.body?.string().orEmpty()

        val secureUrl = if (r.isSuccessful) parseSecureUrl(responseBody) else null
        when {
            secureUrl != null -> Result.success(secureUrl)
            r.isSuccessful -> Result.failure(
                SmartFixException("Photo upload failed: unexpected server response")
            )
            else -> Result.failure(
                SmartFixException(
                    "Photo upload failed: ${extractCloudinaryError(responseBody, r.code)}"
                )
            )
        }
    }

    /**
     * Parses {"secure_url": "..."} defensively. [contentOrNull] turns a JSON
     * null into a real Kotlin null (unlike content, which yields the string
     * "null"); a missing key or an unparseable body reads as null as well.
     */
    private fun parseSecureUrl(responseBody: String): String? = runCatching {
        json.parseToJsonElement(responseBody)
            .jsonObject["secure_url"]
            ?.jsonPrimitive
            ?.contentOrNull
    }.getOrNull()

    /** Fails fast on a missing, empty or oversized file, before any network work. */
    private fun validate(file: File) {
        if (!file.exists() || !file.isFile) {
            throw SmartFixException("The selected photo file is missing, please pick it again")
        }
        if (file.length() == 0L) {
            throw SmartFixException("The selected photo is empty, please pick another one")
        }
        if (file.length() > MAX_UPLOAD_BYTES) {
            throw SmartFixException("The selected photo is too large, the maximum is 10 MB")
        }
    }

    /**
     * Detects the real image format from the file header instead of trusting
     * the extension (the booking flow copies every picked photo into a
     * .jpg-named file, so the extension carries no truth). Only the three
     * formats the unsigned preset allows are accepted — anything else is
     * rejected locally with a clear message instead of an opaque
     * Cloudinary 400 after a wasted upload.
     */
    private fun sniffImageMimeType(file: File): String {
        val header = readFileHeader(file, 12)
        return when {
            header.size >= 3 && header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte() -> MIME_JPEG
            header.size >= PNG_MAGIC.size && header.copyOfRange(0, PNG_MAGIC.size).contentEquals(PNG_MAGIC) -> MIME_PNG
            header.size >= 12 && header.copyOfRange(0, 4).contentEquals(RIFF_MAGIC) && header.copyOfRange(8, 12).contentEquals(WEBP_MAGIC) -> MIME_WEBP
            else -> throw SmartFixException("Unsupported image format, please pick a JPG, PNG or WEBP photo")
        }
    }

    /** Reads at most [count] bytes from the start of the file (the magic-number header). */
    private fun readFileHeader(file: File, count: Int): ByteArray {
        val bytes = ByteArray(count)
        var offset = 0
        file.inputStream().use { input ->
            while (offset < count) {
                val read = input.read(bytes, offset, count - offset)
                if (read <= 0) break
                offset += read
            }
        }
        return bytes.copyOf(offset)
    }

    /**
     * Cloudinary answers failures with {"error":{"message": ...}} — surface
     * that message (it explains WHY, e.g. "Invalid image format") and fall
     * back to the HTTP code when the body isn't parseable. [contentOrNull]
     * keeps a JSON null from sneaking in as the text "null".
     */
    private fun extractCloudinaryError(responseBody: String, httpCode: Int): String {
        val message = runCatching {
            json.parseToJsonElement(responseBody)
                .jsonObject["error"]
                ?.jsonObject
                ?.get("message")
                ?.jsonPrimitive
                ?.contentOrNull
        }.getOrNull()
        return message?.takeIf { it.isNotBlank() } ?: "HTTP $httpCode"
    }

    private companion object {
        const val MAX_UPLOAD_BYTES = 10L * 1024 * 1024 // matches the preset's recommended cap
        const val MIME_JPEG = "image/jpeg"
        const val MIME_PNG = "image/png"
        const val MIME_WEBP = "image/webp"
        val PNG_MAGIC = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val RIFF_MAGIC = byteArrayOf(0x52, 0x49, 0x46, 0x46) // "RIFF"
        val WEBP_MAGIC = byteArrayOf(0x57, 0x45, 0x42, 0x50) // "WEBP"
    }
}
