# Camera Integration Notes

1. **Preview + Capture:** Attach `SunlightEffectRenderer` to a `GLSurfaceView`, pass the callback `SurfaceTexture` into `CameraX` (`Preview.SurfaceProvider` via `Surface(surfaceTexture)`) or `Camera2`.
2. **Photo Capture:** Call `renderer.requestPhotoCapture()` on shutter tap. It reads the rendered frame (`glReadPixels`), flips it vertically, and returns a `Bitmap` to save as JPEG/PNG.
3. **Call / Video Pipeline:** Reuse the same `EffectDsl.resolveParams(...)` state for live video call `when` dispatch so local preview and outgoing frames stay consistent.
