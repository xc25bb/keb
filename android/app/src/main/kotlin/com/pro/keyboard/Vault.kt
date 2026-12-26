package com.pro.keyboard

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

// خزنة الحافظة: النصوص مشفرة بمفتاح مشتق من الرمز، ولا يمكن فتحها بدونه
object Vault {
    private var key: SecretKeySpec? = null
    private val items = mutableListOf<String>()
    private var failures = 0
    private var blockedUntil = 0L

    private fun prefs(context: Context) = context.getSharedPreferences("kb_vault", Context.MODE_PRIVATE)

    fun exists(context: Context) = prefs(context).contains("blob")
    fun isUnlocked() = key != null
    fun items(): List<String> = items.toList()

    fun lock() {
        key = null
        items.clear()
    }

    private fun derive(pin: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
        val bytes = factory.generateSecret(PBEKeySpec(pin.toCharArray(), salt, 20000, 256)).encoded
        return SecretKeySpec(bytes, "AES")
    }

    fun create(context: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs(context).edit().putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP)).apply()
        key = derive(pin, salt)
        items.clear()
        save(context)
    }

    private fun save(context: Context) {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key!!, GCMParameterSpec(128, iv))
        val data = cipher.doFinal(JSONArray(items).toString().toByteArray())
        prefs(context).edit().putString("blob", Base64.encodeToString(iv + data, Base64.NO_WRAP)).apply()
    }

    fun message(): String {
        val wait = (blockedUntil - System.currentTimeMillis()) / 1000
        return if (wait > 0) "محاولات كثيرة، حاول بعد $wait ثانية" else "رمز غير صحيح"
    }

    fun unlock(context: Context, pin: String): Boolean {
        if (System.currentTimeMillis() < blockedUntil) return false
        return try {
            val salt = Base64.decode(prefs(context).getString("salt", "")!!, Base64.NO_WRAP)
            val blob = Base64.decode(prefs(context).getString("blob", "")!!, Base64.NO_WRAP)
            val candidate = derive(pin, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, candidate, GCMParameterSpec(128, blob.copyOfRange(0, 12)))
            val array = JSONArray(String(cipher.doFinal(blob, 12, blob.size - 12)))
            items.clear()
            (0 until array.length()).forEach { items.add(array.getString(it)) }
            key = candidate
            failures = 0
            true
        } catch (e: Exception) {
            failures++
            if (failures >= 5) {
                blockedUntil = System.currentTimeMillis() + 60_000
                failures = 0
            }
            false
        }
    }

    fun add(context: Context, text: String) {
        if (key == null || text.isBlank() || text in items) return
        items.add(0, text)
        save(context)
    }

    fun remove(context: Context, text: String) {
        if (key == null) return
        items.remove(text)
        save(context)
    }

    // نسيان الرمز: لا يمكن استرجاع المحتوى، لذلك نحذف الخزنة كلها
    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
        lock()
    }
}
