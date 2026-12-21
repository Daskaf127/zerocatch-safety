package eu.zerocatch.safety.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import eu.zerocatch.safety.domain.PinHasher

class SecurePinStore(context: Context) {
    private val appContext = context.applicationContext
    @Volatile private var prefs: SharedPreferences = openStore(appContext)

    fun hasRealPin(): Boolean = read(KEY_REAL_HASH).isNotBlank()

    fun hasFakePin(): Boolean = read(KEY_FAKE_HASH).isNotBlank()

    fun setRealPin(pin: String) {
        val salt = PinHasher.newSalt()
        write {
            putString(KEY_REAL_SALT, salt)
            putString(KEY_REAL_HASH, PinHasher.hash(pin, salt))
        }
    }

    fun setFakePin(pin: String) {
        val salt = PinHasher.newSalt()
        write {
            putString(KEY_FAKE_SALT, salt)
            putString(KEY_FAKE_HASH, PinHasher.hash(pin, salt))
        }
    }

    fun clearFakePin() {
        write {
            remove(KEY_FAKE_SALT)
            remove(KEY_FAKE_HASH)
        }
    }

    fun matchesReal(pin: String): Boolean {
        val salt = read(KEY_REAL_SALT)
        val hash = read(KEY_REAL_HASH)
        if (salt.isBlank() || hash.isBlank()) return false
        return PinHasher.verify(pin, salt, hash)
    }

    fun matchesFake(pin: String): Boolean {
        val salt = read(KEY_FAKE_SALT)
        val hash = read(KEY_FAKE_HASH)
        if (salt.isBlank() || hash.isBlank()) return false
        return PinHasher.verify(pin, salt, hash)
    }

    fun check(pin: String): PinCheckResult {
        if (matchesReal(pin)) return PinCheckResult.REAL
        if (matchesFake(pin)) return PinCheckResult.FAKE
        return PinCheckResult.INVALID
    }

    private fun read(key: String): String {
        val first = runCatching { prefs.getString(key, null).orEmpty() }
        if (first.isSuccess) return first.getOrDefault("")
        Log.w(TAG, "PIN store read failed; recovering", first.exceptionOrNull())
        recoverStore()
        return runCatching { prefs.getString(key, null).orEmpty() }.getOrDefault("")
    }

    private fun write(block: SharedPreferences.Editor.() -> Unit) {
        if (commit(prefs, block)) return
        Log.w(TAG, "PIN store write failed; recovering")
        recoverStore()
        if (!commit(prefs, block)) {
            error("PIN store commit failed")
        }
    }

    private fun commit(store: SharedPreferences, block: SharedPreferences.Editor.() -> Unit): Boolean {
        return runCatching {
            val editor = store.edit()
            editor.block()
            editor.commit()
        }.onFailure { error ->
            Log.w(TAG, "PIN store commit threw", error)
        }.getOrDefault(false)
    }

    @Synchronized
    private fun recoverStore() {
        runCatching { appContext.deleteSharedPreferences(PREFS_NAME) }
        prefs = createEncrypted(appContext) ?: fallbackPrefs(appContext)
    }

    companion object {
        private const val TAG = "SecurePinStore"
        private const val PREFS_NAME = "zerocatch_secure_pins"
        private const val FALLBACK_PREFS = "zerocatch_pin_fallback"
        private const val KEY_REAL_SALT = "real_salt"
        private const val KEY_REAL_HASH = "real_hash"
        private const val KEY_FAKE_SALT = "fake_salt"
        private const val KEY_FAKE_HASH = "fake_hash"

        private fun openStore(context: Context): SharedPreferences {
            createEncrypted(context)?.let { return it }
            Log.w(TAG, "Encrypted PIN store failed; clearing and retrying")
            runCatching { context.deleteSharedPreferences(PREFS_NAME) }
            createEncrypted(context)?.let { return it }
            Log.w(TAG, "Encrypted PIN store unavailable; using hashed fallback store")
            return fallbackPrefs(context)
        }

        private fun createEncrypted(context: Context): SharedPreferences? {
            return runCatching {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            }.onFailure { error ->
                Log.w(TAG, "EncryptedSharedPreferences unavailable", error)
            }.getOrNull()
        }

        private fun fallbackPrefs(context: Context): SharedPreferences {
            return context.getSharedPreferences(FALLBACK_PREFS, Context.MODE_PRIVATE)
        }
    }
}
