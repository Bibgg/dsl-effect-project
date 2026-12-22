package com.bibgg.dsleffect.camera

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class SunlightEffectRenderer(
    private val vertexShaderSource: String,
    private val fragmentShaderSource: String,
    private val onSurfaceReady: (SurfaceTexture) -> Unit,
    private val onPhotoCaptured: (Bitmap) -> Unit
) : GLSurfaceView.Renderer {
    @Volatile var effectParams: EffectParams = EffectParams()
    @Volatile private var shaderMode: Int = 0
    @Volatile private var captureRequested = false
    private var surfaceTexture: SurfaceTexture? = null
    private var oesTextureId = 0
    private var programId = 0
    private var viewportWidth = 0
    private var viewportHeight = 0
    private val startTimeMs = System.currentTimeMillis()
    private val texMatrix = FloatArray(16)

    fun setShaderMode(mode: Int) { shaderMode = mode.coerceIn(0, 4) }
    fun requestPhotoCapture() { captureRequested = true }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        oesTextureId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        programId = buildProgram(vertexShaderSource, fragmentShaderSource)
        surfaceTexture = SurfaceTexture(oesTextureId).also(onSurfaceReady)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width; viewportHeight = height
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val tex = surfaceTexture ?: return
        try { tex.updateTexImage(); tex.getTransformMatrix(texMatrix) } catch (_: RuntimeException) { return }
        val params = effectParams
        val timeSec = (System.currentTimeMillis() - startTimeMs) / 1000f
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(programId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(programId, "uCamTexture"), 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(programId, "uTexMatrix"), 1, false, texMatrix, 0)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(programId, "uMode"), shaderMode)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programId, "uIntensity"), params.intensity)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programId, "uRayStrength"), params.rayStrength)
        GLES20.glUniform2f(GLES20.glGetUniformLocation(programId, "uSunPos"), params.sunX, params.sunY)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programId, "uTime"), timeSec)
        drawFullScreenQuad()
        if (captureRequested && viewportWidth > 0 && viewportHeight > 0) {
            captureRequested = false
            onPhotoCaptured(readPixelsBitmap(viewportWidth, viewportHeight))
        }
    }

    private fun drawFullScreenQuad() {
        val posHandle = GLES20.glGetAttribLocation(programId, "aPosition")
        val texHandle = GLES20.glGetAttribLocation(programId, "aTexCoord")
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val coords = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)
        val posBuf = ByteBuffer.allocateDirect(quad.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(quad); position(0) }
        val texBuf = ByteBuffer.allocateDirect(coords.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(coords); position(0) }
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 2, GLES20.GL_FLOAT, false, 0, posBuf)
        GLES20.glEnableVertexAttribArray(texHandle)
        GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, 0, texBuf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(texHandle)
    }

    private fun readPixelsBitmap(width: Int, height: Int): Bitmap {
        val buffer = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer)
        buffer.rewind()
        val raw = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        raw.copyPixelsFromBuffer(buffer)
        val flip = android.graphics.Matrix().apply { preScale(1f, -1f) }
        return Bitmap.createBitmap(raw, 0, 0, width, height, flip, true).also { raw.recycle() }
    }

    private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        return GLES20.glCreateProgram().also { program ->
            GLES20.glAttachShader(program, vertex); GLES20.glAttachShader(program, fragment); GLES20.glLinkProgram(program)
        }
    }

    private fun compileShader(type: Int, source: String): Int =
        GLES20.glCreateShader(type).also { shader -> GLES20.glShaderSource(shader, source); GLES20.glCompileShader(shader) }
}
