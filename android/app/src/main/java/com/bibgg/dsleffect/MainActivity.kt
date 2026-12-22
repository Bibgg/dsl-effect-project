package com.bibgg.dsleffect

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var tint: View
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else showPermissionMessage()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            permission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        val previewFrame = android.widget.FrameLayout(this)
        previewFrame.addView(previewView, android.widget.FrameLayout.LayoutParams(-1, -1))
        tint = View(this).apply { setBackgroundColor(Color.TRANSPARENT) }
        previewFrame.addView(tint, android.widget.FrameLayout.LayoutParams(-1, -1))

        val title = TextView(this).apply {
            text = "DSL EFFECT CAMERA"
            textSize = 19f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(12, 18, 12, 12)
        }
        root.addView(title)
        root.addView(previewFrame, LinearLayout.LayoutParams(-1, 0, 1f))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 12, 10, 18)
            setBackgroundColor(Color.rgb(18, 20, 27))
        }
        val hint = TextView(this).apply {
            text = "Choose a live preview look"
            setTextColor(Color.LTGRAY)
            textSize = 13f
            gravity = Gravity.CENTER
        }
        controls.addView(hint)
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER }
        val looks = listOf(
            "Natural" to Color.TRANSPARENT,
            "Golden" to 0x33FFB347,
            "Rose" to 0x33FF6688,
            "Cool" to 0x334D9DFF,
            "Violet" to 0x334F22AA
        )
        looks.forEach { (name, color) ->
            val button = Button(this).apply {
                text = name
                textSize = 10f
                isAllCaps = false
                setOnClickListener { tint.setBackgroundColor(color.toInt()) }
            }
            row.addView(button, LinearLayout.LayoutParams(0, -2, 1f))
        }
        controls.addView(row)
        root.addView(controls)
        setContentView(root)
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val selector = CameraSelector.DEFAULT_FRONT_CAMERA
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview)
            } catch (_: Exception) {
                try {
                    provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                } catch (_: Exception) {
                    showPermissionMessage()
                }
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun showPermissionMessage() {
        val message = TextView(this).apply {
            text = "Camera permission is needed to show the live preview. Enable it in Android Settings."
            setTextColor(Color.WHITE)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
        }
        setContentView(message)
    }
}
