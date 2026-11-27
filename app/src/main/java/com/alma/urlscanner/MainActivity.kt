package com.alma.urlscanner

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.graphics.Typeface
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64

class MainActivity : Activity() {
    private val apiBase = "https://api.urlquery.net"
    private val executor = Executors.newSingleThreadExecutor()
    private val busy = AtomicBoolean(false)
    @Volatile private var activeConnection: HttpURLConnection? = null

    private lateinit var apiKey: EditText
    private lateinit var target: EditText
    private lateinit var reportId: EditText
    private lateinit var queueId: EditText
    private lateinit var userAgent: EditText
    private lateinit var tags: EditText
    private lateinit var access: Spinner
    private lateinit var output: TextView
    private lateinit var status: TextView
    private val actionButtons = mutableListOf<Button>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        try {
            apiKey.setText(SecretStore(this).read() ?: "")
        } catch (e: Exception) {
            status.text = "API key tersimpan tidak dapat dibuka. Simpan ulang API key. (${e.message ?: "kesalahan Keystore"})"
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(22))
            setBackgroundColor(0xFFF4F6FA.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "ALMA URL Scanner\nURL intelligence & threat analysis"
            textSize = 23f; setTextColor(0xFF101828.toInt()); typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(16))
        }
        content.addView(title)
        content.addView(label("URLQuery API key"))
        apiKey = EditText(this).apply {
            hint = "Masukkan API key"; inputType = 129; setSingleLine(true)
            setTextColor(0xFF101828.toInt()); setBackgroundColor(0xFFFFFFFF.toInt())
        }
        content.addView(apiKey, matchWrap())
        addAction(content, "Simpan API key") {
            val value = apiKey.text.toString().trim()
            if (value.isBlank()) show("API key masih kosong") else try {
                SecretStore(this).write(value)
                show("API key berhasil disimpan secara terenkripsi di perangkat")
            } catch (e: Exception) {
                show("Gagal menyimpan API key: ${e.message ?: "kesalahan penyimpanan"}")
            }
        }
        addAction(content, "Hapus API key tersimpan") {
            try {
                SecretStore(this).delete()
                apiKey.setText("")
                show("API key tersimpan telah dihapus")
            } catch (e: Exception) { show("Gagal menghapus API key: ${e.message ?: "kesalahan"}") }
        }

        content.addView(label("URL / domain / query"))
        target = EditText(this).apply {
            hint = "https://example.com"; setSingleLine(true)
            setTextColor(0xFF101828.toInt()); setBackgroundColor(0xFFFFFFFF.toInt())
        }
        content.addView(target, matchWrap())
        content.addView(label("User-Agent untuk Submit"))
        userAgent = EditText(this).apply {
            setSingleLine(true)
            setText("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setTextColor(0xFF101828.toInt()); setBackgroundColor(0xFFFFFFFF.toInt())
        }
        content.addView(userAgent, matchWrap())
        content.addView(label("Tags (pisahkan dengan koma; opsional)"))
        tags = EditText(this).apply { hint = "phishing, malware"; setSingleLine(true); setBackgroundColor(-1) }
        content.addView(tags, matchWrap())
        content.addView(label("Access"))
        access = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("public", "restricted", "private"))
        }
        content.addView(access, matchWrap())
        addAction(content, "Scan URL (Submit)") { submitUrl() }
        addAction(content, "Cek reputasi URL") { reputation() }
        addAction(content, "Cari laporan") { search() }

        content.addView(label("Queue ID"))
        queueId = EditText(this).apply { hint = "ID antrean hasil submit"; setSingleLine(true); setBackgroundColor(-1) }
        content.addView(queueId, matchWrap())
        addAction(content, "Periksa status scan") { queueStatus() }

        content.addView(label("Report ID"))
        reportId = EditText(this).apply { hint = "UUID report"; setSingleLine(true); setBackgroundColor(-1) }
        content.addView(reportId, matchWrap())
        addAction(content, "Ambil report JSON") { report() }
        addAction(content, "Buka report di situs URLQuery") {
            val id = reportId.text.toString().trim()
            if (!isUuid(id)) show("Masukkan Report ID berupa UUID yang valid") else try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://urlquery.net/report/${Uri.encode(id)}")))
            } catch (_: Exception) { show("Tidak ada aplikasi browser yang dapat membuka tautan") }
        }

        status = TextView(this).apply {
            text = "Siap. Masukkan API key untuk mulai."; textSize = 13f
            setTextColor(0xFF475467.toInt()); setPadding(0, dp(14), 0, dp(8))
        }
        content.addView(status)
        content.addView(label("Hasil"))
        output = TextView(this).apply {
            text = "Belum ada hasil"; textSize = 13f; typeface = Typeface.MONOSPACE
            setTextColor(0xFF101828.toInt()); setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(0xFFFFFFFF.toInt()); setTextIsSelectable(true)
        }
        content.addView(output, matchWrap())
        val foot = TextView(this).apply {
            text = "Client tidak berafiliasi dengan urlquery.net. Pemindaian dikirim ke layanan URLQuery sesuai API key akun Anda."
            textSize = 11f; setTextColor(0xFF667085.toInt()); setPadding(0, dp(16), 0, 0)
        }
        content.addView(foot)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun addAction(parent: LinearLayout, text: String, action: () -> Unit) {
        val b = button(text, action)
        actionButtons.add(b)
        parent.addView(b, matchWrap())
    }

    private fun label(value: String) = TextView(this).apply {
        text = value; textSize = 14f; typeface = Typeface.DEFAULT_BOLD
        setTextColor(0xFF344054.toInt()); setPadding(0, dp(14), 0, dp(6))
    }

    private fun button(textValue: String, action: () -> Unit) = Button(this).apply {
        text = textValue; isAllCaps = false; setOnClickListener { action() }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun runApi(label: String, path: String, method: String = "GET", body: String? = null) {
        val key = apiKey.text.toString().trim()
        if (key.isBlank()) { show("Masukkan API key terlebih dahulu"); return }
        if (!busy.compareAndSet(false, true)) { show("Permintaan sebelumnya masih berjalan"); return }
        setBusy(true)
        status.text = "$label sedang diproses…"
        output.text = "Menunggu respons…"
        executor.execute {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(apiBase + path).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 20000
                    readTimeout = 45000
                    instanceFollowRedirects = false
                    setRequestProperty("x-apikey", key)
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "ALMA-URL-Scanner/1.0 (Android)")
                    if (body != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    }
                }
                activeConnection = conn
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val response = stream?.use { readLimited(it, MAX_RESPONSE_BYTES) } ?: "(Respons kosong)"
                val parsed = try { JSONObject(response) } catch (_: Exception) { null }
                val foundQueue = parsed?.let { findString(it, setOf("queue_id", "queueid", "queueId")) }
                val foundReport = parsed?.let { findString(it, setOf("report_id", "reportid", "reportId")) }
                runOnUiThread {
                    if (!foundQueue.isNullOrBlank()) queueId.setText(foundQueue)
                    if (!foundReport.isNullOrBlank()) reportId.setText(foundReport)
                    status.text = "$label selesai — HTTP $code"
                    output.text = pretty(response)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "$label gagal: ${e.message ?: e.javaClass.simpleName}"
                    output.text = "Periksa koneksi internet, API key, dan izin akun URLQuery."
                }
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
                activeConnection = null
                busy.set(false)
                runOnUiThread { setBusy(false) }
            }
        }
    }

    private fun readLimited(stream: java.io.InputStream, maxBytes: Int): String {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) throw IllegalStateException("Respons API melebihi batas ${maxBytes / 1024} KB")
            out.write(buffer, 0, count)
        }
        return out.toString("UTF-8")
    }

    private fun findString(value: Any?, keys: Set<String>): String? {
        when (value) {
            is JSONObject -> {
                val iterator = value.keys()
                while (iterator.hasNext()) {
                    val key = iterator.next()
                    val item = value.opt(key)
                    if (key in keys && item is String && item.isNotBlank()) return item
                    val nested = findString(item, keys)
                    if (nested != null) return nested
                }
            }
            is JSONArray -> for (i in 0 until value.length()) {
                val nested = findString(value.opt(i), keys)
                if (nested != null) return nested
            }
        }
        return null
    }

    private fun submitUrl() {
        val value = target.text.toString().trim()
        if (!isHttpUrl(value)) { show("Masukkan URL lengkap yang valid dengan http:// atau https://"); return }
        val tagList = tags.text.toString().split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val invalid = tagList.firstOrNull { !it.matches(Regex("^[a-zA-Z0-9_]+$")) }
        if (invalid != null) { show("Tag '$invalid' tidak valid. Gunakan huruf, angka, dan underscore."); return }
        val ua = userAgent.text.toString().trim()
        if (ua.isBlank()) { show("User-Agent tidak boleh kosong"); return }
        val json = JSONObject().put("url", value).put("tags", JSONArray(tagList))
            .put("meta", JSONObject()).put("useragent", ua)
            .put("referer", "").put("exit_node", "").put("access", access.selectedItem.toString())
        runApi("Submit URL", "/public/v1/submit/url", "POST", json.toString())
    }

    private fun reputation() {
        val value = target.text.toString().trim()
        if (value.isBlank()) { show("Masukkan URL atau domain"); return }
        runApi("Reputation", "/public/v1/reputation/check/?query=${enc(value)}")
    }

    private fun search() {
        val value = target.text.toString().trim()
        if (value.isBlank()) { show("Masukkan kata kunci pencarian"); return }
        runApi("Search", "/public/v1/search/reports/?query=${enc(value)}&limit=20&offset=0")
    }

    private fun queueStatus() {
        val value = queueId.text.toString().trim()
        if (!isUuid(value)) { show("Queue ID harus berupa UUID yang valid"); return }
        runApi("Queue status", "/public/v1/submit/status/${enc(value)}")
    }

    private fun report() {
        val value = reportId.text.toString().trim()
        if (!isUuid(value)) { show("Report ID harus berupa UUID yang valid"); return }
        runApi("Report", "/public/v1/report/${enc(value)}")
    }

    private fun isHttpUrl(value: String): Boolean = try {
        val uri = URI(value)
        (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) && !uri.host.isNullOrBlank()
    } catch (_: Exception) { false }

    private fun isUuid(value: String): Boolean = value.matches(
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
    )

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun pretty(raw: String): String = try { JSONObject(raw).toString(2) } catch (_: Exception) {
        try { JSONArray(raw).toString(2) } catch (_: Exception) { raw }
    }
    private fun show(message: String) { status.text = message }
    private fun setBusy(value: Boolean) { actionButtons.forEach { it.isEnabled = !value } }

    override fun onDestroy() {
        activeConnection?.disconnect()
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object { private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024 }
}

private class SecretStore(private val activity: Activity) {
    private val prefs = activity.getSharedPreferences("secure_settings", Activity.MODE_PRIVATE)
    private val alias = "alma_url_scanner_key"

    fun write(value: String) {
        val key = getKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val payload = Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
        if (!prefs.edit().putString("api_key", payload).commit()) {
            throw IllegalStateException("SharedPreferences gagal menyimpan data")
        }
    }

    fun read(): String? {
        val raw = prefs.getString("api_key", null) ?: return null
        val all = Base64.decode(raw, Base64.NO_WRAP)
        if (all.size <= 12) throw IllegalStateException("Data API key tersimpan tidak lengkap")
        val iv = all.copyOfRange(0, 12)
        val encrypted = all.copyOfRange(12, all.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    fun delete() {
        if (!prefs.edit().remove("api_key").commit()) throw IllegalStateException("Gagal menghapus data API key")
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (store.containsAlias(alias)) store.deleteEntry(alias)
    }

    private fun getKey(): SecretKey {
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }
}
