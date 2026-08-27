package com.freebuff.hidemyapp

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class HiddenManagementActivity : AppCompatActivity() {

    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hidden_management)

        title = "Device Manager"

        dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, MyDeviceAdminReceiver::class.java)

        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val tvSecretCode = findViewById<TextView>(R.id.tvSecretCode)
        val btnUnhide = findViewById<Button>(R.id.btnUnhide)
        val btnStopService = findViewById<Button>(R.id.btnStopService)
        val btnHideAgain = findViewById<Button>(R.id.btnHideAgain)

        val isHidden = getSharedPreferences("hide_my_app", MODE_PRIVATE).getBoolean("is_hidden", true)

        if (isHidden) {
            tvStatus.text = "Status: HIDDEN (not in launcher)"
            tvStatus.setTextColor(getColor(android.R.color.holo_orange_light))
            btnUnhide.isEnabled = true
            btnHideAgain.isEnabled = false
        } else {
            tvStatus.text = "Status: VISIBLE (in launcher)"
            tvStatus.setTextColor(getColor(android.R.color.holo_green_light))
            btnUnhide.isEnabled = false
            btnHideAgain.isEnabled = true
        }

        tvSecretCode.text = "Secret Code: *#*#4433#*#*"

        btnUnhide.setOnClickListener {
            // Unhide via DPM reflection
            try {
                if (dpm.isDeviceOwnerApp(packageName)) {
                    val method = dpm.javaClass.getMethod(
                        "setApplicationHiddenSetting",
                        ComponentName::class.java,
                        String::class.java,
                        Boolean::class.javaPrimitiveType
                    )
                    method.invoke(dpm, adminComponent, packageName, false)
                }
            } catch (e: Exception) {
                Log.e("HideMyApp", "DPM unhide failed: ${e.message}")
            }

            // Re-enable components
            val componentName = ComponentName(this, MainActivity::class.java)
            packageManager.setComponentEnabledSetting(
                componentName,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            val mgmtComp = ComponentName(this, HiddenManagementActivity::class.java)
            packageManager.setComponentEnabledSetting(
                mgmtComp,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            getSharedPreferences("hide_my_app", MODE_PRIVATE).edit().putBoolean("is_hidden", false).apply()
            tvStatus.text = "Status: VISIBLE (in launcher)"
            tvStatus.setTextColor(getColor(android.R.color.holo_green_light))
            btnUnhide.isEnabled = false
            btnHideAgain.isEnabled = true
            Toast.makeText(this, "App is now visible in launcher", Toast.LENGTH_SHORT).show()
        }

        btnStopService.setOnClickListener {
            stopService(Intent(this, BackgroundService::class.java))
            Toast.makeText(this, "Background service stopped", Toast.LENGTH_SHORT).show()
        }

        btnHideAgain.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hide App Again?")
                .setMessage("App will disappear from launcher again.")
                .setPositiveButton("Hide") { _, _ ->
                    // Hide via DPM
                    try {
                        if (dpm.isDeviceOwnerApp(packageName)) {
                            val method = dpm.javaClass.getMethod(
                                "setApplicationHiddenSetting",
                                ComponentName::class.java,
                                String::class.java,
                                Boolean::class.javaPrimitiveType
                            )
                            method.invoke(dpm, adminComponent, packageName, true)
                        }
                    } catch (e: Exception) {
                        Log.e("HideMyApp", "DPM hide failed: ${e.message}")
                    }

                    val componentName = ComponentName(this, MainActivity::class.java)
                    packageManager.setComponentEnabledSetting(
                        componentName,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                    val mgmtComp = ComponentName(this, HiddenManagementActivity::class.java)
                    packageManager.setComponentEnabledSetting(
                        mgmtComp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )

                    getSharedPreferences("hide_my_app", MODE_PRIVATE).edit().putBoolean("is_hidden", true).apply()

                    val serviceIntent = Intent(this, BackgroundService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(serviceIntent)
                    } else {
                        startService(serviceIntent)
                    }

                    tvStatus.text = "Status: HIDDEN (not in launcher)"
                    tvStatus.setTextColor(getColor(android.R.color.holo_orange_light))
                    btnUnhide.isEnabled = true
                    btnHideAgain.isEnabled = false
                    Toast.makeText(this, "App is now hidden again", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Auto-hide when management screen closes
        val componentName = ComponentName(this, MainActivity::class.java)
        val isEnabled = packageManager.getComponentEnabledSetting(componentName) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED

        if (isEnabled) {
            // Re-hide via DPM
            try {
                if (dpm.isDeviceOwnerApp(packageName)) {
                    val method = dpm.javaClass.getMethod(
                        "setApplicationHiddenSetting",
                        ComponentName::class.java,
                        String::class.java,
                        Boolean::class.javaPrimitiveType
                    )
                    method.invoke(dpm, adminComponent, packageName, true)
                }
            } catch (e: Exception) {
                Log.e("HideMyApp", "DPM hide failed in onDestroy: ${e.message}")
            }

            packageManager.setComponentEnabledSetting(
                componentName,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
            val mgmtComp = ComponentName(this, HiddenManagementActivity::class.java)
            packageManager.setComponentEnabledSetting(
                mgmtComp,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
