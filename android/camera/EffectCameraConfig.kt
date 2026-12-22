package com.bibgg.dsleffect.camera

enum class CameraEffect(val modeId: Int) {
    NONE(0),
    PLEASANT_GLOW(1),
    SUNLIGHT_GOLDEN(2),
    SUNLIGHT_RAYS(3)
}

data class EffectParams(
    val effect: CameraEffect = CameraEffect.SUNLIGHT_GOLDEN,
    val intensity: Float = 0.65f,
    val rayStrength: Float = 0.35f,
    val sunX: Float = 0.85f,
    val sunY: Float = 0.15f,
    val isFrontCamera: Boolean = true
)

object EffectDsl {
    fun resolveParams(
        effect: CameraEffect,
        intensity: Float,
        isFrontCamera: Boolean
    ): EffectParams {
        val clampedIntensity = intensity.coerceIn(0f, 1f)
        val mirroredSunX = if (isFrontCamera) 0.15f else 0.85f

        return when (effect) {
            CameraEffect.NONE -> EffectParams(
                effect = effect,
                intensity = 0f,
                rayStrength = 0f,
                sunX = mirroredSunX,
                sunY = 0.15f,
                isFrontCamera = isFrontCamera
            )
            CameraEffect.PLEASANT_GLOW -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.08f,
                sunX = mirroredSunX,
                sunY = 0.20f,
                isFrontCamera = isFrontCamera
            )
            CameraEffect.SUNLIGHT_GOLDEN -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.25f,
                sunX = mirroredSunX,
                sunY = 0.15f,
                isFrontCamera = isFrontCamera
            )
            CameraEffect.SUNLIGHT_RAYS -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.65f,
                sunX = mirroredSunX,
                sunY = 0.12f,
                isFrontCamera = isFrontCamera
            )
        }
    }
}
