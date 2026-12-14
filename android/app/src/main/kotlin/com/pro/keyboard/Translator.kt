package com.pro.keyboard

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

// ترجمة عبر خدمة MyMemory المجانية (حد يومي تقريباً 5000 حرف بدون تسجيل)
object Translator {
    private val main = Handler(Looper.getMainLooper())

    fun translate(text: String, done: (String?) -> Unit) {
        val pair = if (text.any { it in '\u0600'..'\u06FF' }) "ar|en" else "en|ar"
        thread {
            var result: String? = null
            try {
                val address = "https://api.mymemory.translated.net/get?q=" +
                    URLEncoder.encode(text.take(220), "UTF-8") + "&langpair=" + URLEncoder.encode(pair, "UTF-8")
                val connection = URL(address).openConnection() as HttpURLConnection
                connection.connectTimeout = 6000
                connection.readTimeout = 6000
                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val value = json.getJSONObject("responseData").getString("translatedText")
                if (json.optInt("responseStatus") == 200 && !value.startsWith("MYMEMORY")) result = value
                connection.disconnect()
            } catch (e: Exception) {
                result = null
            }
            main.post { done(result) }
        }
    }
}
