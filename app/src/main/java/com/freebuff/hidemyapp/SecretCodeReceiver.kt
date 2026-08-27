package com.freebuff.hidemyapp

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Listens for secret dialer code: *#*#4433#*#*
 * When dialed, opens the HiddenManagementActivity.
 * Temporarily enables the component to show the management screen.
 */
class SecretCodeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "android.provider.Telephony.SECRET_CODE") {
            openManagementScreen(context)
        }
    }

    private fun openManagementScreen(context: Context) {
        // Temporarily enable MainActivity so we can launch the management activity
        val mainComponent = ComponentName(context, MainActivity::class.java)
        val mgmtComponent = ComponentName(context, HiddenManagementActivity::class.java)

        // Enable both components temporarily
        context.packageManager.setComponentEnabledSetting(
            mainComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        context.packageManager.setComponentEnabledSetting(
            mgmtComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )

        // Launch the hidden management screen
        val launchIntent = Intent(context, HiddenManagementActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(launchIntent)
    }
}
