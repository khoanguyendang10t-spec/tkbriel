package com.tkb.timetable

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.LocalDateTime

class Palette(dark: Boolean) {
    val bg = if (dark) 0xFF101114.toInt() else 0xFFF4F5F9.toInt()
    val surface = if (dark) 0xFF1C1E24.toInt() else 0xFFFFFFFF.toInt()
    val text = if (dark) 0xFFECEDEF.toInt() else 0xFF16181D.toInt()
    val sub = if (dark) 0xFF9AA0A9.toInt() else 0xFF626976.toInt()
    val accent = if (dark) 0xFF8AB4F8.toInt() else 0xFF2563EB.toInt()
    val onAccent = if (dark) 0xFF101114.toInt() else 0xFFFFFFFF.toInt()
}

class MainActivity : Activity() {
    private var week = 1
    private var dark = false
    private lateinit var p: Palette
    private lateinit var content: LinearLayout
    private lateinit var weekTitle: TextView
    private lateinit var weekSub: TextView
    private lateinit var bellBtn: TextView

    private val dayNames = arrayOf("Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật")

    override fun onCreate(savedInstanceState: Bundle?) {
        dark = when (Prefs.themeMode(this)) {
            1 -> false
            2 -> true
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
        setTheme(if (dark) R.style.AppDark else R.style.AppLight)
        super.onCreate(savedInstanceState)
        p = Palette(dark)

        week = savedInstanceState?.getInt("week")
            ?: Schedule.weekOf(LocalDate.now()).coerceIn(1, Schedule.maxWeek)

        buildUi()
        render()

        Notifier.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        if (Build.VERSION.SDK_INT in 31..32) {
            val am = getSystemService(AlarmManager::class.java)
            if (!am.canScheduleExactAlarms()) {
                try {
                    startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))
                    )
                } catch (e: Exception) {
                }
            }
        }
        Notifier.scheduleUpcoming(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("week", week)
    }

    // ---------- UI ----------

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
        }

    private fun blend(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1 - t) + Color.red(b) * t).toInt()
        val g = (Color.green(a) * (1 - t) + Color.green(b) * t).toInt()
        val bl = (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
        return Color.rgb(r, g, bl)
    }

    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = t
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun squareButton(label: String, sizeDp: Int, textSp: Float, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = textSp
            gravity = Gravity.CENTER
            setTextColor(p.text)
            background = rounded(p.surface, 14)
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
            setOnClickListener { onClick() }
        }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg)
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(16), dp(16), dp(8))
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        }
        titleCol.addView(tv("Thời khóa biểu", 24f, p.text, true))
        val d0 = Schedule.FIRST_DAY
        titleCol.addView(tv("Học kỳ bắt đầu %02d/%02d/%d".format(d0.dayOfMonth, d0.monthValue, d0.year), 13f, p.sub))
        header.addView(titleCol)

        val themeBtn = squareButton("🌓", 44, 20f) { showThemeDialog() }
        (themeBtn.layoutParams as LinearLayout.LayoutParams).leftMargin = dp(8)
        header.addView(themeBtn)
        bellBtn = squareButton("🔔", 44, 20f) { showNotifyDialog() }
        (bellBtn.layoutParams as LinearLayout.LayoutParams).leftMargin = dp(8)
        header.addView(bellBtn)
        updateBell()
        root.addView(header)

        // Week navigation
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(8))
        }
        nav.addView(squareButton("‹", 46, 26f) { changeWeek(-1) })
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
            setOnClickListener { goToday() }
        }
        weekTitle = tv("", 18f, p.text, true).apply { gravity = Gravity.CENTER }
        weekSub = tv("", 13f, p.sub).apply { gravity = Gravity.CENTER }
        center.addView(weekTitle)
        center.addView(weekSub)
        center.addView(tv("chạm để về tuần hiện tại", 11f, p.accent).apply { gravity = Gravity.CENTER })
        nav.addView(center)
        nav.addView(squareButton("›", 46, 26f) { changeWeek(1) })
        root.addView(nav)

        // Content
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(0), dp(16), dp(28))
        }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f)
            isVerticalScrollBarEnabled = false
            addView(content)
        }
        root.addView(scroll)

        setContentView(root)
    }

    private fun changeWeek(delta: Int) {
        week = (week + delta).coerceIn(1, Schedule.maxWeek)
        render()
    }

    private fun goToday() {
        week = Schedule.weekOf(LocalDate.now()).coerceIn(1, Schedule.maxWeek)
        render()
    }

    private fun fmt(d: LocalDate): String = "%02d/%02d".format(d.dayOfMonth, d.monthValue)

    private fun render() {
        content.removeAllViews()
        val monday = Schedule.weekMonday(week)
        weekTitle.text = "Tuần $week"
        weekSub.text = "${fmt(monday)} – ${fmt(monday.plusDays(6))}/${monday.plusDays(6).year}"

        val byDate = Schedule.occurrencesInWeek(week).groupBy { it.date }
        val today = LocalDate.now()

        if (byDate.isEmpty()) {
            content.addView(tv("Tuần này không có lịch học 🎉", 14f, p.sub).apply {
                setPadding(dp(4), dp(8), dp(4), dp(8))
            })
        }

        for (i in 0..6) {
            val d = monday.plusDays(i.toLong())
            val isToday = d == today

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(14), dp(4), dp(6))
            }
            row.addView(tv(dayNames[i], 15f, if (isToday) p.accent else p.text, true))
            row.addView(tv("   ${fmt(d)}", 13f, p.sub))
            if (isToday) {
                row.addView(tv("Hôm nay", 11f, p.onAccent, true).apply {
                    background = rounded(p.accent, 10)
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                        leftMargin = dp(10)
                    }
                })
            }
            content.addView(row)

            val list = byDate[d].orEmpty().sortedBy { it.start }
            if (list.isEmpty()) {
                val msg = if (d.isBefore(Schedule.FIRST_DAY)) "Chưa bắt đầu học kỳ" else "Không có lịch"
                content.addView(tv(msg, 13f, p.sub).apply { setPadding(dp(4), 0, dp(4), dp(4)) })
            } else {
                list.forEach { content.addView(card(it)) }
            }
        }
    }

    private fun card(o: Occurrence): View {
        val s = o.session
        val color = if (dark) s.subject.colorDark else s.subject.colorLight
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(blend(p.surface, color, if (dark) 0.16f else 0.10f), 16)
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(8) }
            setPadding(dp(12), dp(12), dp(14), dp(12))
            if (o.end.isBefore(LocalDateTime.now())) alpha = 0.5f
        }
        val bar = View(this).apply {
            background = rounded(color, 3)
            layoutParams = LinearLayout.LayoutParams(dp(5), MATCH_PARENT).apply { rightMargin = dp(12) }
        }
        row.addView(bar)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        }
        col.addView(tv("${o.timeRange()}  ·  Tiết ${s.startPeriod}–${s.endPeriod}", 13f, color, true))
        col.addView(tv(s.subject.name, 17f, p.text, true).apply { setPadding(0, dp(2), 0, dp(2)) })
        val extra = if (s.isExercise) " · Bài tập" else ""
        col.addView(tv("📍 ${s.room} · Nhóm ${s.group}$extra", 13f, p.sub))
        row.addView(col)
        return row
    }

    // ---------- Dialogs ----------

    private fun updateBell() {
        bellBtn.text = if (Prefs.notifyEnabled(this)) "🔔" else "🔕"
    }

    private fun showThemeDialog() {
        AlertDialog.Builder(this)
            .setTitle("Giao diện")
            .setSingleChoiceItems(
                arrayOf("Tự động (theo hệ thống)", "Sáng", "Tối"),
                Prefs.themeMode(this)
            ) { d, which ->
                Prefs.setThemeMode(this, which)
                d.dismiss()
                recreate()
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    private fun showNotifyDialog() {
        val enabled = Prefs.notifyEnabled(this)
        val items = arrayOf(
            if (enabled) "Tắt nhắc học" else "Bật nhắc học",
            "Gửi thông báo thử",
            "Cài đặt ứng dụng (pin / tự khởi động)"
        )
        AlertDialog.Builder(this)
            .setTitle("Nhắc trước ${Notifier.LEAD_MINUTES} phút")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        Prefs.setNotify(this, !enabled)
                        Notifier.scheduleUpcoming(this)
                        updateBell()
                        Toast.makeText(
                            this,
                            if (!enabled) "Đã bật nhắc học" else "Đã tắt nhắc học",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    1 -> Notifier.show(
                        this, 9999,
                        "Sắp học: Giải tích 2",
                        "12:00 – 14:50 · BK.B1-GDBK.B1 · (thông báo thử)",
                        0xFF2563EB.toInt()
                    )
                    2 -> startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                    )
                }
            }
            .setNegativeButton("Đóng", null)
            .show()
    }
}
