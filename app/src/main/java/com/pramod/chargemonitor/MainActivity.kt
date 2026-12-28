package com.pramod.chargemonitor

import android.app.Activity
import android.os.Bundle
import android.os.BatteryManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.ProgressBar
import android.os.Handler
import android.os.Looper
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 13, 18)
    private val panel = Color.rgb(19, 26, 35)
    private val muted = Color.rgb(151, 164, 180)
    private val green = Color.rgb(57, 217, 138)
    private val white = Color.rgb(239, 244, 249)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var batteryManager: BatteryManager
    private lateinit var percent: TextView
    private lateinit var state: TextView
    private lateinit var progress: ProgressBar
    private lateinit var voltage: TextView
    private lateinit var current: TextView
    private lateinit var power: TextView
    private lateinit var temperature: TextView
    private lateinit var health: TextView
    private lateinit var technology: TextView
    private lateinit var timeFull: TextView
    private lateinit var session: TextView
    private lateinit var lastUpdate: TextView
    private var previousLevel = -1
    private var previousTime = 0L
    private var sessionStart = 0L
    private var sessionStartLevel = -1
    private var ratePercentPerHour = 0.0
    private var lastCharging = false

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        batteryManager = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        buildUi()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        // Discard the rate baseline while away so a long pause is not treated
        // as a real charging-rate measurement.
        previousLevel = -1
        previousTime = 0L
        super.onPause()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        scroll.addView(content)
        setContentView(scroll)

        val header = row()
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleBox.addView(text("CHARGE MONITOR", 12f, green, true))
        titleBox.addView(text("Live battery analysis", 22f, white, true))
        header.addView(titleBox, LinearLayout.LayoutParams(0, -2, 1f))
        val live = text("● LIVE", 12f, green, true).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(live)
        content.addView(header)
        content.addView(space(18))

        val hero = card()
        hero.addView(text("BATTERY LEVEL", 11f, muted, true))
        val heroRow = row()
        percent = text("--%", 52f, green, true)
        heroRow.addView(percent, LinearLayout.LayoutParams(0, -2, 1f))
        state = text("Reading…", 14f, white, true).apply { gravity = Gravity.CENTER_VERTICAL }
        heroRow.addView(state)
        hero.addView(heroRow)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(green)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(45, 56, 68))
        }
        hero.addView(progress, LinearLayout.LayoutParams(-1, dp(8)).apply { topMargin = dp(10) })
        content.addView(hero)
        content.addView(space(12))

        val grid1 = row()
        voltage = metric(grid1, "VOLTAGE", "-- V")
        current = metric(grid1, "CURRENT", "-- mA")
        content.addView(grid1)
        content.addView(space(10))
        val grid2 = row()
        power = metric(grid2, "CHARGING POWER", "-- W")
        temperature = metric(grid2, "TEMPERATURE", "-- °C")
        content.addView(grid2)
        content.addView(space(10))
        val grid3 = row()
        timeFull = metric(grid3, "EST. TIME TO FULL", "Calculating")
        health = metric(grid3, "BATTERY CONDITION", "Unavailable")
        content.addView(grid3)
        content.addView(space(10))
        val grid4 = row()
        technology = metric(grid4, "BATTERY TYPE", "—")
        session = metric(grid4, "SESSION CHANGE", "—")
        content.addView(grid4)
        content.addView(space(14))

        val info = card()
        info.addView(text("ABOUT THESE READINGS", 12f, green, true))
        info.addView(space(6))
        info.addView(text(
            "Updates once per second while this screen is open. Voltage, temperature and current come from Android's battery system; some phones do not expose every sensor.",
            13f, muted, false
        ))
        info.addView(space(8))
        info.addView(text(
            "Battery condition is a device-reported status, not a precise health percentage. Android does not provide a reliable battery-health percentage on all models. Time-to-full is estimated from recent charge-level changes.",
            12f, muted, false
        ))
        content.addView(info)
        lastUpdate = text("Waiting for battery data…", 11f, muted, false)
        lastUpdate.gravity = Gravity.CENTER
        content.addView(lastUpdate)
    }

    private fun refresh() {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (intent == null) {
            state.text = "Battery data unavailable"
            return
        }
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) (level * 100f / scale).roundToInt() else -1
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        val statusText = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Fully charged"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }
        percent.text = if (pct >= 0) "$pct%" else "N/A"
        progress.progress = pct.coerceIn(0, 100)
        state.text = statusText

        val mv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
        voltage.text = if (mv > 0) String.format(Locale.US, "%.3f V", mv / 1000.0) else "Unavailable"

        val currentUa = try { batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) } catch (_: Exception) { 0 }
        current.text = if (currentUa != Int.MIN_VALUE && currentUa != 0)
            String.format(Locale.US, "%.0f mA", currentUa / 1000.0) else "Unavailable"

        val watts = if (mv > 0 && currentUa != Int.MIN_VALUE && currentUa != 0)
            abs(mv.toDouble() * currentUa.toDouble()) / 1_000_000_000.0 else 0.0
        power.text = if (watts > 0) String.format(Locale.US, "%.2f W", watts) else "Unavailable"

        val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        temperature.text = if (temp >= 0) String.format(Locale.US, "%.1f °C", temp / 10.0) else "Unavailable"

        val healthCode = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
        health.text = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good (reported)"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Device-reported fault"
            else -> "Not reported"
        }
        technology.text = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Not reported"

        val now = System.currentTimeMillis()
        if (charging && !lastCharging) {
            sessionStart = now
            sessionStartLevel = pct
            ratePercentPerHour = 0.0
            previousLevel = pct
            previousTime = now
        } else if (charging && pct >= 0 && previousLevel < 0) {
            // Re-establish a fresh rate baseline after returning to foreground.
            previousLevel = pct
            previousTime = now
        } else if (charging && pct >= 0 && previousLevel >= 0 && now > previousTime && pct > previousLevel) {
            val hours = (now - previousTime) / 3_600_000.0
            val instantRate = (pct - previousLevel) / hours
            if (instantRate in 0.1..300.0) {
                ratePercentPerHour = if (ratePercentPerHour == 0.0) instantRate
                    else ratePercentPerHour * 0.75 + instantRate * 0.25
            }
            previousLevel = pct
            previousTime = now
        } else if (!charging) {
            previousLevel = pct
            previousTime = now
        }
        lastCharging = charging

        timeFull.text = when {
            status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100 -> "Complete"
            !charging -> "Not charging"
            ratePercentPerHour > 0.1 && pct >= 0 ->
                formatDuration(((100 - pct) / ratePercentPerHour * 60.0).roundToInt())
            else -> "Learning rate…"
        }
        session.text = if (charging && sessionStartLevel >= 0 && pct >= 0)
            "${(pct - sessionStartLevel).coerceAtLeast(0)}% gained" else "No active session"

        lastUpdate.text = "Refreshes every second • " +
                java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date())
    }

    private fun formatDuration(minutes: Int): String {
        if (minutes <= 0) return "Under 1 min"
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m} min"
    }

    private fun metric(parent: LinearLayout, label: String, initial: String): TextView {
        val box = card()
        box.addView(text(label, 10f, muted, true))
        val value = text(initial, 19f, white, true)
        box.addView(value)
        parent.addView(box, LinearLayout.LayoutParams(0, dp(88), 1f).apply {
            if (parent.childCount > 0) leftMargin = dp(8)
        })
        return value
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(13), dp(14), dp(13))
        background = GradientDrawable().apply {
            setColor(panel)
            cornerRadius = dp(16).toFloat()
        }
    }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = true
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
