package com.nirav.mytracker

import android.graphics.drawable.Drawable

data class AppInfo(
    val appName: String,      // Ye 'appName' hona chahiye taaki Adapter khush rahe
    val packageName: String,
    val icon: Drawable,
    var status: Int           // 0 = Allow, 2 = Block
)