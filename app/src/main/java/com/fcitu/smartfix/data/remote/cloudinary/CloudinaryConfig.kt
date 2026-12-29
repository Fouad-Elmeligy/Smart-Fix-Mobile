package com.fcitu.smartfix.data.remote.cloudinary

/**
 * Cloudinary settings that make problem photos visible on every device:
 * the booking flow uploads them and stores the returned https URLs in the
 * order instead of paths that only exist on the customer's phone.
 *
 * Fill the two values from your Cloudinary dashboard (the free plan works):
 * - CLOUD_NAME: Dashboard home -> "Cloud name".
 * - UPLOAD_PRESET: Settings -> Upload -> Upload presets -> Add upload preset,
 *   set "Signing mode" to Unsigned, save, and copy its name. Recommended
 *   restrictions on the preset: allowed formats jpeg/png/webp and a max
 *   file size of ~10 MB, so the preset can't be abused from the app key.
 *
 * While either value is blank the app keeps the old behavior: photos stay
 * device-local and no upload is attempted.
 */
object CloudinaryConfig {
    const val CLOUD_NAME = ""
    const val UPLOAD_PRESET = ""
    const val FOLDER = "smartfix/problem_photos"

    val isConfigured: Boolean
        get() = CLOUD_NAME.isNotBlank() && UPLOAD_PRESET.isNotBlank()
}
