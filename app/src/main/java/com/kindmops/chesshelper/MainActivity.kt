
package com.kindmops.chesshelper

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var projectionManager: MediaProjectionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        projectionManager = getSystemService(
            MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val title = TextView(this).apply {
            text = "♟ ChessHelper"
            textSize = 30f
        }

        status = TextView(this).apply {
            text = "Готов к работе"
            textSize = 18f
            setPadding(0, 32, 0, 32)
        }

        val captureButton = Button(this).apply {
            text = "Захватить экран"
            setOnClickListener {
                val intent = projectionManager.createScreenCaptureIntent()
                startActivityForResult(intent, REQUEST_CAPTURE)
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(captureButton)

        setContentView(layout)
    }

    @Deprecated("Using the activity result callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                val serviceIntent = Intent(
                    this,
                    ScreenCaptureService::class.java
                ).apply {
                    putExtra("resultCode", resultCode)
                    putExtra("data", data)
                }

                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }

                status.text = "Захват экрана запущен..."
            } else {
                status.text = "Разрешение не предоставлено"
            }
        }
    }

    companion object {
        private const val REQUEST_CAPTURE = 1001
    }
}
