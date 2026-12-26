package com.photoboooth.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Takes one upright photo, at most 1080 px wide to keep memory low. */
suspend fun LifecycleCameraController.capture(mirror: Boolean): Bitmap =
    suspendCancellableCoroutine { cont ->
        takePicture(Dispatchers.Default.asExecutor(), object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                try {
                    val rotation = image.imageInfo.rotationDegrees
                    val raw = image.toBitmap()
                    val width = if (rotation % 180 == 0) raw.width else raw.height
                    val scale = minOf(1f, 1080f / width)
                    val m = Matrix().apply {
                        postRotate(rotation.toFloat())
                        postScale(if (mirror) -scale else scale, scale)
                    }
                    cont.resume(Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true))
                } catch (e: Exception) {
                    cont.resumeWithException(e)
                } finally {
                    image.close()
                }
            }

            override fun onError(exception: ImageCaptureException) {
                cont.resumeWithException(exception)
            }
        })
    }
