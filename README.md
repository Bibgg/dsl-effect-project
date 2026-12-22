# DSL Effect Project

Effect Camera starter for Android (Kotlin + OpenGL ES / CameraX): live sunlight & pleasant glow shaders, `when`-based effect switching, face overlay anchors, camera permission helper, photo capture pipeline, and GitHub Actions APK CI/CD.

## Structure

- `android/app/src/main/AndroidManifest.xml` — Camera permission (`android.permission.CAMERA`) and hardware feature declaration.
- `android/camera/CameraPermissionHelper.kt` — Runtime permission check and `ActivityResultLauncher` helper.
- `android/camera/EffectCameraConfig.kt` — `CameraEffect` enum (top 5 starter effects), preset configs, and `when`-based uniform/mode dispatch.
- `android/camera/FaceOverlayCompositor.kt` — `FaceBox` anchor mapping (`FOREHEAD_HAT`, `EYES`, `NOSE_CHEEKS`, `FULL_FACE`) and rotation compositor.
- `android/camera/SunlightEffectRenderer.kt` — `GLSurfaceView.Renderer` handling `OES` camera frames, sunlight/pleasant shader switching, and `glReadPixels` photo snapshot export.
- `android/assets/effects_top5.json` — Starter 5-effect manifest.
- `android/shaders/sunlight_oes.frag` — Fragment shader (`NONE`, `PLEASANT_GLOW`, `SUNLIGHT_GOLDEN`, `SUNLIGHT_RAYS`).
- `android/shaders/passthrough_oes.vert` — Vertex shader for external camera textures.
- `android/docs/CAMERA_SETUP.md` — Wiring notes for CameraX / WebRTC / Media3.
- `.github/workflows/build-apk.yml` — GitHub Actions workflow to assemble and upload the debug APK when Gradle files are present.
