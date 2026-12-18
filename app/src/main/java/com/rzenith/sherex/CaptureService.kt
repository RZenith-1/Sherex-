
package com.rzenith.sherex

import android.app.*
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.provider.MediaStore
import android.content.pm.ServiceInfo
import java.io.IOException

class CaptureService : Service() {

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private val handler = Handler(Looper.getMainLooper())
    private var paused = false
    private var count = 0

    private val captureTask = object : Runnable {
        override fun run() {
            if (!paused && projection != null) {
                captureScreenshot()
            }

            if (projection != null) {
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            "START" -> {
                if (projection == null) {
                    startCapture(intent)
                }
            }

            "PAUSE" -> {
                paused = true
            }

            "RESUME" -> {
                paused = false
            }

            "STOP" -> {
                stopCapture()
            }
        }

        return START_NOT_STICKY
    }

    private fun startCapture(intent: Intent) {
        createNotificationChannel()

        val notification = Notification.Builder(this, "sherex_capture")
            .setContentTitle("Sherex está capturando")
            .setContentText("Captura de tela ativa a cada segundo.")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(1, notification)
        }

        val resultCode = intent.getIntExtra("resultCode", 0)

        val data: Intent? =
            if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra("data", Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra("data")
            }

        if (data == null) {
            stopCapture()
            return
        }

        try {
            val manager = getSystemService(
                MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(resultCode, data)

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi

            imageReader = ImageReader.newInstance(
                width,
                height,
                PixelFormat.RGBA_8888,
                3
            )

            projection?.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        stopCapture()
                    }
                },
                handler
            )

            virtualDisplay = projection?.createVirtualDisplay(
                "SherexCapture",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                handler
            )

            paused = false
            count = 0
            handler.postDelayed(captureTask, 1000)

        } catch (e: Exception) {
            stopCapture()
        }
    }

    private fun captureScreenshot() {
        val image = try {
            imageReader?.acquireLatestImage()
        } catch (e: Exception) {
            null
        } ?: return

        try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val width = image.width
            val height = image.height

            val paddedWidth = rowStride / pixelStride

            val bitmap = Bitmap.createBitmap(
                paddedWidth,
                height,
                Bitmap.Config.ARGB_8888
            )

            buffer.rewind()
            bitmap.copyPixelsFromBuffer(buffer)

            val cropped = Bitmap.createBitmap(
                bitmap,
                0,
                0,
                width,
                height
            )

            bitmap.recycle()

            saveScreenshot(cropped)
            cropped.recycle()

        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            image.close()
        }
    }

    private fun saveScreenshot(bitmap: Bitmap) {
        val values = ContentValues().apply {
            put(
                MediaStore.Images.Media.DISPLAY_NAME,
                "Sherex_${System.currentTimeMillis()}.jpg"
            )
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "Pictures/Sherex"
            )
            put(
                MediaStore.Images.Media.IS_PENDING,
                1
            )
        }

        val resolver = contentResolver
        val uri = resolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return

        try {
            resolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    85,
                    output
                )
            }

            values.clear()
            values.put(
                MediaStore.Images.Media.IS_PENDING,
                0
            )
            resolver.update(uri, values, null, null)

            count++

        } catch (e: IOException) {
            resolver.delete(uri, null, null)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "sherex_capture",
                "Captura Sherex",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager = getSystemService(
                NotificationManager::class.java
            )

            manager.createNotificationChannel(channel)
        }
    }

    private fun stopCapture() {
        handler.removeCallbacks(captureTask)

        virtualDisplay?.release()
        virtualDisplay = null

        imageReader?.close()
        imageReader = null

        projection?.stop()
        projection = null

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(captureTask)

        virtualDisplay?.release()
        imageReader?.close()
        projection?.stop()

        super.onDestroy()
    }
}
