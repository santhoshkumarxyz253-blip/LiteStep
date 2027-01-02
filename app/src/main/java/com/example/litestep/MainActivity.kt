package com.example.litestep

import android.Manifest
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var drawerAccountBody: LinearLayout
    private lateinit var drawerAccountHeader: TextView
    private lateinit var tvDrawerAccountInfo: TextView
    private lateinit var drawerAboutHeader: TextView
    private lateinit var tvDrawerAboutBody: TextView

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var avatarView: CuteAvatarView
    private lateinit var trendView: StepTrendView
    private lateinit var activityGraphView: ActivityGraphView
    private lateinit var tvStepCount: TextView
    private lateinit var tvSummaryMetrics: TextView
    private lateinit var tvStatusBadge: TextView
    private lateinit var tvMotivation: TextView
    private lateinit var tvGoalLegend: TextView
    private lateinit var historyContainer: LinearLayout
    private lateinit var tvGreeting: TextView
    private lateinit var tvProfileMeta: TextView
    private lateinit var tab7d: TextView
    private lateinit var tab30d: TextView
    private lateinit var tabMax: TextView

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

        drawerLayout = findViewById(R.id.drawerLayout)
        drawerAccountHeader = findViewById(R.id.drawerAccountHeader)
        drawerAccountBody = findViewById(R.id.drawerAccountBody)
        tvDrawerAccountInfo = findViewById(R.id.tvDrawerAccountInfo)
        drawerAboutHeader = findViewById(R.id.drawerAboutHeader)
        tvDrawerAboutBody = findViewById(R.id.tvDrawerAboutBody)

        avatarView = findViewById(R.id.avatarView)
        trendView = findViewById(R.id.trendView)
        activityGraphView = findViewById(R.id.activityGraphView)
        tvStepCount = findViewById(R.id.tvStepCount)
        tvSummaryMetrics = findViewById(R.id.tvSummaryMetrics)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvMotivation = findViewById(R.id.tvMotivation)
        tvGoalLegend = findViewById(R.id.tvGoalLegend)
        historyContainer = findViewById(R.id.historyContainer)
        tvGreeting = findViewById(R.id.tvGreeting)
        tvProfileMeta = findViewById(R.id.tvProfileMeta)
        tab7d = findViewById(R.id.tab7d)
        tab30d = findViewById(R.id.tab30d)
        tabMax = findViewById(R.id.tabMax)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        findViewById<View>(R.id.btnMenu).setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }
        findViewById<Button>(R.id.btnDrawerEditProfile).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            showProfileDialog(false)
        }

        drawerAccountHeader.setOnClickListener {
            val expand = drawerAccountBody.visibility != View.VISIBLE
            drawerAccountBody.visibility = if (expand) View.VISIBLE else View.GONE
            drawerAccountHeader.text = if (expand) "Account & Profile  ▾" else "Account & Profile  ▸"
        }

        drawerAboutHeader.setOnClickListener {
            val expand = tvDrawerAboutBody.visibility != View.VISIBLE
            tvDrawerAboutBody.visibility = if (expand) View.VISIBLE else View.GONE
            drawerAboutHeader.text = if (expand) "About App  ▾" else "About App  ▸"
        }

        tab7d.setOnClickListener { selectRange(7) }
        tab30d.setOnClickListener { selectRange(30) }
        tabMax.setOnClickListener { selectRange(365) }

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
        selectRange(selectedDays)
        updateUI(currentSteps)

        if (!prefs.getBoolean("profile_set", false)) showProfileDialog(true)
    }

    private fun selectRange(days: Int) {
        selectedDays = days
        val tabs = listOf(7 to tab7d, 30 to tab30d, 365 to tabMax)
        tabs.forEach { (value, view) ->
            val active = value == days
            view.setBackgroundResource(if (active) R.drawable.bg_glass_pill else 0)
            view.setTextColor(if (active) Color.WHITE else Color.parseColor("#CCFFFFFF"))
        }
        loadHistory(days)
    }

    private fun loadProfile() {
        val prefs = getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val name = prefs.getString("user_name", "Walker") ?: "Walker"
        val age = prefs.getInt("user_age", 28)
        val gender = prefs.getString("user_gender", "Man") ?: "Man"
        targetSteps = prefs.getInt("target_steps", 8000)
        val formattedTarget = String.format(Locale.getDefault(), "%,d", targetSteps)

        avatarView.isFemale = (gender == "Woman")
        tvGreeting.text = "Hi, $name"
        tvProfileMeta.text = "$gender • Age $age • Target: $formattedTarget steps"
        tvGoalLegend.text = "-- Goal ($formattedTarget)"
        tvDrawerAccountInfo.text =
            "Name: $name\nGender: $gender\nAge: $age\nDaily Target: $formattedTarget steps"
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
                notifyWidget()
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
            tvStatusBadge.text = "WALKING"
            tvStatusBadge.setTextColor(
                if (avatarView.isFemale) Color.parseColor("#F472B6") else Color.parseColor("#38BDF8")
            )
            idleHandler.removeCallbacksAndMessages(null)
            idleHandler.postDelayed({
                if (currentSteps >= targetSteps) {
                    avatarView.avatarState = CuteAvatarView.State.TIRED
                    tvStatusBadge.text = "TIRED"
                    tvStatusBadge.setTextColor(Color.parseColor("#FBBF24"))
                } else {
                    avatarView.avatarState = CuteAvatarView.State.STANDING
                    tvStatusBadge.text = "STANDING"
                    tvStatusBadge.setTextColor(
                        if (avatarView.isFemale) Color.parseColor("#F472B6") else Color.parseColor("#38BDF8")
                    )
                }
            }, 2500)

            updateUI(currentSteps)
            loadHistory(selectedDays)
            notifyWidget()
        }
    }

    private fun notifyWidget() {
        val mgr = AppWidgetManager.getInstance(application)
        val ids = mgr.getAppWidgetIds(ComponentName(application, StepWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            sendBroadcast(Intent(this, StepWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            })
        }
    }

    private fun updateUI(steps: Int) {
        tvStepCount.text = String.format(Locale.getDefault(), "%,d", steps)
        val km = steps * 0.000762
        val kcal = (steps * 0.04).toInt()
        val pct = ((steps.toFloat() / targetSteps) * 100).toInt()
        tvSummaryMetrics.text = String.format(Locale.getDefault(), "%.2f km • %d kcal • %d%% goal", km, kcal, pct)

        val remaining = (targetSteps - steps).coerceAtLeast(0)
        tvMotivation.text = if (remaining == 0) {
            "Goal reached! You crushed your ${String.format(Locale.getDefault(), "%,d", targetSteps)}-step target."
        } else {
            "Keep walking! ${String.format(Locale.getDefault(), "%,d", remaining)} steps left to reach your ${String.format(Locale.getDefault(), "%,d", targetSteps)} goal."
        }

        if (steps >= targetSteps && avatarView.avatarState != CuteAvatarView.State.WALKING) {
            avatarView.avatarState = CuteAvatarView.State.TIRED
            tvStatusBadge.text = "TIRED"
            tvStatusBadge.setTextColor(Color.parseColor("#FBBF24"))
        } else if (avatarView.avatarState != CuteAvatarView.State.WALKING) {
            avatarView.avatarState = CuteAvatarView.State.STANDING
            tvStatusBadge.text = "STANDING"
            tvStatusBadge.setTextColor(
                if (avatarView.isFemale) Color.parseColor("#F472B6") else Color.parseColor("#38BDF8")
            )
        }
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

        historyContainer.removeAllViews()
        if (allEntries.isEmpty()) {
            historyContainer.addView(TextView(this).apply {
                text = "Walk with your phone to start recording history!"
                setTextColor(Color.parseColor("#CCFFFFFF"))
                textSize = 14f
            })
        } else {
            val density = resources.displayMetrics.density
            allEntries.take(7).forEach { (date, steps) ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
                }
                row.addView(TextView(this).apply {
                    text = "📅 $date"
                    setTextColor(Color.parseColor("#E6FFFFFF"))
                    textSize = 14f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                row.addView(TextView(this).apply {
                    text = "${String.format(Locale.getDefault(), "%,d", steps)} steps"
                    setTextColor(Color.WHITE)
                    textSize = 14f
                })
                historyContainer.addView(row)
            }
        }

        val ordered = allEntries.reversed()
        trendView.setData(ordered.map { (date, steps) -> StepTrendView.Point(date.takeLast(5), steps) })
        activityGraphView.setData(
            ordered.map { (date, steps) -> ActivityGraphView.BarItem(date.takeLast(5), steps) },
            targetSteps
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
