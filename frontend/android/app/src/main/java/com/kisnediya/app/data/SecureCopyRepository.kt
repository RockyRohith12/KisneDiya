package com.kisnediya.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.kisnediya.app.domain.CopyRecord
import com.kisnediya.app.domain.IdField
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The copy log, encrypted and tamper-evident. See docs/SECURITY.md.
 *
 * 1. Encrypted: the whole file is AES-256-GCM. The key is made inside the phone's
 *    secure hardware (Android Keystore) and can never be copied out of it.
 * 2. Tamper-evident: every entry is sealed with an HMAC that also covers the previous
 *    entry's seal, so changing, removing or reordering any old entry breaks the chain.
 *    The HMAC key also lives in the Keystore.
 * 3. Deleting one copy keeps a sealed "deleted" entry, so the chain stays whole and
 *    shows that a deletion happened. The personal details of that copy are removed.
 *    "Delete everything" destroys the file and both keys.
 */
class SecureCopyRepository(context: Context) : CopyRepository {
    private val file = File(context.filesDir, "copylog.bin")
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val state = MutableStateFlow<List<CopyRecord>>(emptyList())
    private val check = MutableStateFlow(LogIntegrity(true, 0, "Checking the log..."))
    private var entries = mutableListOf<JSONObject>()
    private var loaded = false

    override val copies: StateFlow<List<CopyRecord>> = state
    override val integrity: StateFlow<LogIntegrity> = check

    init { scope.launch { mutex.withLock { load() } } }

    // ------------------------------------------------------------ public actions
    override suspend fun add(copy: CopyRecord) = io {
        if (!loaded) load()
        val fields = fieldsOf(copy)
        append(entry("add", copy.code, System.currentTimeMillis(), hash(canonical(fields)), fields))
        save(); publish(); verify()
    }

    override suspend fun delete(code: String) = io {
        if (!loaded) load()
        entries.lastOrNull { it.getString("kind") == "add" && it.getString("code") == code }?.remove("fields")
        append(entry("delete", code, System.currentTimeMillis(), "", null))
        save(); publish(); verify()
    }

    override suspend fun deleteAll() = io {
        file.delete()
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.run {
            deleteEntry(AES_ALIAS); deleteEntry(MAC_ALIAS)
        }
        entries = mutableListOf()
        publish()
        check.value = LogIntegrity(true, 0, "Log and keys destroyed. A new log starts with your next copy.")
    }

    suspend fun recheck() = io { load() }

    /**
     * DEMO ONLY: changes who the newest copy was given to, without updating its seal.
     * This is what someone who got around the encryption could do. The check must catch it.
     */
    suspend fun simulateTampering(): Boolean = io {
        val target = entries.lastOrNull { it.getString("kind") == "add" && it.has("fields") } ?: return@io false
        target.getJSONObject("fields").put("recipient", "Someone else")
        save()
        load()
        true
    }

    // ------------------------------------------------------------ loading and checking
    private fun load() {
        loaded = true
        if (!file.exists()) {
            entries = mutableListOf(); publish()
            check.value = LogIntegrity(true, 0, "Empty log. Every copy you make will be sealed into it.")
            return
        }
        val json = try {
            decrypt(file.readBytes())
        } catch (e: Exception) {
            entries = mutableListOf(); publish()
            check.value = LogIntegrity(false, 0,
                "The log can't be opened. It was changed outside the app, or its key was destroyed.")
            return
        }
        val list = JSONArray(json)
        entries = MutableList(list.length()) { list.getJSONObject(it) }
        publish()
        verify()
    }

    /** Re-computes every seal, oldest first. The first broken link is reported. */
    private fun verify() {
        var prev = START
        entries.forEachIndexed { i, e ->
            val code = e.getString("code")
            if (seal(prev, e) != e.getString("mac")) {
                check.value = LogIntegrity(false, i + 1, "Entry ${i + 1} (code $code) was changed or moved after it was sealed.")
                return
            }
            if (e.has("fields") && hash(canonical(e.getJSONObject("fields"))) != e.getString("fieldsHash")) {
                check.value = LogIntegrity(false, i + 1, "The details of copy $code were changed after it was sealed.")
                return
            }
            prev = e.getString("mac")
        }
        val adds = entries.count { it.getString("kind") == "add" }
        val deletes = entries.size - adds
        check.value = LogIntegrity(true, entries.size,
            "All ${entries.size} entries verified: $adds copies made, $deletes deleted. Nothing changed.")
    }

    private fun publish() {
        val deleted = entries.filter { it.getString("kind") == "delete" }.map { it.getString("code") }.toSet()
        state.value = entries
            .filter { it.getString("kind") == "add" && it.has("fields") && it.getString("code") !in deleted }
            .map { toRecord(it.getString("code"), it.getJSONObject("fields")) }
    }

    // ------------------------------------------------------------ entries and seals
    private fun append(e: JSONObject) { entries.add(e) }

    private fun entry(kind: String, code: String, at: Long, fieldsHash: String, fields: JSONObject?): JSONObject {
        val prev = entries.lastOrNull()?.getString("mac") ?: START
        val e = JSONObject().put("kind", kind).put("code", code).put("at", at).put("fieldsHash", fieldsHash)
        if (fields != null) e.put("fields", fields)
        return e.put("mac", seal(prev, e))
    }

    private fun seal(prev: String, e: JSONObject): String {
        val text = listOf(prev, e.getString("kind"), e.getString("code"), e.getLong("at").toString(), e.getString("fieldsHash"))
            .joinToString("|")
        val mac = Mac.getInstance("HmacSHA256").apply { init(macKey()) }
        return mac.doFinal(text.toByteArray()).hex()
    }

    private fun fieldsOf(c: CopyRecord) = JSONObject()
        .put("recipient", c.recipient).put("purpose", c.purpose).put("date", c.date.toString())
        .put("docType", c.docType).put("hidden", JSONArray(c.hidden.map { it.name }.sorted()))

    /** Fixed order and format, so the same details always give the same fingerprint. */
    private fun canonical(f: JSONObject): String {
        val hidden = f.getJSONArray("hidden").let { a -> List(a.length()) { a.getString(it) } }.sorted()
        return listOf(f.getString("recipient"), f.getString("purpose"), f.getString("date"),
            f.optString("docType"), hidden.joinToString(",")).joinToString("\n")
    }

    private fun toRecord(code: String, f: JSONObject): CopyRecord {
        val hidden = f.getJSONArray("hidden").let { a -> List(a.length()) { a.getString(it) } }
            .mapNotNull { name -> IdField.entries.find { it.name == name } }.toSet()
        return CopyRecord(code, f.getString("recipient"), f.getString("purpose"),
            LocalDate.parse(f.getString("date")), hidden, f.optString("docType", "ID"))
    }

    // ------------------------------------------------------------ encryption
    private fun save() {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeBytes(encrypt(JSONArray(entries).toString()))
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    private fun encrypt(text: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, aesKey()) }
        return cipher.iv + cipher.doFinal(text.toByteArray())
    }

    private fun decrypt(data: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, aesKey(), GCMParameterSpec(128, data, 0, 12))
        return String(cipher.doFinal(data, 12, data.size - 12))
    }

    private fun keyStore() = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private fun aesKey(): SecretKey = (keyStore().getKey(AES_ALIAS, null) as SecretKey?)
        ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(KeyGenParameterSpec.Builder(AES_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
        }.generateKey()

    private fun macKey(): SecretKey = (keyStore().getKey(MAC_ALIAS, null) as SecretKey?)
        ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KEYSTORE).apply {
            init(KeyGenParameterSpec.Builder(MAC_ALIAS, KeyProperties.PURPOSE_SIGN).build())
        }.generateKey()

    private fun hash(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).hex()
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { mutex.withLock { block() } }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val AES_ALIAS = "kisnediya_log_aes"
        const val MAC_ALIAS = "kisnediya_log_mac"
        const val START = "KISNEDIYA-LOG-START"
    }
}
