package com.nirav.mytracker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager // Stream Types ke liye
import android.media.MediaPlayer
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import android.net.Uri // URI ke liye

class BatteryService : Service() {

    companion object {
        var isRunning = false
    }

    private val handler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var isAlarmPlaying = false

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startForegroundServiceNotification()
        startBatteryCheck()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Agar system galti se service band kar de, toh usse TURANT wapas start karo
        return START_STICKY
    }


    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        stopAlarm()
        handler.removeCallbacksAndMessages(null)

        // --- AMAR BEL LOGIC ---
        val prefs = getSharedPreferences("MyTrackerPrefs", Context.MODE_PRIVATE)
        val shouldBeOn = prefs.getBoolean("is_battery_active", false)

        if (shouldBeOn) {
            val broadcastIntent = Intent(this, RestartReceiver::class.java)
            sendBroadcast(broadcastIntent)
        }
        // ---------------------
    }

    private fun startBatteryCheck() {
        handler.postDelayed(object : Runnable {
            override fun run() {
                checkBatteryLevel()
                handler.postDelayed(this, 2000)
            }
        }, 1000)
    }

    private fun checkBatteryLevel() {
        val batteryStatus: Intent? = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = level * 100 / scale.toFloat()

        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val sharedPrefs = getSharedPreferences("MyTrackerPrefs", Context.MODE_PRIVATE)
        val limit = sharedPrefs.getInt("battery_limit", 90)

        if (isCharging && batteryPct >= limit) {
            if (!isAlarmPlaying) {
                Toast.makeText(this, "Target Reached! Using Alarm Stream 🔊", Toast.LENGTH_SHORT).show()
                playAlarm()
            }
        } else {
            stopAlarm()
        }
    }

    private fun playAlarm() {
        try {
            if (mediaPlayer == null) {
                // 1. Player manually banao
                mediaPlayer = MediaPlayer()

                // 2. Audio Attributes SET KARO (Sabse Pehle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    mediaPlayer?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM) // Strictly Alarm Stream
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                } else {
                    // Purane phones ke liye backup
                    mediaPlayer?.setAudioStreamType(AudioManager.STREAM_ALARM)
                }

                // 3. Data Source batao (Tera GTA Ringtone)
                val uri = Uri.parse("android.resource://" + packageName + "/" + R.raw.gtaringtone)
                mediaPlayer?.setDataSource(this, uri)

                // 4. Looping ON
                mediaPlayer?.isLooping = true

                // 5. Prepare karo (Load karo)
                mediaPlayer?.prepare()
            }

            // 6. Ab Bajao!
            if (mediaPlayer != null && !mediaPlayer!!.isPlaying) {
                mediaPlayer?.start()
                isAlarmPlaying = true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Agar koi error aaye to Toast dikha dena debug ke liye
            Toast.makeText(this, "Error playing alarm: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopAlarm() {
        if (mediaPlayer != null) {
            if (mediaPlayer!!.isPlaying) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
            mediaPlayer = null
        }
        isAlarmPlaying = false
    }

    private fun startForegroundServiceNotification() {
        val channelId = "BatteryServiceChannel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "Battery Monitor", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Battery Monitor Active")
            .setContentText("Monitoring Charge Limit...")
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .build()

        startForeground(2, notification)
    }
}