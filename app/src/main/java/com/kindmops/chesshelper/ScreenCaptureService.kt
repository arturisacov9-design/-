
package com.kindmops.chesshelper

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import java.io.File
import java.io.FileOutputStream

class ScreenCaptureService : Service() {

    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var thread: HandlerThread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        createNotificationChannel()

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("ChessHelper")
            .setContentText("Получение скриншота экрана")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                1,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(1, notification)
        }

        val resultCode = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED

        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            intent?.getParcelableExtra("data")
        }

        if (data == null || resultCode != Activity.RESULT_OK) {
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val manager = getSystemService(
                Context.MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(resultCode, data)

            captureScreen()
        } catch (e: Exception) {
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun captureScreen() {
        val metrics = DisplayMetrics()

        @Suppress("DEPRECATION")
        val width = if (Build.VERSION.SDK_INT >= 30) {
            val bounds = getSystemService(
                android.view.WindowManager::class.java
            ).maximumWindowMetrics.bounds
            bounds.width()
        } else {
            val wm = getSystemService(
                Context.WINDOW_SERVICE
            ) as android.view.WindowManager
            wm.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels
        }

        @Suppress("DEPRECATION")
        val height = if (Build.VERSION.SDK_INT >= 30) {
            getSystemService(
                android.view.WindowManager::class.java
            ).maximumWindowMetrics.bounds.height()
        } else {
            metrics.heightPixels
        }

        val density = resources.displayMetrics.densityDpi

        thread = HandlerThread("ChessCapture").apply {
            start()
        }

        val handler = Handler(thread!!.looper)

        reader = ImageReader.newInstance(
            width,
            height,
            android.graphics.PixelFormat.RGBA_8888,
            2
        )

        projection?.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    stopSelf()
                }
            },
            handler
        )

        display = projection?.createVirtualDisplay(
            "ChessHelperCapture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface,
            null,
            handler
        )

        reader?.setOnImageAvailableListener({ imageReader ->
            val image = imageReader.acquireLatestImage() ?: return@setOnImageAvailableListener

            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width

                val fullBitmap = Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888
                )

                fullBitmap.copyPixelsFromBuffer(buffer)

                val bitmap = Bitmap.createBitmap(
                    fullBitmap,
                    0,
                    0,
                    width,
                    height
                )

                val file = File(cacheDir, "chess_screen.png")

                FileOutputStream(file).use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }

                fullBitmap.recycle()
                bitmap.recycle()

                sendBroadcast(
                    Intent("com.kindmops.chesshelper.SCREEN_CAPTURED")
                        .setPackage(packageName)
                        .putExtra("path", file.absolutePath)
                )

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                image.close()
                stopSelf()
            }

        }, handler)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ChessHelper Capture",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        reader?.close()
        display?.release()
        projection?.stop()
        thread?.quitSafely()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "chess_capture"
    }
}
