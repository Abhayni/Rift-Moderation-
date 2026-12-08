package com.example.security

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 30, 31, 33, 34, 35, 36])
class DeviceLockControllerTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `device lock requires explicit administrator authorization`() {
        val controller = DeviceLockController(context)

        assertEquals(DeviceLockResult.AdminAuthorizationRequired, controller.requestDeviceLock())
    }

    @Test
    @Suppress("DEPRECATION")
    fun `admin activation asks Android for force lock authorization`() {
        val controller = DeviceLockController(context)
        val intent = controller.createAdminActivationIntent()

        assertEquals(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN, intent.action)
        assertEquals(
            ComponentName(context, ObsidianDeviceAdminReceiver::class.java),
            intent.getParcelableExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN)
        )
        assertNotNull(intent.getCharSequenceExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION))
    }
}
