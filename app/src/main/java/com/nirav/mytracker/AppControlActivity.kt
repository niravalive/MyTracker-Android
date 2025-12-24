package com.nirav.mytracker

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar // Wapas import kiya
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class AppControlActivity : AppCompatActivity() {

    private lateinit var recyclerViewApps: RecyclerView
    private lateinit var etSearch: EditText
    private lateinit var progressBar: ProgressBar // Variable wapas aa gaya

    private lateinit var adapter: AppAdapter
    private var fullAppList = ArrayList<AppInfo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_control)

        recyclerViewApps = findViewById(R.id.recyclerViewApps)
        etSearch = findViewById(R.id.etSearch)
        progressBar = findViewById(R.id.progressBar) // ID connect ki

        recyclerViewApps.layoutManager = LinearLayoutManager(this)

        loadInstalledApps()

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s.toString())
            }
        })
    }

    private fun loadInstalledApps() {
        progressBar.visibility = View.VISIBLE // Loader START

        Thread {
            val pm = packageManager
            val apps = ArrayList<AppInfo>()
            val prefs = getSharedPreferences("MyTrackerPrefs", Context.MODE_PRIVATE)
            val packages = pm.getInstalledPackages(PackageManager.GET_META_DATA)

            for (packageInfo in packages) {
                if (pm.getLaunchIntentForPackage(packageInfo.packageName) != null) {
                    if (packageInfo.packageName == packageName) continue

                    val appInfoData = packageInfo.applicationInfo
                    if (appInfoData != null) {
                        val name = appInfoData.loadLabel(pm).toString()
                        val icon = appInfoData.loadIcon(pm)
                        val pkgName = packageInfo.packageName
                        val savedStatus = prefs.getInt("status_$pkgName", 0)

                        apps.add(AppInfo(name, pkgName, icon, savedStatus))
                    }
                }
            }

            apps.sortBy { it.appName.lowercase(Locale.getDefault()) }

            runOnUiThread {
                fullAppList = apps
                setupAdapter(apps)
                progressBar.visibility = View.GONE // Loader STOP
            }
        }.start()
    }

    private fun setupAdapter(apps: List<AppInfo>) {
        adapter = AppAdapter(apps) { packageName, newStatus ->
            saveAppStatus(packageName, newStatus)
        }
        recyclerViewApps.adapter = adapter
    }

    private fun saveAppStatus(packageName: String, status: Int) {
        val prefs = getSharedPreferences("MyTrackerPrefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("status_$packageName", status).apply()
    }

    private fun filterApps(query: String) {
        val filteredList = fullAppList.filter { app ->
            app.appName.lowercase(Locale.getDefault()).contains(query.lowercase(Locale.getDefault()))
        }
        if (::adapter.isInitialized) {
            adapter.updateList(filteredList)
        }
    }
}