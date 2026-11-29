package com.zun.palmlock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 3, pad, pad)
        }

        root.addView(label("PalmLock ✋", 26f))
        root.addView(
            label(
                "Lambaikan tangan ✋ di atas sensor dekat speaker atas: tutup lalu angkat dalam kurang dari 1 detik.\n\n" +
                    "Layar nyala → layar mati.\nLayar mati → layar nyala.",
                15f
            )
        )
        status = label("", 15f)
        root.addView(status)

        root.addView(button("0. Info Aplikasi (Android 13+: ⋮ → Izinkan setelan terbatas)") {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        })
        root.addView(button("1. Aktifkan Aksesibilitas → PalmLock") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(button("2. Baterai: set PalmLock ke 'Tidak dibatasi'") {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        })
        root.addView(button("3. Mulai / hentikan pemantau sensor") {
            if (Prefs.serviceOn(this)) {
                Prefs.put(this, "service", false)
                stopService(Intent(this, PalmService::class.java))
            } else {
                Prefs.put(this, "service", true)
                startForegroundService(Intent(this, PalmService::class.java))
            }
            Handler(Looper.getMainLooper()).postDelayed({ refresh() }, 500)
        })
        root.addView(button("Tes: kunci layar dalam 2 detik") {
            Toast.makeText(this, "Layar terkunci dalam 2 detik…", Toast.LENGTH_SHORT).show()
            Handler(Looper.getMainLooper()).postDelayed({
                if (!PalmAccessibilityService.lockScreen()) {
                    Toast.makeText(this, "Gagal: aktifkan Aksesibilitas dulu", Toast.LENGTH_LONG).show()
                }
            }, 2000)
        })

        root.addView(toggle("Gestur lambaian ✋ aktif", "gesture", true))
        root.addView(toggle("Butuh 2x lambaian (lebih aman dari salah-nyala)", "double", false))

        setContentView(ScrollView(this).apply { addView(root) })

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val sm = getSystemService(SensorManager::class.java)
        val hasProximity = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null
        status.text = buildString {
            append("Aksesibilitas (untuk kunci layar): ")
            append(if (PalmAccessibilityService.instance != null) "AKTIF ✅" else "BELUM ❌")
            append("\nPemantau sensor: ")
            append(if (PalmService.running) "JALAN ✅" else "MATI ❌")
            if (!hasProximity) append("\n⚠️ HP ini tidak punya sensor proximity")
        }
    }

    private fun label(s: String, size: Float) = TextView(this).apply {
        text = s
        textSize = size
        setPadding(0, 12, 0, 12)
    }

    private fun button(s: String, onClick: () -> Unit) = Button(this).apply {
        text = s
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun toggle(s: String, key: String, def: Boolean) = Switch(this).apply {
        text = s
        isChecked = Prefs.get(this@MainActivity, key, def)
        setPadding(0, 24, 0, 24)
        setOnCheckedChangeListener { _, v -> Prefs.put(this@MainActivity, key, v) }
    }
}
