package com.example.litestep

import android.Manifest
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.*
import android.os.*
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var avatarView: CuteAvatarView
    private lateinit var stepHistoryChart: StepHistoryChartView
    private lateinit var tvSteps: TextView
    private lateinit var tvStats: TextView
    private lateinit var tvStateBadge: TextView
    private lateinit var tvHistoryList: TextView
    private lateinit var tvGreeting: TextView
    private lateinit var tvProfileMeta: TextView
    private val idleHandler = Handler(Looper.getMainLooper())
    private var currentSteps = 0
    private var selectedDays = 7
    private var targetSteps = 8000

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) registerSensor() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        avatarView = findViewById(R.id.avatarView)
        stepHistoryChart = findViewById(R.id.stepHistoryChart)
        tvSteps = findViewById(R.id.tvSteps)
        tvStats = findViewById(R.id.tvStats)
        tvStateBadge = findViewById(R.id.tvStateBadge)
        tvHistoryList = findViewById(R.id.tvHistoryList)
        tvGreeting = findViewById(R.id.tvGreeting)
        tvProfileMeta = findViewById(R.id.tvProfileMeta)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        findViewById<Button>(R.id.btnProfile).setOnClickListener { showProfileDialog(false) }
        findViewById<Button>(R.id.btn7d).setOnClickListener { selectedDays = 7; loadHistory(7) }
        findViewById<Button>(R.id.btn30d).setOnClickListener { selectedDays = 30; loadHistory(30) }
        findViewById<Button>(R.id.btnMax).setOnClickListener { selectedDays = 365; loadHistory(365) }

        loadProfile()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            registerSensor()
        }

        val prefs = getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        currentSteps = prefs.getInt("steps_$today", 0)
        updateUI(currentSteps)
        loadHistory(selectedDays)

        if (!prefs.getBoolean("profile_set", false)) showProfileDialog(true)
    }

    private fun loadProfile() {
        val prefs = getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val name = prefs.getString("user_name", "Walker") ?: "Walker"
        val age = prefs.getInt("user_age", 28)
        val gender = prefs.getString("user_gender", "Man") ?: "Man"
        targetSteps = prefs.getInt("target_steps", 8000)

        avatarView.isFemale = (gender == "Woman")
        tvGreeting.text = "Hi, $name"
        tvProfileMeta.text = "$gender • Age $age • Target: ${String.format(Locale.getDefault(), "%,d", targetSteps)} steps"
    }

    private fun showProfileDialog(isSignUp: Boolean) {
        val prefs = getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 36, 56, 16)
        }
        val etName = EditText(this).apply {
            hint = "Enter your name"
            setText(prefs.getString("user_name", ""))
        }
        val etAge = EditText(this).apply {
            hint = "Enter your age (e.g. 28)"
            inputType = InputType.TYPE_CLASS_NUMBER
            if (prefs.contains("user_age")) setText(prefs.getInt("user_age", 28).toString())
        }
        val etTarget = EditText(this).apply {
            hint = "Daily step target (e.g. 8000)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(prefs.getInt("target_steps", 8000).toString())
        }
        val manId = View.generateViewId()
        val womanId = View.generateViewId()
        val rgGender = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val rbMan = RadioButton(this).apply { text = "Man"; id = manId }
        val rbWoman = RadioButton(this).apply { text = "Woman"; id = womanId }
        rgGender.addView(rbMan)
        rgGender.addView(rbWoman)
        if (prefs.getString("user_gender", "Man") == "Woman") rgGender.check(womanId) else rgGender.check(manId)

        layout.addView(TextView(this).apply { text = "Name" }); layout.addView(etName)
        layout.addView(TextView(this).apply { text = "Age"; setPadding(0, 16, 0, 0) }); layout.addView(etAge)
        layout.addView(TextView(this).apply { text = "Gender (Avatar Style)"; setPadding(0, 16, 0, 0) }); layout.addView(rgGender)
        layout.addView(TextView(this).apply { text = "Daily Target Steps"; setPadding(0, 16, 0, 0) }); layout.addView(etTarget)

        val builder = AlertDialog.Builder(this)
            .setTitle(if (isSignUp) "Welcome! Create Your Profile" else "Edit Profile")
            .setView(layout)
            .setCancelable(!isSignUp)
            .setPositiveButton(if (isSignUp) "Get Started" else "Save") { _, _ ->
                val name = etName.text.toString().trim().ifEmpty { "Walker" }
                val age = etAge.text.toString().toIntOrNull() ?: 28
                val target = (etTarget.text.toString().toIntOrNull() ?: 8000).coerceAtLeast(500)
                val gender = if (rgGender.checkedRadioButtonId == womanId) "Woman" else "Man"
                prefs.edit().putString("user_name", name).putInt("user_age", age)
                    .putString("user_gender", gender).putInt("target_steps", target)
                    .putBoolean("profile_set", true).apply()
                loadProfile()
                updateUI(currentSteps)
                loadHistory(selectedDays)
            }
        if (!isSignUp) builder.setNegativeButton("Cancel", null)
        builder.show()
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
                if (currentSteps >= targetSteps) {
                    avatarView.avatarState = CuteAvatarView.State.TIRED
                    tvStateBadge.text = "TIRED (GOAL REACHED) • TODAY'S STEPS"
                } else {
                    avatarView.avatarState = CuteAvatarView.State.STANDING
                    tvStateBadge.text = "STANDING • TODAY'S STEPS"
                }
            }, 2500)

            updateUI(currentSteps)
            loadHistory(selectedDays)
            val mgr = AppWidgetManager.getInstance(application)
            val ids = mgr.getAppWidgetIds(ComponentName(application, StepWidgetProvider::class.java))
            sendBroadcast(Intent(this, StepWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
    }

    private fun updateUI(steps: Int) {
        tvSteps.text = String.format(Locale.getDefault(), "%,d", steps)
        val km = steps * 0.000762
        val kcal = (steps * 0.04).toInt()
        val pct = ((steps.toFloat() / targetSteps) * 100).toInt()
        tvStats.text = String.format(Locale.getDefault(), "%.2f km  •  %d kcal  •  %d%% goal", km, kcal, pct)
    }

    private fun loadHistory(days: Int) {
        val prefs = getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val allEntries = prefs.all
            .filterKeys { it.startsWith("steps_") }
            .mapNotNull { (key, value) ->
                val steps = value as? Int ?: return@mapNotNull null
                key.removePrefix("steps_") to steps
            }
            .sortedByDescending { it.first }
            .take(days)

        val sb = StringBuilder()
        for ((date, steps) in allEntries) {
            sb.append("📅 $date  —  ${String.format(Locale.getDefault(), "%,d", steps)} steps\n")
        }
        tvHistoryList.text = if (sb.isEmpty()) "Walk with your phone to start recording history!" else sb.toString()

        val chartEntries = allEntries.reversed().map { (date, steps) ->
            StepHistoryChartView.Entry(date, steps)
        }
        stepHistoryChart.setData(chartEntries, targetSteps)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
```[cite: 3]

Commit that to `app/src/main/java/com/example/litestep/MainActivity.kt` and re-run **Build Android APK**[cite: 3, 6, 12].
