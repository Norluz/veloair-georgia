package ge.veloair.app.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.concurrent.TimeUnit

object SafeHttpClient {

    const val MAX_JSON_BYTES: Long = 4L * 1024L * 1024L // 4 MB cap against OOM/DoS
    const val MAX_APK_BYTES: Long = 80L * 1024L * 1024L // 80 MB cap for APK updates

    val apiClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false) // Block HTTPS -> HTTP downgrade redirects
        .addInterceptor { chain ->
            val req = chain.request()
            if (!req.url.isHttps) {
                throw SecurityException("არაუსაფრთხო HTTP კავშირი დაბლოკილია")
            }
            chain.proceed(req)
        }
        .build()

    val updaterClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .addNetworkInterceptor { chain ->
            val req = chain.request()
            if (!req.url.isHttps || !isTrustedGithubHost(req.url.host)) {
                throw SecurityException("არასანდო განახლების ჰოსტი დაბლოკილია: ${req.url.host}")
            }
            chain.proceed(req)
        }
        .build()

    fun isTrustedGithubHost(host: String?): Boolean {
        val h = host?.trim()?.lowercase().orEmpty()
        if (h.isBlank()) return false
        return h == "github.com" ||
            h == "api.github.com" ||
            h == "objects.githubusercontent.com" ||
            h == "release-assets.githubusercontent.com" ||
            h.endsWith(".githubusercontent.com")
    }

    fun isTrustedGithubUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return runCatching {
            val uri = URI(url)
            uri.scheme.equals("https", ignoreCase = true) && isTrustedGithubHost(uri.host)
        }.getOrDefault(false)
    }

    fun executeBoundedGet(url: String, userAgent: String, maxBytes: Long = MAX_JSON_BYTES): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .build()

        apiClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("სერვერის შეცდომა: HTTP ${resp.code}")
            }
            val body = resp.body ?: throw IllegalStateException("ცარიელი პასუხი სერვერიდან")
            val contentLength = body.contentLength()
            if (contentLength > maxBytes) {
                throw SecurityException("პასუხის ზომა აღემატება დასაშვებ ლიმიტს")
            }
            body.byteStream().use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    total += read
                    if (total > maxBytes) {
                        throw SecurityException("პასუხის ზომა აღემატება დასაშვებ ლიმიტს")
                    }
                    out.write(buf, 0, read)
                }
                return out.toString(Charsets.UTF_8.name())
            }
        }
    }

    fun sanitizeInput(raw: String, maxLen: Int): String {
        return raw
            .filter { ch -> ch == '\n' || ch >= ' ' }
            .trim()
            .take(maxLen)
    }

    fun isValidGeoCoord(lat: Double, lon: Double): Boolean {
        return lat.isFinite() && lon.isFinite() && lat in -85.0..85.0 && lon in -180.0..180.0
    }
}
