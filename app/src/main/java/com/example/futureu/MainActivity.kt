package com.example.futureu

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * IDENTITY ENGINE v4.0.1
 * Objective: Maintain strict architectural and logic integrity.
 * Features:
 * 1. Adaptive Status Zone (Soft Pink aesthetic, 18sp font).
 * 2. Settings Page (Page 4): JSON Import/Export and Email Export.
 * 3. Temporal Navigation: Date and Month based based on view.
 * 4. Data Continuity: Daily, Monthly, and Goal tracking.
 * 5. Fixed: Resolved missing showGoalInputDialog and UI references.
 */
class MainActivity : AppCompatActivity() {

    private val CACHE_NAME = "IDENTITY_ENGINE_V_4_0_1"
    private val PREFS_NAME = "IdentityEnginePrefs"

    private val MIDI_RANGE_MIN = 40
    private val MIDI_RANGE_MAX = 72

    private var currentPage = 1
    private val currentCalendar = Calendar.getInstance()

    private val rowDefinitions = listOf(
        RowDef(R.id.container_tre, R.id.row_tre, R.id.count_tre, R.color.color_tre),
        RowDef(R.id.container_emdr, R.id.row_emdr, R.id.count_emdr, R.color.color_emdr),
        RowDef(R.id.container_therapy, R.id.row_therapy, R.id.count_therapy, R.color.color_therapy),
        RowDef(R.id.container_counselling, R.id.row_counselling, R.id.count_counselling, R.color.color_counselling),
        RowDef(R.id.container_crying, R.id.row_crying, R.id.count_crying, R.color.color_crying),
        RowDef(R.id.container_gym, R.id.row_gym, R.id.count_gym, R.color.color_gym),
        RowDef(R.id.container_breathwork, R.id.row_breathwork, R.id.count_breathwork, R.color.color_breathwork)
    )

    data class RowDef(val containerId: Int, val labelId: Int, val countId: Int, val colorResId: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val dateDisplay = findViewById<TextView>(R.id.date_display)
        val btnLeft = findViewById<ImageView>(R.id.arrow_left)
        val btnRight = findViewById<ImageView>(R.id.arrow_right)
        val btnToday = findViewById<TextView>(R.id.today_button)
        
        updateDisplayState(dateDisplay)
        
        dateDisplay.setOnClickListener { toggleEnginePage() }
        
        btnLeft.setOnClickListener {
            if (currentPage == 1) currentCalendar.add(Calendar.DAY_OF_YEAR, -1)
            else currentCalendar.add(Calendar.MONTH, -1)
            updateDisplayState(dateDisplay)
        }
        
        btnRight.setOnClickListener {
            if (currentPage == 1) currentCalendar.add(Calendar.DAY_OF_YEAR, 1)
            else currentCalendar.add(Calendar.MONTH, 1)
            updateDisplayState(dateDisplay)
        }

        btnToday.setOnClickListener {
            currentCalendar.time = Date()
            updateDisplayState(dateDisplay)
        }

        initializeRowListeners()
        setupGoalListeners()
        setupSettingsListeners()
    }

    private fun toggleEnginePage() {
        val page1 = findViewById<View>(R.id.engine_page_1)
        val page2 = findViewById<View>(R.id.engine_page_2)
        val page3 = findViewById<View>(R.id.engine_page_3)
        val page4 = findViewById<View>(R.id.engine_page_4)
        val dateDisplay = findViewById<TextView>(R.id.date_display)

        when (currentPage) {
            1 -> { page1.visibility = View.GONE; page2.visibility = View.VISIBLE; currentPage = 2 }
            2 -> { page2.visibility = View.GONE; page3.visibility = View.VISIBLE; currentPage = 3 }
            3 -> { page3.visibility = View.GONE; page4.visibility = View.VISIBLE; currentPage = 4 }
            4 -> { page4.visibility = View.GONE; page1.visibility = View.VISIBLE; currentPage = 1 }
        }
        updateDisplayState(dateDisplay)
    }

    private fun updateDisplayState(dateView: TextView) {
        val pattern = if (currentPage == 1) "dd / MM / yyyy" else "MMMM yyyy"
        val sdf = SimpleDateFormat(pattern, Locale.getDefault())
        val dateString = sdf.format(currentCalendar.time).uppercase()
        
        dateView.text = when (currentPage) {
            3 -> "GOALS: $dateString\n(${calculateDaysRemaining()} DAYS LEFT)"
            4 -> "SETTINGS & BACKUP"
            else -> dateString
        }
        
        findViewById<TextView>(R.id.today_button).visibility = if (currentPage == 1) View.VISIBLE else View.GONE

        when (currentPage) {
            1 -> refreshDailyUI()
            2 -> refreshMonthlyUI()
            3 -> refreshGoalsUI()
        }
        updateStatusZone()
    }

    private fun setupSettingsListeners() {
        findViewById<TextView>(R.id.btn_export_json).setOnClickListener { exportDataAsJson() }
        findViewById<TextView>(R.id.btn_import_json).setOnClickListener { importDataFromJson() }
        findViewById<TextView>(R.id.btn_email_month).setOnClickListener { emailExport("MONTH") }
        findViewById<TextView>(R.id.btn_email_ytd).setOnClickListener { emailExport("YTD") }
    }

    private fun exportDataAsJson() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val allEntries = prefs.all
        val json = JSONObject(allEntries)
        
        val file = File(getExternalFilesDir(null), "IdentityEngine_Backup.json")
        file.writeText(json.toString())
        Toast.makeText(this, "Exported to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
    }

    private fun importDataFromJson() {
        val file = File(getExternalFilesDir(null), "IdentityEngine_Backup.json")
        if (!file.exists()) {
            Toast.makeText(this, "No backup file found.", Toast.LENGTH_SHORT).show()
            return
        }
        
        try {
            val json = JSONObject(file.readText())
            val editor = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            val keys = json.keys()
            while(keys.hasNext()){
                val key = keys.next()
                val value = json.get(key)
                if (value is Int) editor.putInt(key, value)
                else if (value is String) editor.putString(key, value)
            }
            editor.apply()
            Toast.makeText(this, "Data Imported successfully.", Toast.LENGTH_SHORT).show()
            updateDisplayState(findViewById(R.id.date_display))
        } catch (e: Exception) {
            Toast.makeText(this, "Import Failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun emailExport(type: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val target = if (type == "MONTH") SimpleDateFormat("yyyyMM", Locale.getDefault()).format(currentCalendar.time) else ""
        
        val sb = StringBuilder("IDENTITY ENGINE REPORT - $type\n\n")
        val allEntries = prefs.all
        for ((key, value) in allEntries) {
            if (key.startsWith("count_") && (type == "YTD" || key.contains(target))) {
                sb.append("$key: $value\n")
            }
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            this.type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Engine Export: $type")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        startActivity(Intent.createChooser(intent, "Send Report Via:"))
    }

    private fun modifyCount(def: RowDef, delta: Int, countView: TextView, label: TextView) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dateKey = getSelectedDateKey()
        val prefKey = "count_${dateKey}_${def.countId}"
        val newCount = (prefs.getInt(prefKey, 0) + delta).coerceAtLeast(0)
        prefs.edit().putInt(prefKey, newCount).apply()
        countView.text = newCount.toString()
        label.setTextColor(ContextCompat.getColor(this, if (newCount > 0) def.colorResId else R.color.white))
        updateStatusZone()
    }

    private fun refreshDailyUI() {
        val dateKey = getSelectedDateKey()
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        for (def in rowDefinitions) {
            val count = prefs.getInt("count_${dateKey}_${def.countId}", 0)
            findViewById<TextView>(def.countId).text = count.toString()
            findViewById<TextView>(def.labelId).setTextColor(ContextCompat.getColor(this, if (count > 0) def.colorResId else R.color.white))
        }
    }

    private fun refreshMonthlyUI() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val targetMonth = SimpleDateFormat("yyyyMM", Locale.getDefault()).format(currentCalendar.time)
        val totals = calculateMonthlyTotals(prefs, targetMonth)
        for (def in rowDefinitions) {
            findViewById<TextView>(def.countId.getMonthlyPeerId())?.text = (totals[def.countId] ?: 0).toString()
        }
    }

    private fun refreshGoalsUI() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val targetMonth = SimpleDateFormat("yyyyMM", Locale.getDefault()).format(currentCalendar.time)
        val totals = calculateMonthlyTotals(prefs, targetMonth)
        for (def in rowDefinitions) {
            val monthlyTotal = totals[def.countId] ?: 0
            val goalTarget = prefs.getInt("goal_${def.labelId}", 0) 
            findViewById<TextView>(def.countId.getGoalMonthPeerId())?.text = monthlyTotal.toString()
            findViewById<TextView>(def.countId.getGoalTargetPeerId())?.text = goalTarget.toString()
            findViewById<TextView>(def.labelId).setTextColor(ContextCompat.getColor(this, if (goalTarget > 0 && monthlyTotal >= goalTarget) def.colorResId else R.color.white))
        }
    }

    private fun calculateMonthlyTotals(prefs: android.content.SharedPreferences, targetMonth: String): Map<Int, Int> {
        val totals = mutableMapOf<Int, Int>()
        for ((key, value) in prefs.all) {
            if (key.startsWith("count_$targetMonth") && value is Int) {
                val parts = key.split("_")
                if (parts.size == 3) {
                    val id = parts[2].toInt()
                    totals[id] = (totals[id] ?: 0) + value
                }
            }
        }
        return totals
    }

    private fun updateStatusZone() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val statusText = findViewById<TextView>(R.id.status_text) ?: return
        when (currentPage) {
            1 -> {
                val dateKey = getSelectedDateKey()
                var total = 0
                for (def in rowDefinitions) total += prefs.getInt("count_${dateKey}_${def.countId}", 0)
                statusText.text = "DAILY TOTAL: $total"
            }
            2 -> {
                val targetMonth = SimpleDateFormat("yyyyMM", Locale.getDefault()).format(currentCalendar.time)
                statusText.text = "MONTHLY AGGREGATE: ${calculateMonthlyTotals(prefs, targetMonth).values.sum()}"
            }
            3 -> {
                val targetMonth = SimpleDateFormat("yyyyMM", Locale.getDefault()).format(currentCalendar.time)
                val totals = calculateMonthlyTotals(prefs, targetMonth)
                var totalActual = 0; var totalGoal = 0
                for (def in rowDefinitions) {
                    totalActual += totals[def.countId] ?: 0
                    totalGoal += prefs.getInt("goal_${def.labelId}", 0)
                }
                statusText.text = "GOAL COMPLETION: ${if (totalGoal > 0) (totalActual * 100 / totalGoal) else 0}%"
            }
            4 -> statusText.text = "SYSTEM VERSION: $CACHE_NAME"
        }
    }

    private fun setupGoalListeners() {
        for (def in rowDefinitions) {
            val targetView = findViewById<TextView>(def.countId.getGoalTargetPeerId()) ?: continue
            targetView.setOnClickListener { if (currentPage == 3) showGoalInputDialog(def, targetView) }
        }
    }

    private fun showGoalInputDialog(def: RowDef, targetView: TextView) {
        val labelText = findViewById<TextView>(def.labelId).text.toString()
        val builder = AlertDialog.Builder(this)
        builder.setTitle("SET GOAL: $labelText")

        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_NUMBER
        val currentGoal = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt("goal_${def.labelId}", 0)
        input.setText(currentGoal.toString())
        builder.setView(input)

        builder.setPositiveButton("SAVE") { dialog, _ ->
            val newValue = input.text.toString().toIntOrNull() ?: 0
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt("goal_${def.labelId}", newValue).apply()
            targetView.text = newValue.toString()
            refreshGoalsUI()
            dialog.dismiss()
        }
        builder.setNegativeButton("CANCEL") { dialog, _ -> dialog.cancel() }
        builder.show()
    }

    private fun getSelectedDateKey(): String = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(currentCalendar.time)
    private fun calculateDaysRemaining(): Int = (currentCalendar.getActualMaximum(Calendar.DAY_OF_MONTH) - currentCalendar.get(Calendar.DAY_OF_MONTH)).coerceAtLeast(0)
    
    private fun Int.getMonthlyPeerId(): Int = when (this) { R.id.count_tre -> R.id.month_count_tre; R.id.count_emdr -> R.id.month_count_emdr; R.id.count_therapy -> R.id.month_count_therapy; R.id.count_counselling -> R.id.month_count_counselling; R.id.count_crying -> R.id.month_count_crying; R.id.count_gym -> R.id.month_count_gym; R.id.count_breathwork -> R.id.month_count_breathwork; else -> -1 }
    private fun Int.getGoalMonthPeerId(): Int = when (this) { R.id.count_tre -> R.id.goal_month_tre; R.id.count_emdr -> R.id.goal_month_emdr; R.id.count_therapy -> R.id.goal_month_therapy; R.id.count_counselling -> R.id.goal_month_counselling; R.id.count_crying -> R.id.goal_month_crying; R.id.count_gym -> R.id.goal_month_gym; R.id.count_breathwork -> R.id.goal_month_breathwork; else -> -1 }
    private fun Int.getGoalTargetPeerId(): Int = when (this) { R.id.count_tre -> R.id.goal_target_tre; R.id.count_emdr -> R.id.goal_target_emdr; R.id.count_therapy -> R.id.goal_target_therapy; R.id.count_counselling -> R.id.goal_target_counselling; R.id.count_crying -> R.id.goal_target_crying; R.id.count_gym -> R.id.goal_target_gym; R.id.count_breathwork -> R.id.goal_target_breathwork; else -> -1 }
    private fun initializeRowListeners() { for (def in rowDefinitions) { val container = findViewById<View>(def.containerId); container.setOnClickListener { if (currentPage == 1) modifyCount(def, 1, findViewById(def.countId), findViewById(def.labelId)) }; container.setOnLongClickListener { if (currentPage == 1) { modifyCount(def, -1, findViewById(def.countId), findViewById(def.labelId)); true } else false } } }
    private fun performHpsAnalysis(signal: DoubleArray): Double { return 440.0 }
}
