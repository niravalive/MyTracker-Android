package com.nirav.mytracker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.core.app.NotificationCompat

class BlockerService : Service() {

    companion object {
        var isRunning = false
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager

    private var blockerLayout: View? = null
    private var warningLayout: View? = null

    private var currentBlockedPackage: String? = null
    private var lastWarningPackage: String? = null

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundServiceNotification()
        startAppChecker()
    }

    // --- FIX: MAKE SERVICE STICKY ---
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Agar system memory clear kare, to service ko RESTART karo
        return START_STICKY
    }
    // -------------------------------

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        removeBlocker()
        removeWarning()
        handler.removeCallbacksAndMessages(null)

        // --- AMAR BEL LOGIC ---
        // Check karo user ne band kiya ya system ne mara?
        val prefs = getSharedPreferences("MyTrackerPrefs", Context.MODE_PRIVATE)
        val shouldBeOn = prefs.getBoolean("is_focus_active", false)

        if (shouldBeOn) {
            // Agar user ne OFF nahi kiya tha, to Broadcast bhejo restart ke liye
            val broadcastIntent = Intent(this, RestartReceiver::class.java)
            sendBroadcast(broadcastIntent)
        }
        // ---------------------
    }

    private fun startForegroundServiceNotification() {
        val channelId = "FocusModeChannel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "Focus Mode Active", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Focus Mode is ON")
            .setContentText("Monitoring Apps...")
            .setSmallIcon(android.R.drawable.ic_secure)
            .build()

        startForeground(1, notification)
    }

    private fun startAppChecker() {
        val runnable = object : Runnable {
            override fun run() {
                checkCurrentApp()
                handler.postDelayed(this, 500)
            }
        }
        handler.post(runnable)
    }

    private fun checkCurrentApp() {
        val topPackage = getTopPackageName() ?: return

        if (topPackage == packageName) return

        val prefs = getSharedPreferences("MyTrackerPrefs", Context.MODE_PRIVATE)
        val status = prefs.getInt("status_$topPackage", 0)

        if (status == 2) {
            if (currentBlockedPackage != topPackage) {
                showBlocker(topPackage)
            }
            removeWarning()
            lastWarningPackage = null
        } else if (status == 1) {
            removeBlocker()
            if (lastWarningPackage != topPackage) {
                showWarning()
                lastWarningPackage = topPackage
            }
        } else {
            removeBlocker()
            if (topPackage != lastWarningPackage) {
                removeWarning()
                lastWarningPackage = null
            }
        }
    }

    private fun showWarning() {
        if (warningLayout != null) return

        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        warningLayout = inflater.inflate(R.layout.layout_warning, null)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.CENTER
        params.x = 0
        params.y = 0

        try {
            windowManager.addView(warningLayout, params)
            handler.postDelayed({
                removeWarning()
            }, 3000)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun removeWarning() {
        if (warningLayout != null) {
            try {
                windowManager.removeView(warningLayout)
            } catch (e: Exception) { e.printStackTrace() }
            warningLayout = null
        }
    }

    private fun showBlocker(pkgName: String) {
        if (blockerLayout != null) return

        currentBlockedPackage = pkgName
        val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
        blockerLayout = inflater.inflate(R.layout.layout_blocker, null)

        val tvAppName = blockerLayout?.findViewById<TextView>(R.id.tvBlockedAppName)
        tvAppName?.text = "Focus Mode Active"

        val btnClose = blockerLayout?.findViewById<Button>(R.id.btnCloseApp)
        btnClose?.setOnClickListener {
            val homeIntent = Intent(Intent.ACTION_MAIN)
            homeIntent.addCategory(Intent.CATEGORY_HOME)
            homeIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(homeIntent)
            removeBlocker()
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        try {
            windowManager.addView(blockerLayout, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun removeBlocker() {
        if (blockerLayout != null) {
            try {
                windowManager.removeView(blockerLayout)
            } catch (e: Exception) { e.printStackTrace() }
            blockerLayout = null
            currentBlockedPackage = null
        }
    }

    private fun getTopPackageName(): String? {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val time = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(time - 1000, time)

        var topPackage: String? = null
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                topPackage = event.packageName
            }
        }
        return topPackage
    }
}