package com.fcitu.smartfix.domain.repository

import java.io.File

/**
 * Uploads a local image file and returns a URL that can be loaded from any
 * device — the order's problem photos must be visible on the technician's
 * phone too, not only on the customer's device that picked them.
 */
interface ImageUploader {
    /** False while no upload backend is configured; callers keep local paths then. */
    val isConfigured: Boolean

    /**
     * Blocking upload — call from Dispatchers.IO.
     * Throws SmartFixException on failure.
     */
    suspend fun upload(file: File): String
}
