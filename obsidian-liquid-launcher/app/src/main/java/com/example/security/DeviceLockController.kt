package com.example.security

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

sealed interface DeviceLockResult {
    data object AdminAuthorizationRequired : DeviceLockResult
    data object LockRequested : DeviceLockResult
    data class Failed(val message: String) : DeviceLockResult
}

class DeviceLockController(private val context: Context) {
    private val adminComponent = ComponentName(context, ObsidianDeviceAdminReceiver::class.java)
    private val devicePolicyManager = context.getSystemService(DevicePolicyManager::class.java)

    fun isAdminActive(): Boolean =
        devicePolicyManager?.isAdminActive(adminComponent) == true

    fun createAdminActivationIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Obsidian uses Android's force-lock policy only when you tap Lock device. " +
                    "Android continues to control your PIN, password, fingerprint, and face authentication."
            )
        }

    fun requestDeviceLock(): DeviceLockResult {
        val manager = devicePolicyManager
            ?: return DeviceLockResult.Failed("Android device-lock service is unavailable")
        if (!manager.isAdminActive(adminComponent)) {
            return DeviceLockResult.AdminAuthorizationRequired
        }
        return try {
            manager.lockNow()
            DeviceLockResult.LockRequested
        } catch (error: SecurityException) {
            DeviceLockResult.Failed(error.message ?: "Android denied the device-lock request")
        }
    }
}
