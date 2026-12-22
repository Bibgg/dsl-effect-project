package com.bibgg.dsleffect.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

data class FaceBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val eyeCenterY: Float? = null,
    val rollDegrees: Float = 0f
)

class FaceOverlayCompositor {

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    fun drawEffectOverlay(
        canvas: Canvas,
        effect: CameraEffect,
        overlayBitmap: Bitmap?,
        face: FaceBox?,
        frameWidth: Int,
        frameHeight: Int
    ) {
        if (effect.kind != EffectKind.FACE_OVERLAY || overlayBitmap == null || face == null) {
            return
        }

        val targetRect = computeAnchorRect(effect.anchor, face, frameWidth, frameHeight)
        val cx = targetRect.centerX()
        val cy = targetRect.centerY()

        canvas.save()
        canvas.rotate(face.rollDegrees, cx, cy)
        canvas.drawBitmap(overlayBitmap, null, targetRect, paint)
        canvas.restore()
    }

    private fun computeAnchorRect(
        anchor: FaceAnchor,
        face: FaceBox,
        frameWidth: Int,
        frameHeight: Int
    ): RectF {
        val w = (face.right - face.left).coerceAtLeast(1f)
        val h = (face.bottom - face.top).coerceAtLeast(1f)
        val eyeY = face.eyeCenterY ?: (face.top + h * 0.38f)

        return when (anchor) {
            FaceAnchor.FOREHEAD_HAT -> RectF(
                face.left - w * 0.12f,
                (face.top - h * 0.55f).coerceAtLeast(0f),
                face.right + w * 0.12f,
                face.top + h * 0.18f
            )
            FaceAnchor.EYES -> RectF(
                face.left + w * 0.06f,
                eyeY - h * 0.16f,
                face.right - w * 0.06f,
                eyeY + h * 0.16f
            )
            FaceAnchor.NOSE_CHEEKS -> RectF(
                face.left + w * 0.12f,
                face.top + h * 0.38f,
                face.right - w * 0.12f,
                face.top + h * 0.78f
            )
            FaceAnchor.FULL_FACE -> RectF(
                face.left - w * 0.15f,
                (face.top - h * 0.28f).coerceAtLeast(0f),
                face.right + w * 0.15f,
                (face.bottom + h * 0.12f).coerceAtLeast(frameHeight * 0.1f)
            )
            FaceAnchor.NONE -> RectF(0f, 0f, 0f, 0f)
        }
    }
}
