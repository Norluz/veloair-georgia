package ge.veloair.app.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import ge.veloair.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class AppUpdater {

    private val client = SafeHttpClient.updaterClient

    suspend fun checkForUpdate(): AppReleaseInfo? = withContext(Dispatchers.IO) {
        val fromApi = runCatching { checkViaGithubApi() }.getOrNull()
        fromApi ?: runCatching { checkViaRedirectFallback() }.getOrNull()
    }

    private fun checkViaGithubApi(): AppReleaseInfo? {
        val url = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("Cache-Control", "no-cache")
            .header("User-Agent", "VeloAirGeorgia/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val respBody = resp.body ?: return null
            val body = SafeHttpClient.readBoundedUtf8(respBody, 512L * 1024L)
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val cleanRemote = tag.removePrefix("v").removePrefix("V")
            if (cleanRemote.isBlank()) return null

            if (!isNewerVersion(cleanRemote, BuildConfig.VERSION_NAME)) {
                return null
            }

            val assets = json.optJSONArray("assets") ?: return null
            var apkUrl = ""
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
            if (apkUrl.isBlank()) return null
            if (!SafeHttpClient.isTrustedRepoReleaseUrl(apkUrl, BuildConfig.GITHUB_OWNER, BuildConfig.GITHUB_REPO)) {
                return null
            }

            val publishedRaw = json.optString("published_at", "")
            val publishedKa = try {
                OffsetDateTime.parse(publishedRaw)
                    .atZoneSameInstant(GEORGIA_ZONE)
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm"))
            } catch (_: Exception) {
                ""
            }

            return AppReleaseInfo(
                tagName = tag,
                versionName = cleanRemote,
                title = json.optString("name", "ახალი ვერსია $tag").ifBlank { "ახალი ვერსია $tag" },
                releaseNotes = json.optString("body", "გაუმჯობესებები და სიახლეები.")
                    .ifBlank { "გაუმჯობესებები და სიახლეები." },
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                publishedAtKa = publishedKa
            )
        }
    }

    private fun checkViaRedirectFallback(): AppReleaseInfo? {
        val url = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
        val req = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache")
            .header("User-Agent", "ihaeri/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(req).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            val tag = extractTagFromReleaseUrl(finalUrl) ?: return null
            val cleanRemote = tag.removePrefix("v").removePrefix("V")
            if (cleanRemote.isBlank() || !isNewerVersion(cleanRemote, BuildConfig.VERSION_NAME)) {
                return null
            }
            val apkUrl = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/download/$tag/ihaeri-$tag.apk"
            if (!SafeHttpClient.isTrustedRepoReleaseUrl(apkUrl, BuildConfig.GITHUB_OWNER, BuildConfig.GITHUB_REPO)) {
                return null
            }
            return AppReleaseInfo(
                tagName = tag,
                versionName = cleanRemote,
                title = "ihaeri $tag",
                releaseNotes = "გამოვიდა ახალი ვერსია $tag — დააჭირეთ 1-კლიკით განახლებისთვის.",
                apkDownloadUrl = apkUrl,
                apkSizeBytes = 0L,
                publishedAtKa = ""
            )
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Remove stale APK downloads so old builds don't waste storage
        updatesDir.listFiles()?.filter { it.extension.equals("apk", ignoreCase = true) }?.forEach {
            runCatching { it.delete() }
        }
        val safeVersion = SafeHttpClient.sanitizeFileToken(release.versionName, 24).ifBlank { "update" }
        val apkFile = File(updatesDir, "ihaeri-$safeVersion.apk")
        if (!apkFile.canonicalPath.startsWith(updatesDir.canonicalPath + File.separator)) {
            throw SecurityException("არავალიდური ფაილის გზა")
        }
        if (apkFile.exists()) apkFile.delete()

        if (!SafeHttpClient.isTrustedRepoReleaseUrl(release.apkDownloadUrl, BuildConfig.GITHUB_OWNER, BuildConfig.GITHUB_REPO)) {
            throw SecurityException("არასანდო განახლების ბმული დაბლოკილია")
        }

        val req = Request.Builder()
            .url(release.apkDownloadUrl)
            .header("User-Agent", "ihaeri/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("APK-ის გადმოწერა ვერ მოხერხდა (HTTP ${resp.code})")
            }
            val body = resp.body ?: throw IllegalStateException("ცარიელი ფაილი")
            val total = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
            if (total > SafeHttpClient.MAX_APK_BYTES) {
                throw SecurityException("APK ფაილის ზომა აღემატება დასაშვებ ლიმიტს")
            }

            body.byteStream().use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        downloaded += read
                        if (downloaded > SafeHttpClient.MAX_APK_BYTES) {
                            throw SecurityException("APK ფაილის ზომა აღემატება დასაშვებ ლიმიტს")
                        }
                        output.write(buf, 0, read)
                        if (total > 0) {
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
        }
        if (apkFile.length() < 100_000L || !hasValidZipHeader(apkFile)) {
            apkFile.delete()
            throw SecurityException("ჩამოტვირთული APK ფაილი დაზიანებულია ან არავალიდურია")
        }
        onProgress(1f)
        apkFile
    }

    private fun hasValidZipHeader(file: File): Boolean {
        return runCatching {
            file.inputStream().use { ins ->
                val h = ByteArray(4)
                val n = ins.read(h)
                n == 4 && h[0] == 0x50.toByte() && h[1] == 0x4B.toByte() &&
                    h[2] == 0x03.toByte() && h[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                return false
            }
        }

        // Use official Android PackageInstaller Session API so the APK is staged into the system
        // before self-update starts (prevents OxygenOS/OnePlus/Android 14+ FileProvider stream failure!)
        val sessionCommitted = runCatching {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
            }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("ihaeri_update.apk", 0, apkFile.length()).use { out ->
                    FileInputStream(apkFile).use { input ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                        }
                        session.fsync(out)
                    }
                }
                val callbackIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                    action = "${context.packageName}.ACTION_INSTALL_RESULT"
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pendingIntent = PendingIntent.getBroadcast(context, sessionId, callbackIntent, flags)
                session.commit(pendingIntent.intentSender)
            }
            true
        }.getOrDefault(false)

        if (sessionCommitted) return true

        // Fallback to FileProvider ACTION_VIEW if PackageInstaller session fails on any OEM
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }

    companion object {
        fun cleanupOldApks(context: Context, maxAgeMs: Long = 24L * 60L * 60L * 1000L) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates")
                if (!updatesDir.exists()) return
                val cutoff = System.currentTimeMillis() - maxAgeMs
                updatesDir.listFiles()?.forEach { file ->
                    if (file.isFile && file.extension.equals("apk", ignoreCase = true) && file.lastModified() < cutoff) {
                        file.delete()
                    }
                }
            }
        }

        internal fun extractTagFromReleaseUrl(finalUrl: String): String? {
            val marker = "/releases/tag/"
            val idx = finalUrl.indexOf(marker)
            if (idx < 0) return null
            val raw = finalUrl.substring(idx + marker.length)
                .substringBefore('?')
                .substringBefore('#')
                .substringBefore('/')
                .trim()
            return raw.takeIf { it.isNotBlank() && it.length <= 32 }
        }

        fun isNewerVersion(remote: String, current: String): Boolean {
            val rParts = remote.split(".").mapNotNull { it.toIntOrNull() }
            val cParts = current.split(".").mapNotNull { it.toIntOrNull() }
            val maxLen = maxOf(rParts.size, cParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val c = cParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }
    }
}
