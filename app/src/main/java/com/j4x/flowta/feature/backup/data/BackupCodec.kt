package com.j4x.flowta.feature.backup.data

import com.j4x.flowta.core.domain.model.CurrencyCode
import com.j4x.flowta.feature.backup.domain.BackupError
import com.j4x.flowta.feature.backup.domain.BackupPreferences
import com.j4x.flowta.feature.backup.domain.BackupSummary
import com.j4x.flowta.feature.backup.domain.OpenedBackup
import com.j4x.flowta.feature.settings.domain.model.AppTheme
import org.json.JSONException
import org.json.JSONObject
import java.security.GeneralSecurityException
import java.util.Base64

data class BackupContent(
    val createdAt: Long,
    override val preferences: BackupPreferences,
    val tables: BackupTables
) : OpenedBackup {
    override val summary
        get() = BackupSummary(
            createdAt    = createdAt,
            accounts     = tables.accounts.size,
            transactions = tables.transactions.size,
            transfers    = tables.transfers.size,
            goals        = tables.goals.size,
            debts        = tables.debts.size
        )
}

/**
 * The backup file: a JSON document with the format name, its version and the content. With a
 * password the whole content travels encrypted and only the encryption parameters stay readable.
 *
 * Raise [VERSION] when older app versions could not read the file, and keep reading previous ones.
 */
object BackupCodec {
    const val VERSION = 1
    private const val FORMAT = "flowta-backup"

    fun encode(content: BackupContent, password: String?): ByteArray {
        val body = JSONObject()
            .put("createdAt", content.createdAt)
            .put("preferences", content.preferences.toJson())
            .put("tables", content.tables.toJson())
        val file = JSONObject().put("format", FORMAT).put("version", VERSION)
        if (password == null) {
            file.put("content", body)
        } else {
            file.put("encrypted", BackupCrypto.encrypt(body.toString().toByteArray(), password).toJson())
        }
        return file.toString().toByteArray()
    }

    /** Throws a [BackupError] when the file cannot be used. */
    fun decode(bytes: ByteArray, password: String?): BackupContent =
        try {
            val file = JSONObject(String(bytes, Charsets.UTF_8))
            if (file.optString("format") != FORMAT) throw BackupError.InvalidFile()
            if (file.getInt("version") > VERSION) throw BackupError.NewerVersion()
            val body = file.optJSONObject("encrypted")?.let { decrypt(it, password) } ?: file.getJSONObject("content")
            BackupContent(
                createdAt   = body.getLong("createdAt"),
                preferences = preferences(body.getJSONObject("preferences")),
                tables      = BackupTables.fromJson(body.getJSONObject("tables"))
            )
        } catch (e: JSONException) {
            throw BackupError.InvalidFile().apply { initCause(e) }
        }

    private fun decrypt(json: JSONObject, password: String?): JSONObject {
        val encrypted = try {
            EncryptedBytes(
                iterations = json.getInt("iterations"),
                salt       = json.bytes("salt"),
                iv         = json.bytes("iv"),
                data       = json.bytes("data")
            )
        } catch (e: IllegalArgumentException) { // not Base64
            throw BackupError.InvalidFile().apply { initCause(e) }
        }
        if (encrypted.iterations !in BackupCrypto.ACCEPTED_ITERATIONS || encrypted.salt.isEmpty() || encrypted.iv.isEmpty()) {
            throw BackupError.InvalidFile()
        }
        if (password.isNullOrEmpty()) throw BackupError.PasswordRequired()
        val plain = try {
            BackupCrypto.decrypt(encrypted, password)
        } catch (e: GeneralSecurityException) {
            throw BackupError.WrongPassword().apply { initCause(e) }
        }
        return JSONObject(String(plain, Charsets.UTF_8))
    }

    private fun EncryptedBytes.toJson() = JSONObject()
        .put("iterations", iterations)
        .put("salt", Base64.getEncoder().encodeToString(salt))
        .put("iv", Base64.getEncoder().encodeToString(iv))
        .put("data", Base64.getEncoder().encodeToString(data))

    private fun JSONObject.bytes(name: String): ByteArray = Base64.getDecoder().decode(getString(name))

    private fun BackupPreferences.toJson() = JSONObject()
        .put("theme", theme)
        .put("currency", currencyCode)
        .put("language", language)
        .put("includeGoalsInCapital", includeGoalsInCapital)

    private fun preferences(json: JSONObject): BackupPreferences {
        val theme = json.getString("theme")
        val currency = json.getString("currency")
        if (AppTheme.entries.none { it.name == theme }) throw JSONException("Unknown theme: $theme")
        if (CurrencyCode.entries.none { it.displayCode == currency }) throw JSONException("Unknown currency: $currency")
        return BackupPreferences(theme, currency, json.getString("language"), json.getBoolean("includeGoalsInCapital"))
    }
}
