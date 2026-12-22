# DSL Effect Project

Effect Camera starter for Android (Kotlin + OpenGL ES / CameraX): live sunlight & pleasant glow shaders, `when`-based effect switching, face overlay anchors, camera permissions, photo capture pipeline, and GitHub Actions CI.

## Structure

- `android/app/src/main/AndroidManifest.xml` — Camera permission, hardware feature flags, and call/media permissions.
- `android/camera/CameraPermissionHelper.kt` — Runtime permission check, request launcher helper, and app settings fallback.
- `android/camera/EffectCameraConfig.kt` — `CameraEffect` enum (top 5 starter effects), preset configs, and `when`-based uniform/mode dispatch.
- `android/camera/FaceOverlayCompositor.kt` — Face anchor/roll compositor for overlays (`FROG_HAT`, `CAT_EARS_WHISKERS`, `MONKEY_MASK`, `HEART_GLASSES`).
- `android/camera/SunlightEffectRenderer.kt` — `GLSurfaceView.Renderer` handling `OES` camera frames, sunlight/pleasant shader switching, and `glReadPixels` photo snapshot export.
- `android/assets/effects_top5.json` — Starter effect catalog manifest.
- `android/shaders/sunlight_oes.frag` — Fragment shader (`NONE`, `PLEASANT_GLOW`, `SUNLIGHT_GOLDEN`, `SUNLIGHT_RAYS`).
- `android/shaders/passthrough_oes.vert` — Vertex shader for external camera textures.
- `android/docs/CAMERA_SETUP.md` — Wiring notes for CameraX / WebRTC / Media3.
- `.github/workflows/ci.yml` — GitHub Actions validation workflow for JSON manifests, shaders, permissions, and Kotlin modules.
