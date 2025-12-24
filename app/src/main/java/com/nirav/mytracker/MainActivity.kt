package com.nirav.mytracker

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var usageContainer: LinearLayout
    private lateinit var btnStartBlocking: Button
    private lateinit var btnBatteryAlarm: Button
    private lateinit var btnStopBattery: Button
    private lateinit var layoutBatteryActive: LinearLayout
    private lateinit var btnControlCenter: Button
    private lateinit var tvBatteryLimit: TextView
    private lateinit var seekBarBattery: SeekBar
    private lateinit var sharedPrefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        // Force Dark Mode Logic
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // UI Connect
        val btnCheckPermission = findViewById<Button>(R.id.btnCheckPermission)
        usageContainer = findViewById(R.id.usageContainer)
        btnStartBlocking = findViewById(R.id.btnStartBlocking)
        btnBatteryAlarm = findViewById(R.id.btnBatteryAlarm)
        btnStopBattery = findViewById(R.id.btnStopBattery)
        layoutBatteryActive = findViewById(R.id.layoutBatteryActive)
        tvBatteryLimit = findViewById(R.id.tvBatteryLimit)
        seekBarBattery = findViewById(R.id.seekBarBattery)
        btnControlCenter = findViewById(R.id.btnControlCenter)

        sharedPrefs = getSharedPreferences("MyTrackerPrefs", MODE_PRIVATE)

        // Restore State
        val shouldFocusBeOn = sharedPrefs.getBoolean("is_focus_active", false)
        if (shouldFocusBeOn && !BlockerService.isRunning) {
            startServiceCompat(Intent(this, BlockerService::class.java))
        }

        val shouldBatteryBeOn = sharedPrefs.getBoolean("is_battery_active", false)
        if (shouldBatteryBeOn && !BatteryService.isRunning) {
            startServiceCompat(Intent(this, BatteryService::class.java))
        }

        val savedLimit = sharedPrefs.getInt("battery_limit", 90)
        seekBarBattery.progress = savedLimit
        tvBatteryLimit.text = "LIMIT: $savedLimit%"

        updateUI()

        seekBarBattery.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvBatteryLimit.text = "LIMIT: $progress%"
                sharedPrefs.edit().putInt("battery_limit", progress).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        if (isUsageAccessGranted()) getUsageStats()

        // --- MASTER BUTTON ---
        btnCheckPermission.setOnClickListener {
            checkAndRequestAllPermissions()
        }

        btnStartBlocking.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Overlay Permission Required!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                return@setOnClickListener
            }

            val intent = Intent(this, BlockerService::class.java)
            val isFocusOn = sharedPrefs.getBoolean("is_focus_active", false)

            if (isFocusOn) {
                stopService(intent)
                sharedPrefs.edit().putBoolean("is_focus_active", false).apply()
            } else {
                startServiceCompat(intent)
                sharedPrefs.edit().putBoolean("is_focus_active", true).apply()
            }
            refreshUIWithDelay()
        }

        btnBatteryAlarm.setOnClickListener {
            val intent = Intent(this, BatteryService::class.java)
            startServiceCompat(intent)
            sharedPrefs.edit().putBoolean("is_battery_active", true).apply()
            Toast.makeText(this, "Alarm Activated", Toast.LENGTH_SHORT).show()
            refreshUIWithDelay()
        }

        btnStopBattery.setOnClickListener {
            val intent = Intent(this, BatteryService::class.java)
            stopService(intent)
            sharedPrefs.edit().putBoolean("is_battery_active", false).apply()
            Toast.makeText(this, "Alarm Stopped", Toast.LENGTH_SHORT).show()
            refreshUIWithDelay()
        }

        btnControlCenter.setOnClickListener {
            val intent = Intent(this, AppControlActivity::class.java)
            startActivity(intent)
        }
    }

    // --- LOGIC UPDATED HERE ---
    private fun checkAndRequestAllPermissions() {
        // Step 1: Usage Stats (Blocking - Iske bina app bekar hai)
        if (!isUsageAccessGranted()) {
            Toast.makeText(this, "Step 1: Grant Usage Access", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            return
        }

        // Step 2: Overlay (Blocking - Focus mode ke liye zaroori)
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Step 2: Grant Display Over Other Apps", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }

        // Step 3: Battery Optimization (NON-BLOCKING NOW)
        // Agar permission nahi mili, to bas Toast dikhao aur aage badho
        if (!isBatteryOptimizationIgnored()) {
            Toast.makeText(this, "⚠️ Warning: Allow 'Unrestricted' Battery usage!", Toast.LENGTH_SHORT).show()
            requestBatteryOptimization()
            // Yahan se 'return' hata diya. Ab ye rukega nahi.
        }

        // Step 4: Autostart (Xiaomi Only)
        val isAutostartAsked = sharedPrefs.getBoolean("autostart_asked", false)
        if (!isAutostartAsked && isXiaomiDevice()) {
            Toast.makeText(this, "Enable Autostart for better performance", Toast.LENGTH_LONG).show()
            openXiaomiAutostart()
            sharedPrefs.edit().putBoolean("autostart_asked", true).apply()
        }

        // Step 5: Refresh Data (Ab ye hamesha chalega)
        Toast.makeText(this, "Refreshing Data...", Toast.LENGTH_SHORT).show()
        getUsageStats()
    }
    // -------------------------

    private fun startServiceCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun refreshUIWithDelay() {
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ updateUI() }, 100)
    }

    private fun updateUI() {
        val isFocusOn = sharedPrefs.getBoolean("is_focus_active", false)
        if (isFocusOn) {
            btnStartBlocking.text = "STOP FOCUS"
            // Color change handled by Logic, but better stick to Text change for Liquid UI
        } else {
            btnStartBlocking.text = "FOCUS ON"
        }

        val isBatteryOn = sharedPrefs.getBoolean("is_battery_active", false)
        if (isBatteryOn) {
            btnBatteryAlarm.visibility = View.GONE
            layoutBatteryActive.visibility = View.VISIBLE
        } else {
            btnBatteryAlarm.visibility = View.VISIBLE
            layoutBatteryActive.visibility = View.GONE
        }
    }

    private fun isUsageAccessGranted(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isBatteryOptimizationIgnored(): Boolean {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager.isIgnoringBatteryOptimizations(packageName)
        } else {
            true
        }
    }

    private fun requestBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            intent.data = Uri.parse("package:$packageName")
            try {
                startActivity(intent)
            } catch (e: Exception) {
                // Kabhi kabhi intent fail hota hai, tab manual settings khol do
                val intent2 = Intent(Settings.ACTION_SETTINGS)
                startActivity(intent2)
            }
        }
    }

    private fun isXiaomiDevice(): Boolean {
        return Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) ||
                Build.MANUFACTURER.equals("Redmi", ignoreCase = true) ||
                Build.MANUFACTURER.equals("Poco", ignoreCase = true)
    }

    private fun openXiaomiAutostart() {
        try {
            val intent = Intent()
            intent.component = ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent()
                intent.component = ComponentName("com.miui.securitycenter", "com.miui.securitycenter.activity.MainActivity")
                startActivity(intent)
            } catch (ex: Exception) { ex.printStackTrace() }
        }
    }

    private fun getUsageStats() {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val calendar = java.util.Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0); calendar.set(java.util.Calendar.MINUTE, 0); calendar.set(java.util.Calendar.SECOND, 0); calendar.set(java.util.Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis

        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
        usageContainer.removeAllViews()

        if (stats.isNullOrEmpty()) {
            Toast.makeText(this, "No usage data found (or permission missing)", Toast.LENGTH_SHORT).show()
            return
        }

        val appUsageMap = HashMap<String, Long>()
        val pm = applicationContext.packageManager

        for (usageStat in stats) {
            val totalTime = usageStat.totalTimeInForeground
            if (totalTime > 0) {
                val appName = try { pm.getApplicationInfo(usageStat.packageName, 0).loadLabel(pm).toString() } catch (e: Exception) { usageStat.packageName }
                appUsageMap[usageStat.packageName] = appUsageMap.getOrDefault(usageStat.packageName, 0L) + totalTime
            }
        }

        val sortedApps = appUsageMap.toList().sortedByDescending { (_, time) -> time }
        val inflater = LayoutInflater.from(this)

        for ((packageName, time) in sortedApps) {
            if (time > 60000) {
                try {
                    val rowView = inflater.inflate(R.layout.item_usage_row, usageContainer, false)
                    val imgIcon = rowView.findViewById<ImageView>(R.id.imgAppIcon)
                    val tvName = rowView.findViewById<TextView>(R.id.tvAppName)
                    val tvTime = rowView.findViewById<TextView>(R.id.tvAppTime)

                    val hours = TimeUnit.MILLISECONDS.toHours(time)
                    val minutes = TimeUnit.MILLISECONDS.toMinutes(time) % 60

                    tvName.text = try { pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString() } catch (e: Exception) { packageName }
                    tvTime.text = "${hours}h ${minutes}m"

                    try {
                        val icon = pm.getApplicationIcon(packageName)
                        imgIcon.setImageDrawable(icon)
                    } catch (e: Exception) {
                        imgIcon.setImageResource(android.R.drawable.sym_def_app_icon)
                    }
                    usageContainer.addView(rowView)

                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}