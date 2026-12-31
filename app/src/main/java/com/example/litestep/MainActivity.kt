package com.example.litestep

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var avatarView: CuteAvatarView
    private lateinit var tvSteps: TextView
    private lateinit var tvStats: TextView
    private lateinit var tvStateBadge: TextView
    private lateinit var tvHistoryList: TextView

    private val idleHandler = Handler(Looper.getMainLooper())
    private var currentSteps = 0

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) registerSensor() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        avatarView = findViewById(R.id.avatarView)
        tvSteps = findViewById(R.id.tvSteps)
        tvStats = findViewById(R.id.tvStats)
        tvStateBadge = findViewById(R.id.tvStateBadge)
        tvHistoryList = findViewById(R.id.tvHistoryList)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        findViewById<Button>(R.id.btn7d).setOnClickListener { loadHistory(7) }
        findViewById<Button>(R.id.btn30d).setOnClickListener { loadHistory(30) }
        findViewById<Button>(R.id.btnMax).setOnClickListener { loadHistory(365) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            registerSensor()
        }
        loadHistory(7)
    }

    private fun registerSensor() {
        stepSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val total = event.values[0]
            val prefs = getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            var baseline = prefs.getFloat("base_$today", -1f)

            if (baseline < 0f || total < baseline) {
                baseline = total
                prefs.edit().putFloat("base_$today", baseline).apply()
            }

            currentSteps = (total - baseline).toInt().coerceAtLeast(0)
            prefs.edit().putInt("steps_$today", currentSteps).apply()

            avatarView.avatarState = CuteAvatarView.State.WALKING
            tvStateBadge.text = "WALKING • TODAY'S STEPS"
            idleHandler.removeCallbacksAndMessages(null)
            idleHandler.postDelayed({
                if (currentSteps >= 8000) {
                    avatarView.avatarState = CuteAvatarView.State.TIRED
                    tvStateBadge.text = "TIRED (8K+ GOAL) • TODAY'S STEPS"
                } else {
                    avatarView.avatarState = CuteAvatarView.State.STANDING
                    tvStateBadge.text = "STANDING • TODAY'S STEPS"
                }
            }, 2500)

            updateUI(currentSteps)
            updateHomeWidget()
        }
    }

    private fun updateUI(steps: Int) {
        tvSteps.text = String.format(Locale.getDefault(), "%,d", steps)
        val km = steps * 0.000762
        val kcal = (steps * 0.04).toInt()
        tvStats.text = String.format(Locale.getDefault(), "%.2f km  •  %d kcal", km, kcal)
    }

    private fun loadHistory(days: Int) {
        val prefs = getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val allEntries = prefs.all.filterKeys { it.startsWith("steps_") }
            .toSortedMap(compareByDescending { it })
            .entries.take(days)

        val sb = StringBuilder()
        for ((key, value) in allEntries) {
            val date = key.removePrefix("steps_")
            sb.append("📅 $date  —  ${String.format(Locale.getDefault(), "%,d", value as Int)} steps\n")
        }
        tvHistoryList.text = if (sb.isEmpty()) "Walk with your phone to start recording history!" else sb.toString()
    }

    private fun updateHomeWidget() {
        val intent = Intent(this, StepWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            val ids = AppWidgetManager.getInstance(application)
                .getAppWidgetIds(ComponentName(application, StepWidgetProvider::class.java))
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        sendBroadcast(intent)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
