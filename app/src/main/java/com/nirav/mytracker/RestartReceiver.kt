package com.nirav.mytracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Prefs check karo: Kya sach mein ON rehna chahiye tha?
        val sharedPrefs = context.getSharedPreferences("MyTrackerPrefs", Context.MODE_PRIVATE)
        val isFocusOn = sharedPrefs.getBoolean("is_focus_active", false)
        val isBatteryOn = sharedPrefs.getBoolean("is_battery_active", false)

        // Agar Focus Mode ON hona chahiye, to BlockerService wapas start karo
        if (isFocusOn) {
            val serviceIntent = Intent(context, BlockerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }

        // Agar Battery Alarm ON hona chahiye, to BatteryService wapas start karo
        if (isBatteryOn) {
            val serviceIntent = Intent(context, BatteryService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }
    }
}