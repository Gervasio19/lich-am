package com.gervasio.licham

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val size: Long,
)

/**
 * Kiểm tra và cài bản mới từ GitHub Releases (giống app bóng đá, nhưng repo public nên không cần token).
 * Mỗi release có dòng `versionCode=N` trong ghi chú để so với bản đang cài.
 * Các hàm check/download chạy mạng: gọi từ luồng nền.
 */
object Updater {
    val enabled: Boolean get() = BuildConfig.UPDATES_ENABLED

    private fun open(url: String, accept: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "LichAm/${BuildConfig.VERSION_NAME}")
        }

    /** Xoá file APK cũ đã tải về. */
    fun cleanup(context: Context) {
        File(context.cacheDir, "updates").listFiles()?.forEach { it.delete() }
    }

    /** Trả về thông tin bản mới, null nếu đang dùng bản mới nhất. Ném lỗi nếu không kết nối được. */
    fun check(): UpdateInfo? {
        val conn = open(
            "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest",
            "application/vnd.github+json"
        )
        try {
            if (conn.responseCode != 200) error("GitHub trả lỗi ${conn.responseCode}")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            val body = json.optString("body")
            val code = Regex("versionCode=(\\d+)").find(body)?.groupValues?.get(1)?.toIntOrNull()
                ?: tag.substringAfterLast('.').toIntOrNull()
                ?: return null
            if (code <= BuildConfig.VERSION_CODE) return null
            val assets = json.optJSONArray("assets") ?: return null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) {
                    val notes = body.lines()
                        .filterNot { it.startsWith("versionCode=") }
                        .joinToString("\n").replace("**", "").trim()
                    return UpdateInfo(code, tag.removePrefix("v"), notes, a.getString("url"), a.optLong("size"))
                }
            }
            return null
        } finally {
            conn.disconnect()
        }
    }

    /** Tải APK vào cache. onProgress nhận 0..1 (gọi trên luồng nền). */
    fun download(context: Context, info: UpdateInfo, onProgress: (Float) -> Unit): File {
        var conn = open(info.apkUrl, "application/octet-stream")
        var hops = 0
        // GitHub chuyển hướng sang link tải thật
        while (conn.responseCode in 300..399 && hops < 5) {
            val location = conn.getHeaderField("Location") ?: break
            conn.disconnect()
            conn = open(location, "application/octet-stream")
            hops++
        }
        if (conn.responseCode != 200) error("Tải bản cập nhật thất bại (${conn.responseCode})")
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "LichAm-${info.versionName}.apk")
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.size
        conn.inputStream.use { input ->
            file.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    done += n
                    if (total > 0) onProgress(done.toFloat() / total)
                }
            }
        }
        conn.disconnect()
        onProgress(1f)
        return file
    }

    /** Mở trình cài đặt. Trả về false nếu cần cấp quyền "cài ứng dụng không rõ nguồn" trước. */
    fun install(context: Context, apk: File): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return true
    }
}
