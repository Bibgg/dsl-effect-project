package com.bibgg.dsleffect

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.SurfaceTexture
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.bibgg.dsleffect.camera.EffectParams
import com.bibgg.dsleffect.camera.SunlightEffectRenderer
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private lateinit var glView: GLSurfaceView
    private lateinit var renderer: SunlightEffectRenderer
    private lateinit var cameraLabel: TextView
    private lateinit var effectLabel: TextView
    private var provider: ProcessCameraProvider? = null
    private var useFront = true
    private var cameraSurface: Surface? = null
    private var cameraTexture: SurfaceTexture? = null
    private var selectedMode = 0
    private var intensity = 0.78f
    private var sunX = 0.18f
    private var sunY = 0.18f
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderer = SunlightEffectRenderer(
            assets.open("passthrough_oes.vert").bufferedReader().use { it.readText() },
            assets.open("sunlight_oes.frag").bufferedReader().use { it.readText() },
            { texture -> runOnUiThread { attachCameraSurface(texture) } },
            { bitmap -> runOnUiThread { savePhoto(bitmap) } }
        )
        buildScreen()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else permission.launch(Manifest.permission.CAMERA)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK) }
        val title = TextView(this).apply {
            text = "DSL EFFECT CAMERA"; textSize = 19f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(12, 12, 12, 6)
        }
        cameraLabel = TextView(this).apply {
            text = "FRONT CAMERA"; textSize = 12f; setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER; setPadding(8, 4, 8, 6)
        }
        glView = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            setOnTouchListener { view, event ->
                if (selectedMode != 2) return@setOnTouchListener false
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        sunX = (event.x / view.width.coerceAtLeast(1)).coerceIn(0.02f, 0.98f)
                        sunY = (event.y / view.height.coerceAtLeast(1)).coerceIn(0.02f, 0.98f)
                        applyEffect()
                        true
                    }
                    else -> true
                }
            }
        }
        root.addView(title)
        root.addView(cameraLabel)
        root.addView(glView, LinearLayout.LayoutParams(-1, 0, 1f))

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(10, 8, 10, 12)
            setBackgroundColor(Color.rgb(18, 20, 27))
        }
        effectLabel = TextView(this).apply {
            text = "IPHONE CLEAR"; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            textSize = 14f; setPadding(4, 4, 4, 6)
        }
        panel.addView(effectLabel)

        val scroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val effects = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val presets = listOf(
            Triple("iPhone Clear", 0, 0.78f),
            Triple("Mixing Light", 1, 0.72f),
            Triple("Sunlight", 2, 0.82f),
            Triple("Soft Bloom", 3, 0.58f),
            Triple("Monkey Max", 4, 0.88f)
        )
        presets.forEach { preset ->
            effects.addView(Button(this).apply {
                text = preset.first; isAllCaps = false
                setOnClickListener {
                    selectedMode = preset.second
                    intensity = preset.third
                    effectLabel.text = preset.first.uppercase()
                    applyEffect()
                }
            })
        }
        scroll.addView(effects)
        panel.addView(scroll)

        val hint = TextView(this).apply {
            text = "Monkey Max = face center में बंदर mask | Sunlight = उँगली से सूरज खिसकाओ | iPhone Clear = साफ sharp photo"
            setTextColor(Color.LTGRAY); textSize = 11f; gravity = Gravity.CENTER
            setPadding(4, 2, 4, 5)
        }
        panel.addView(hint)

        val strengthRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        strengthRow.addView(TextView(this).apply { text = "Strength"; setTextColor(Color.WHITE) })
        strengthRow.addView(SeekBar(this).apply {
            max = 100; progress = 78
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    intensity = progress / 100f; applyEffect()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        panel.addView(strengthRow)

        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER }
        actions.addView(Button(this).apply {
            text = "Switch camera"; isAllCaps = false
            setOnClickListener { useFront = !useFront; bindCamera() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(Button(this).apply {
            text = "TAKE PHOTO"; isAllCaps = false
            setOnClickListener { glView.queueEvent { renderer.requestPhotoCapture() } }
        }, LinearLayout.LayoutParams(0, -2, 1.2f))
        panel.addView(actions)
        root.addView(panel)
        setContentView(root)
        applyEffect()
    }

    private fun applyEffect() {
        renderer.effectParams = EffectParams(
            effect = if (selectedMode == 4) com.bibgg.dsleffect.camera.CameraEffect.MONKEY_MASK
                     else com.bibgg.dsleffect.camera.CameraEffect.SUNLIGHT_GOLDEN,
            intensity = intensity,
            rayStrength = if (selectedMode == 2) 0.9f else 0.32f,
            sunX = if (useFront) 1f - sunX else sunX,
            sunY = sunY,
            isFrontCamera = useFront
        )
        renderer.setShaderMode(selectedMode)
    }

    private fun attachCameraSurface(texture: SurfaceTexture) {
        cameraTexture = texture
        cameraSurface = Surface(texture)
        bindCamera()
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            provider = future.get()
            if (cameraSurface != null) bindCamera()
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCamera() {
        val cameraProvider = provider ?: return
        val surface = cameraSurface ?: return
        val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        try {
            if (!cameraProvider.hasCamera(selector)) {
                Toast.makeText(this, "Camera unavailable", Toast.LENGTH_SHORT).show()
                useFront = !useFront
                return
            }
            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(ContextCompat.getMainExecutor(this)) { request: SurfaceRequest ->
                cameraTexture?.setDefaultBufferSize(request.resolution.width, request.resolution.height)
                request.provideSurface(surface, cameraExecutor) { }
            }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(this, selector, preview)
            cameraLabel.text = if (useFront) "FRONT CAMERA" else "BACK CAMERA"
            applyEffect()
        } catch (e: Exception) {
            Toast.makeText(this, "Camera could not start: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun savePhoto(bitmap: Bitmap) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "DSL_EFFECT_${System.currentTimeMillis()}.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/DSLEffectCamera")
            }
        }
        try {
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Gallery destination unavailable")
            // Near-lossless JPEG for clearer saved photos (iPhone-like output feel)
            contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 98, it) }
                ?: throw IllegalStateException("Could not write photo")
            Toast.makeText(this, "Photo saved (clear quality)", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Photo save failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        } finally { bitmap.recycle() }
    }

    override fun onResume() { super.onResume(); glView.onResume() }
    override fun onPause() { glView.onPause(); super.onPause() }
    override fun onDestroy() {
        provider?.unbindAll(); cameraSurface?.release(); cameraExecutor.shutdown(); super.onDestroy()
    }
}
