package com.freebuff.hidemyapp

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val prefs = context.getSharedPreferences("hide_my_app", Context.MODE_PRIVATE)
            val isHidden = prefs.getBoolean("is_hidden", false)

            if (isHidden) {
                // Re-disable launcher activity
                val componentName = ComponentName(context, MainActivity::class.java)
                context.packageManager.setComponentEnabledSetting(
                    componentName,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )

                // Also re-hide via DPM
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                val adminComponent = ComponentName(context, MyDeviceAdminReceiver::class.java)
                try {
                    if (dpm.isDeviceOwnerApp(context.packageName)) {
                        val method = dpm.javaClass.getMethod(
                            "setApplicationHiddenSetting",
                            ComponentName::class.java,
                            String::class.java,
                            Boolean::class.javaPrimitiveType
                        )
                        method.invoke(dpm, adminComponent, context.packageName, true)
                        Log.d("HideMyApp", "Boot: DPM re-hide succeeded")
                    }
                } catch (e: Exception) {
                    Log.e("HideMyApp", "Boot: DPM re-hide failed: ${e.message}")
                }

                // Restart background service
                val serviceIntent = Intent(context, BackgroundService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }
        }
    }
}
