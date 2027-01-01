// Field
private lateinit var stepHistoryChart: StepHistoryChartView

// Inside onCreate(), after setContentView(...)
stepHistoryChart = findViewById(R.id.stepHistoryChart)

// Replace loadHistory(days: Int) with:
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
