# DSL Effect Project

Effect Camera starter for Android (Kotlin + OpenGL ES / CameraX): live sunlight & pleasant glow shaders, `when`-based effect switching, and photo capture pipeline.

## Structure

- `android/camera/EffectCameraConfig.kt` — `CameraEffect` enum, preset configs, and `when`-based uniform/mode dispatch.
- `android/camera/SunlightEffectRenderer.kt` — `GLSurfaceView.Renderer` handling `OES` camera frames, sunlight/pleasant shader switching, and `glReadPixels` photo snapshot export.
- `android/shaders/sunlight_oes.frag` — Fragment shader (`NONE`, `PLEASANT_GLOW`, `SUNLIGHT_GOLDEN`, `SUNLIGHT_RAYS`).
- `android/shaders/passthrough_oes.vert` — Vertex shader for external camera textures.
- `android/docs/CAMERA_SETUP.md` — Wiring notes for CameraX / WebRTC / Media3.
