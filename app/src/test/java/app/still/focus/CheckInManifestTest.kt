package app.still.focus

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

/** Permission and component contracts for the optional background feature. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CheckInManifestTest {
    private val app get() = ApplicationProvider.getApplicationContext<StillApplication>()

    @Suppress("DEPRECATION")
    private fun permissions(): Set<String> = app.packageManager
        .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toSet()

    @Test fun theMonitoringServiceIsPrivateAndDeclaresItsActualForegroundUse() {
        @Suppress("DEPRECATION")
        val service = app.packageManager.getServiceInfo(
            ComponentName(app.packageName, "app.still.focus.CheckInService"), 0)
        assertFalse("Other apps must not control Still's monitoring service", service.exported)
        assertTrue(service.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE != 0)
        val permissions = permissions()
        assertTrue(Manifest.permission.FOREGROUND_SERVICE in permissions)
        assertTrue(Manifest.permission.FOREGROUND_SERVICE_SPECIAL_USE in permissions)
    }

    @Test fun overlayFeatureDoesNotAcquireAlarmCallOrAccessibilityPrivileges() {
        val permissions = permissions()
        assertTrue(Manifest.permission.SYSTEM_ALERT_WINDOW in permissions)
        assertTrue(Manifest.permission.POST_NOTIFICATIONS in permissions)
        assertFalse(Manifest.permission.USE_FULL_SCREEN_INTENT in permissions)
        assertFalse(Manifest.permission.READ_PHONE_STATE in permissions)
        assertFalse(Manifest.permission.CALL_PHONE in permissions)
        assertFalse(Manifest.permission.BIND_ACCESSIBILITY_SERVICE in permissions)
        @Suppress("DEPRECATION")
        val services = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_SERVICES).services.orEmpty()
        assertFalse(services.any { it.permission == Manifest.permission.BIND_ACCESSIBILITY_SERVICE })
    }

    @Test fun missingOverlayConsentDoesNotSilentlyEnableMonitoringOrOpenSettings() {
        // This is a hermetic Robolectric application, never a connected device's preferences.
        app.getSharedPreferences("still_checkins", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        ShadowSettings.setCanDrawOverlays(false)
        val controller = CheckInController.get(app)
        assertFalse(controller.options.value.enabled)
        assertFalse(controller.start())
        assertFalse(controller.options.value.enabled)
        assertFalse(controller.status.value.running)
        assertFalse(controller.status.value.overlayVisible)
        assertNotNull("The user needs an explanation for the unavailable feature", controller.status.value.lastError)
        assertNull("Permission requests belong to the visible, explicit setup action", shadowOf(app).nextStartedActivity)
        assertNull("No service should start before overlay consent", shadowOf(app).nextStartedService)
    }
}
