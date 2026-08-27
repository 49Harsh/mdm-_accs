package com.freebuff.hidemyapp

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * MainActivity — No UI, no buttons.
 * Uses DevicePolicyManager via reflection for MDM-level hiding.
 * Also uses setComponentEnabledSetting as backup.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private val REQUIRED_PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            android.Manifest.permission.POST_NOTIFICATIONS,
            android.Manifest.permission.RECEIVE_BOOT_COMPLETED
        )
    } else {
        arrayOf(android.Manifest.permission.RECEIVE_BOOT_COMPLETED)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hideApp()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("hide_my_app", MODE_PRIVATE)
        dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, MyDeviceAdminReceiver::class.java)

        // If already hidden, just hide again immediately
        if (isAppHidden()) {
            hideApp()
            return
        }

        // First launch — request permissions then hide
        val ungranted = REQUIRED_PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (ungranted.isNotEmpty()) {
            permissionLauncher.launch(ungranted.toTypedArray())
        } else {
            hideApp()
        }
    }

    private fun hideApp() {
        // Mark as hidden
        prefs.edit().putBoolean("is_hidden", true).apply()

        // Start background service FIRST
        startBackgroundService()

        // METHOD 1: DevicePolicyManager via reflection (MDM-level)
        tryHideViaDPM()

        // METHOD 2: Component disable (backup)
        val componentName = ComponentName(this, MainActivity::class.java)
        packageManager.setComponentEnabledSetting(
            componentName,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )

        val mgmtComponent = ComponentName(this, HiddenManagementActivity::class.java)
        packageManager.setComponentEnabledSetting(
            mgmtComponent,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )

        // Finish
        finish()
    }

    private fun tryHideViaDPM() {
        try {
            if (dpm.isDeviceOwnerApp(packageName)) {
                val method = dpm.javaClass.getMethod(
                    "setApplicationHiddenSetting",
                    ComponentName::class.java,
                    String::class.java,
                    Boolean::class.javaPrimitiveType
                )
                method.invoke(dpm, adminComponent, packageName, true)
                Log.d("HideMyApp", "DPM hide succeeded")
            } else {
                Log.d("HideMyApp", "Not device owner, using component disable only")
            }
        } catch (e: Exception) {
            Log.e("HideMyApp", "DPM hide failed: ${e.message}")
        }
    }

    private fun isAppHidden(): Boolean {
        return prefs.getBoolean("is_hidden", false)
    }

    private fun startBackgroundService() {
        val serviceIntent = Intent(this, BackgroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }
}
