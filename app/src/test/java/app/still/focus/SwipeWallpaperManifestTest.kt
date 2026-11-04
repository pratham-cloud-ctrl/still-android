package app.still.focus

import android.Manifest
import android.app.WallpaperInfo
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.service.wallpaper.WallpaperService
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SwipeWallpaperManifestTest {
    private val app get() = ApplicationProvider.getApplicationContext<StillApplication>()

    @Suppress("DEPRECATION")
    @Test fun onlyTheAndroidWallpaperHostCanBindTheDiscoverableService() {
        val service = app.packageManager.getServiceInfo(ComponentName(app, StillWallpaperService::class.java), PackageManager.GET_META_DATA)
        assertTrue(service.exported)
        assertEquals(Manifest.permission.BIND_WALLPAPER, service.permission)
        assertTrue(service.metaData.getInt(WallpaperService.SERVICE_META_DATA) != 0)
        val permissions = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse("Binding is protected by Android, not requested as a new user permission", Manifest.permission.BIND_WALLPAPER in permissions)
    }

    @Suppress("DEPRECATION")
    @Test fun theSystemPickerCanReadTheWallpaperMetadataAndDescription() {
        val candidates = app.packageManager.queryIntentServices(Intent(WallpaperService.SERVICE_INTERFACE).setPackage(app.packageName), PackageManager.GET_META_DATA)
        val resolved = candidates.single { it.serviceInfo.name == StillWallpaperService::class.java.name }
        val info = WallpaperInfo(app, resolved)
        assertEquals(StillWallpaperService::class.java.name, info.serviceName)
        assertTrue(info.loadDescription(app.packageManager).toString().contains("Today"))
        assertTrue(info.loadDescription(app.packageManager).toString().contains("This week"))
    }
}
