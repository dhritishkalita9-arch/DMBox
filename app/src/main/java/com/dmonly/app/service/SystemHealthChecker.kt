package com.dmonly.app.service

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dmonly.app.data.HealthState

object SystemHealthChecker {
    const val INSTAGRAM_PACKAGE = "com.instagram.android"

    fun check(
        context: Context,
        igSilencedConfirmed: Boolean,
        igChannelObservedLoud: Boolean,
        igChannelObservedSilent: Boolean
    ): HealthState {
        val listenerGranted = NotificationManagerCompat
            .getEnabledListenerPackages(context)
            .contains(context.packageName)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false

        val postNotificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        val igInstalled = isInstagramInstalled(context)

        return HealthState(
            listenerGranted = listenerGranted,
            batteryUnrestricted = batteryUnrestricted,
            postNotificationsGranted = postNotificationsGranted,
            igInstalled = igInstalled,
            igSilencedConfirmed = igSilencedConfirmed,
            igChannelObservedLoud = igChannelObservedLoud,
            igChannelObservedSilent = igChannelObservedSilent
        )
    }

    fun isInstagramInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    INSTAGRAM_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(INSTAGRAM_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun openNotificationListenerSettings(context: Context): Boolean {
        return safeStart(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (safeStart(context, listIntent)) return true
        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        return safeStart(context, appDetails)
    }

    fun openInstagramNotificationSettings(context: Context): Boolean {
        val targetPackage = if (isInstagramInstalled(context)) INSTAGRAM_PACKAGE else context.packageName
        if (!isInstagramInstalled(context)) return false
        val notifIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, targetPackage)
        }
        if (safeStart(context, notifIntent)) return true
        val detailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", targetPackage, null)
        }
        return safeStart(context, detailsIntent)
    }

    fun openOwnNotificationSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        return safeStart(context, intent)
    }

    fun openInstagramApp(context: Context): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(INSTAGRAM_PACKAGE)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return safeStart(context, launchIntent)
    }

    private fun safeStart(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
