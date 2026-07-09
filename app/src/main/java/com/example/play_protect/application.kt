package com.example.play_protect

import android.app.Activity
import android.app.AlertDialog
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.mutableStateListOf

class application: Application() {
    var isDialogShown = false

    val list = mutableStateListOf<info>()
    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks{
            override fun onActivityCreated(p0: Activity, p1: Bundle?) {}
            override fun onActivityDestroyed(p0: Activity) {}
            override fun onActivityPaused(p0: Activity) {}
            override fun onActivityResumed(p0: Activity) {
                verifyPlayProtectEnv(p0)
                val freshlyFetchedApps = checkPermissionAndInstallationSource(p0)
                list.clear()
                list.addAll(freshlyFetchedApps)

                Log.d("PACKAGE_INFO", "Updated state list. Size: ${list.size}")
            }
            override fun onActivitySaveInstanceState(p0: Activity, p1: Bundle) {}
            override fun onActivityStarted(p0: Activity) {}
            override fun onActivityStopped(p0: Activity) {}

        })
    }
    fun getPlayProtectStatus(context: Context): PlayProtectStatus {
        val des = "Google Play Protect is currently disabled on your device. Enable Play Protect immediately to safeguard your device."
        val threatId = "Threat_0"
        val groupId = "Group_0"

        return try {
            val status = Settings.Global.getInt(
                context.contentResolver,
                "package_verifier_user_consent"
            )

            if (status <= 0) {
                PlayProtectStatus(false, des, threatId, groupId)
            } else {
                PlayProtectStatus(true, "Secure", threatId, groupId)
            }
        } catch (e: Exception) {
            // Fallback: Default setting on Google certified devices is enabled
            PlayProtectStatus(true, "Secure", threatId, groupId)
        }
    }

    // 1. Add a variable at the top of your class to track the open dialog instance
    var activeDialog: AlertDialog? = null // Keeps a reference to the active dialog
    fun verifyPlayProtectEnv(context: Context) {
        val statusInfo = getPlayProtectStatus(context)

        if (!statusInfo.isSecure) {
            if (isDialogShown) return

            isDialogShown = true

            activeDialog = AlertDialog.Builder(context)
                .setTitle("Alert")
                .setMessage(statusInfo.alertMessage)
                .setCancelable(false)
                .setPositiveButton("Enable Now") { dialog, _ ->
                    isDialogShown = false
                    activeDialog = null
                    try {
                        val intent = Intent().apply {
                            setClassName(
                                "com.google.android.gms",
                                "com.google.android.gms.security.settings.VerifyAppsSettingsActivity"
                            )
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Log.d("Exception", e.message.toString())
                        try {
                            val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(fallbackIntent)
                        } catch (_: Exception) {}
                    }
                    dialog.dismiss()
                }
                .setNegativeButton("Exit App") { _, _ ->
                    isDialogShown = false
                    activeDialog = null
                    if (context is android.app.Activity) {
                        context.finishAffinity()
                    }
                }
                .create()

            activeDialog?.show()

        } else {
            if (isDialogShown && activeDialog != null) {
                activeDialog?.dismiss()
                activeDialog = null
                isDialogShown = false
                Log.d("PLAY_PROTECT", "Play Protect is now secure. Dismissed warning dialog automatically.")
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun checkPermissionAndInstallationSource(context: Context): MutableList<info> {
        val pm = context.packageManager

        val flags = PackageManager.GET_META_DATA or PackageManager.GET_PERMISSIONS
        val packageInfo = pm.getInstalledPackages(flags)

        val appSource = mutableListOf<info>()

            val suspiciousPermissionsList = listOf(
                "android.permission.RECEIVE_SMS",
                "android.permission.READ_SMS",
                "android.permission.BIND_ACCESSIBILITY_SERVICE",
                "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
                "android.permission.REQUEST_INSTALL_PACKAGES"
            )

        for (data in packageInfo) {
            val appInfo = data.applicationInfo

            if (appInfo != null && (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0) {

                val packageName = data.packageName
                val isBlocked = !appInfo.enabled

                if (isBlocked) {
                    continue
                }

                val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    try {
                        pm.getInstallSourceInfo(packageName).installingPackageName
                    } catch (e: Exception) {
                        null
                    }
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstallerPackageName(packageName)
                }

                val isFromPlayStore = source == "com.android.vending"

                val allPermissions = data.requestedPermissions?.toList() ?: emptyList()
                val dangerousPermissionsFound = allPermissions.filter { suspiciousPermissionsList.contains(it) }

                val isRiskySideload = !isFromPlayStore && dangerousPermissionsFound.isNotEmpty()

                if (isFromPlayStore) {
                    val appName = appInfo.loadLabel(pm).toString()

                    // Pass the clean app data over to your 'info' object
                    appSource.add(info(appName, source, allPermissions, isBlocked))
                }
            }
        }

        Log.d("PACKAGE_INFO", "Safe Apps Found: ${appSource.size}")
        return appSource
    }


}