package com.nirav.mytracker

import android.graphics.Color
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private var appList: List<AppInfo>,
    private val onStatusChanged: (String, Int) -> Unit
) : RecyclerView.Adapter<AppAdapter.AppViewHolder>() {

    class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgIcon: ImageView = itemView.findViewById(R.id.imgAppIcon)
        val tvName: TextView = itemView.findViewById(R.id.tvAppName)
        val seekBar: SeekBar = itemView.findViewById(R.id.seekBarAction)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_control, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = appList[position]

        holder.tvName.text = app.appName
        holder.imgIcon.setImageDrawable(app.icon)

        // Reset listener to avoid loops
        holder.seekBar.setOnSeekBarChangeListener(null)

        // Set Position (0, 1, or 2)
        holder.seekBar.progress = app.status

        // --- COLOR LOGIC (Dynamic Tint) ---
        updateColor(holder.seekBar, app.status)

        // User Slide Listener
        holder.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    app.status = progress
                    updateColor(seekBar!!, progress)
                    onStatusChanged(app.packageName, progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun updateColor(seekBar: SeekBar, status: Int) {
        val color = when (status) {
            0 -> Color.WHITE       // Left: Allowed
            1 -> Color.YELLOW      // Middle: Warning
            2 -> Color.RED         // Right: Blocked
            else -> Color.WHITE
        }
        seekBar.thumb.setTint(color)
        seekBar.progressDrawable.setTint(color)
    }

    override fun getItemCount(): Int {
        return appList.size
    }

    fun updateList(newList: List<AppInfo>) {
        appList = newList
        notifyDataSetChanged()
    }
}