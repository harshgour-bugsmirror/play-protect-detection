package com.example.play_protect

import android.app.Activity
import android.app.AlertDialog
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log

class application: Application() {
    var isDialogShown = false

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks{
            override fun onActivityCreated(p0: Activity, p1: Bundle?) {}
            override fun onActivityDestroyed(p0: Activity) {}
            override fun onActivityPaused(p0: Activity) {}
            override fun onActivityResumed(p0: Activity) {
                verifyPlayProtectEnv(p0)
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
            // Query the stable Android system global preference flag
            // 1 = Enabled, 0 or -1 = Disabled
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

    fun verifyPlayProtectEnv(context: Context){
        val statusInfo = getPlayProtectStatus(context)
        if(!statusInfo.isSecure && !isDialogShown){
            isDialogShown = true
            AlertDialog.Builder(context)
                .setTitle("Alert")
                .setMessage(statusInfo.alertMessage)
                .setCancelable(false)
                .setPositiveButton("Enable Now"){
                    dialog, _ ->
                    isDialogShown = false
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
                .setNegativeButton("Exit App"){
                    _, _ ->
                    isDialogShown = false
                    if(context is android.app.Activity){
                        context.finishAffinity()
                    }
                }.show()
        }
    }
}