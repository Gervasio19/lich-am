package com.gervasio.licham

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ProgressBar
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.time.LocalDate

class MainActivity : Activity() {

    /** APK đã tải xong nhưng đang chờ cấp quyền cài đặt. */
    private var pendingApk: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK

        val dp = resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(24), px(32), px(24), px(32))
            setBackgroundColor(Color.BLACK)
        }

        fun text(s: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
            TextView(this).apply {
                text = s
                textSize = size
                setTextColor(color)
                if (bold) typeface = Typeface.DEFAULT_BOLD
            }

        val today = LocalDate.now()
        val lunar = LunarCalendar.fromSolar(today)

        root.addView(text("Hôm nay", 16f, Color.parseColor("#99FFFFFF")))
        root.addView(text("${today.dayOfMonth}/${today.monthValue}/${today.year}", 44f, bold = true))
        root.addView(
            text(
                "Âm lịch: ngày ${lunar.day} tháng ${lunar.month}" +
                    (if (lunar.leap) " (nhuận)" else "") +
                    " năm ${LunarCalendar.canChiYear(lunar.year)}",
                18f, Color.parseColor("#FFB74D")
            )
        )

        val addBtn = Button(this).apply {
            text = "Thêm widget ra màn hình chính"
            setOnClickListener { requestPinWidget() }
        }
        root.addView(addBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = px(24); bottomMargin = px(24) })

        root.addView(text("30 ngày tới", 16f, Color.parseColor("#99FFFFFF")))
        for (i in 0 until 30) {
            val d = today.plusDays(i.toLong())
            val l = LunarCalendar.fromSolar(d)
            val special = l.day == 1 || l.day == 15
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, px(8), 0, px(8))
                gravity = Gravity.CENTER_VERTICAL
            }
            val color = if (d.dayOfWeek.value == 7) Color.parseColor("#FF7A7A") else Color.WHITE
            row.addView(text(LunarCalendar.weekdayShort(d), 16f, color), LinearLayout.LayoutParams(px(48), -2))
            row.addView(text("%02d/%02d".format(d.dayOfMonth, d.monthValue), 18f, color, bold = true),
                LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(text(LunarCalendar.shortText(l) + if (l.day == 1) "  Mùng 1" else if (l.day == 15) "  Rằm" else "",
                16f, if (special) Color.parseColor("#FFB74D") else Color.parseColor("#CCFFFFFF")))
            root.addView(row)
        }

        root.addView(text("Phiên bản ${BuildConfig.VERSION_NAME}", 13f, Color.parseColor("#66FFFFFF")),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = px(24) })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(root)
        })

        // Mở app cũng làm mới widget luôn
        LunarWidgetProvider.updateAll(this)

        if (Updater.enabled && savedInstanceState == null) checkForUpdate()
    }

    override fun onResume() {
        super.onResume()
        // Quay lại sau khi cấp quyền "cài ứng dụng không rõ nguồn" → mở trình cài luôn
        val apk = pendingApk
        if (apk != null && packageManager.canRequestPackageInstalls()) {
            pendingApk = null
            Updater.install(this, apk)
        }
    }

    /** Kiểm tra ngầm khi mở app. Không có bản mới hoặc lỗi mạng thì im lặng. */
    private fun checkForUpdate() {
        Thread {
            Updater.cleanup(this)
            val info = runCatching { Updater.check() }.getOrNull() ?: return@Thread
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                AlertDialog.Builder(this)
                    .setTitle("Có bản mới ${info.versionName}")
                    .setMessage(
                        "Bạn đang dùng ${BuildConfig.VERSION_NAME}." +
                            (if (info.notes.isNotBlank()) "\n\n${info.notes}" else "")
                    )
                    .setPositiveButton("Cập nhật") { _, _ -> downloadAndInstall(info) }
                    .setNegativeButton("Để sau", null)
                    .show()
            }
        }.start()
    }

    private fun downloadAndInstall(info: UpdateInfo) {
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            val p = (24 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, 0)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Đang tải bản ${info.versionName}…")
            .setView(bar)
            .setCancelable(false)
            .show()
        Thread {
            var last = -1
            val result = runCatching {
                Updater.download(this, info) { f ->
                    val pct = (f * 100).toInt()
                    if (pct != last) {
                        last = pct
                        runOnUiThread { bar.progress = pct }
                    }
                }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                dialog.dismiss()
                result.onSuccess { apk ->
                    if (!Updater.install(this, apk)) {
                        pendingApk = apk
                        Toast.makeText(this, "Cho phép Lịch Âm cài ứng dụng rồi quay lại", Toast.LENGTH_LONG).show()
                    }
                }.onFailure { e ->
                    Toast.makeText(this, e.message ?: "Tải bản cập nhật thất bại", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun requestPinWidget() {
        val manager = getSystemService(AppWidgetManager::class.java)
        if (manager != null && manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(ComponentName(this, LunarWidgetProvider::class.java), null, null)
        } else {
            Toast.makeText(
                this,
                "Giữ ngón tay trên màn hình chính → Widget → Lịch Âm",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
