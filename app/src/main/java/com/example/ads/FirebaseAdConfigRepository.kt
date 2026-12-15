package com.example.ads

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Loads live AdMob, Meta Audience Network, and Unity Ads unit IDs from
 * Firebase Realtime Database node `/ad_config` and caches synced payloads
 * locally for offline resilience. No ad unit IDs are hardcoded in the client.
 */
class FirebaseAdConfigRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadCachedConfig())
    val config: StateFlow<AdRemoteConfig> = _config.asStateFlow()

    private val _syncStatus = MutableStateFlow(
        if (_config.value.loadedFromFirebase) "Loaded cached RTDB ad config (syncing live...)"
        else "Syncing ad units from Firebase RTDB (/$RTDB_AD_CONFIG_NODE)..."
    )
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private var rtdbRef: DatabaseReference? = null
    private var listener: ValueEventListener? = null

    fun startListening() {
        if (listener != null) return
        val dbUrl = resolveDatabaseUrl()
        if (dbUrl.isNullOrBlank()) {
            _syncStatus.value = "Firebase database URL unavailable"
            return
        }

        runCatching {
            val db = FirebaseDatabase.getInstance(dbUrl)
            runCatching { db.setPersistenceEnabled(true) }
            val ref = db.getReference(RTDB_AD_CONFIG_NODE)
            val valueListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val raw = snapshot.value
                    if (raw is Map<*, *>) {
                        val parsed = AdRemoteConfig.fromMap(raw)
                        _config.value = parsed
                        saveCachedConfig(parsed)
                        _syncStatus.value = "Synced live from Firebase RTDB (/$RTDB_AD_CONFIG_NODE)"
                    } else {
                        _syncStatus.value = "RTDB /$RTDB_AD_CONFIG_NODE is empty — import firebase-ad-config.json in Firebase Console"
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w(TAG, "RTDB ad_config listener cancelled: ${error.message}")
                    _syncStatus.value = "RTDB sync error (${error.message.take(40)})"
                }
            }
            ref.addValueEventListener(valueListener)
            rtdbRef = ref
            listener = valueListener
        }.onFailure { err ->
            Log.w(TAG, "Failed to attach Firebase RTDB listener: ${err.message}")
            _syncStatus.value = "RTDB unavailable (${err.message?.take(40) ?: "offline"})"
        }
    }

    fun refreshOnce() {
        val ref = rtdbRef ?: run {
            startListening()
            return
        }
        ref.get().addOnSuccessListener { snapshot ->
            val raw = snapshot.value
            if (raw is Map<*, *>) {
                val parsed = AdRemoteConfig.fromMap(raw)
                _config.value = parsed
                saveCachedConfig(parsed)
                _syncStatus.value = "Synced live from Firebase RTDB (/$RTDB_AD_CONFIG_NODE)"
            } else {
                _syncStatus.value = "RTDB /$RTDB_AD_CONFIG_NODE is empty — import firebase-ad-config.json in Firebase Console"
            }
        }.addOnFailureListener { err ->
            Log.w(TAG, "Manual RTDB refresh failed: ${err.message}")
        }
    }

    fun stopListening() {
        val activeListener = listener ?: return
        rtdbRef?.removeEventListener(activeListener)
        listener = null
        rtdbRef = null
    }

    private fun resolveDatabaseUrl(): String? {
        return runCatching {
            val app = FirebaseApp.getInstance()
            val explicitUrl = app.options.databaseUrl
            if (!explicitUrl.isNullOrBlank()) {
                explicitUrl
            } else {
                val projectId = app.options.projectId
                if (!projectId.isNullOrBlank()) {
                    "https://$projectId-default-rtdb.firebaseio.com"
                } else null
            }
        }.getOrNull()
    }

    private fun loadCachedConfig(): AdRemoteConfig {
        val raw = prefs.getString(KEY_CACHED_JSON, null) ?: return AdRemoteConfig()
        return AdRemoteConfig.fromJsonString(raw)
    }

    private fun saveCachedConfig(cfg: AdRemoteConfig) {
        prefs.edit().putString(KEY_CACHED_JSON, cfg.toJsonString()).apply()
    }

    companion object {
        private const val TAG = "FirebaseAdConfigRepo"
        private const val PREFS_NAME = "ad_remote_config_cache"
        private const val KEY_CACHED_JSON = "ad_config_json_v1"
        const val RTDB_AD_CONFIG_NODE = "ad_config"
    }
}
