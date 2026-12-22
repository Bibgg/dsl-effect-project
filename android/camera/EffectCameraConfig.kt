package com.bibgg.dsleffect.camera

enum class EffectKind {
    SHADER,
    FACE_OVERLAY
}

enum class FaceAnchor {
    NONE,
    FULL_FACE,
    FOREHEAD_HAT,
    EYES,
    NOSE_CHEEKS
}

enum class CameraEffect(
    val modeId: Int,
    val kind: EffectKind,
    val anchor: FaceAnchor,
    val assetName: String?
) {
    NONE(0, EffectKind.SHADER, FaceAnchor.NONE, null),
    SUNLIGHT_GOLDEN(1, EffectKind.SHADER, FaceAnchor.NONE, null),
    FROG_HAT(2, EffectKind.FACE_OVERLAY, FaceAnchor.FOREHEAD_HAT, "overlays/frog_hat.png"),
    CAT_EARS_WHISKERS(3, EffectKind.FACE_OVERLAY, FaceAnchor.FULL_FACE, "overlays/cat_ears_whiskers.png"),
    MONKEY_MASK(4, EffectKind.FACE_OVERLAY, FaceAnchor.FULL_FACE, "overlays/monkey_mask.png"),
    HEART_GLASSES(5, EffectKind.FACE_OVERLAY, FaceAnchor.EYES, "overlays/heart_glasses.png")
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
    fun topFivePresets(): List<CameraEffect> = listOf(
        CameraEffect.SUNLIGHT_GOLDEN,
        CameraEffect.FROG_HAT,
        CameraEffect.CAT_EARS_WHISKERS,
        CameraEffect.MONKEY_MASK,
        CameraEffect.HEART_GLASSES
    )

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
            CameraEffect.SUNLIGHT_GOLDEN -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.30f,
                sunX = mirroredSunX,
                sunY = 0.15f,
                isFrontCamera = isFrontCamera
            )
            CameraEffect.FROG_HAT -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.12f,
                sunX = mirroredSunX,
                sunY = 0.14f,
                isFrontCamera = isFrontCamera
            )
            CameraEffect.CAT_EARS_WHISKERS -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.15f,
                sunX = mirroredSunX,
                sunY = 0.18f,
                isFrontCamera = isFrontCamera
            )
            CameraEffect.MONKEY_MASK -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.05f,
                sunX = mirroredSunX,
                sunY = 0.20f,
                isFrontCamera = isFrontCamera
            )
            CameraEffect.HEART_GLASSES -> EffectParams(
                effect = effect,
                intensity = clampedIntensity,
                rayStrength = 0.22f,
                sunX = mirroredSunX,
                sunY = 0.16f,
                isFrontCamera = isFrontCamera
            )
        }
    }
}
