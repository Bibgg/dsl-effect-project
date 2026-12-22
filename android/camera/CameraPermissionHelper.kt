package com.bibgg.dsleffect.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat

object CameraPermissionHelper {
    const val CAMERA_PERMISSION: String = Manifest.permission.CAMERA

    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, CAMERA_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    fun requestCameraPermission(launcher: ActivityResultLauncher<String>) {
        launcher.launch(CAMERA_PERMISSION)
    }
}
