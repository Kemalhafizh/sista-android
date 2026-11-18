package com.sultanagung1.sista.core.feature

import android.content.Context
import android.os.Build
import android.util.Log
import com.sultanagung1.sista.core.network.ApiClient
import com.sultanagung1.sista.core.storage.SessionManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FeatureFlagManager(
    private val context: Context,
    private val apiClient: ApiClient,
    private val sessionManager: SessionManager
) {
    private val TAG = "FeatureFlagManager"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _flagsState = MutableStateFlow(FeatureFlagState())
    val flagsState: StateFlow<FeatureFlagState> = _flagsState.asStateFlow()

    init {
        fetchRemoteFlags()
    }

    fun isFeatureEnabled(key: FeatureFlagKey): Boolean {
        return _flagsState.value.flags[key.keyName] ?: key.defaultEnabled
    }

    fun setFeatureOverride(key: FeatureFlagKey, enabled: Boolean) {
        val updated = _flagsState.value.flags.toMutableMap()
        updated[key.keyName] = enabled
        _flagsState.value = FeatureFlagState(updated)
    }

    private fun currentBuildNumber(): Int {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                info.versionCode
            }
        } catch (_: Exception) {
            0
        }
    }

    fun fetchRemoteFlags() {
        scope.launch {
            try {
                val response = apiClient.mobileConfigApi.getConfig(
                    platform = "android",
                    build = currentBuildNumber()
                )
                val body = response.body()
                if (!response.isSuccessful || body == null || !body.success) {
                    Log.w(TAG, "Remote config unavailable (HTTP ${response.code()}), keeping defaults.")
                    return@launch
                }

                val resolved = resolveFlags(body.features.orEmpty())
                _flagsState.value = FeatureFlagState(resolved)
                Log.d(TAG, "Feature flags synced from mobile/config: ${resolved.size} flags.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to refresh remote feature flags: ${e.message}")
            }
        }
    }

    companion object {
        private val BACKEND_ALIASES = mapOf(
            FeatureFlagKey.CBT_EXAM_ENABLED to "cbt_exam_mode",
            FeatureFlagKey.SMART_GATE_BIOMETRICS_ENABLED to "biometric_login",
            FeatureFlagKey.TAHSIN_RECORDER_ENABLED to "tahfidz_quran",
            FeatureFlagKey.ONLINE_PAYMENT_VA_ENABLED to "spp_payment_gateway"
        )

        fun resolveFlags(remoteFeatures: Map<String, Boolean>): Map<String, Boolean> {
            return FeatureFlagKey.entries.associate { flag ->
                val remoteValue = remoteFeatures[flag.keyName]
                    ?: BACKEND_ALIASES[flag]?.let { remoteFeatures[it] }
                flag.keyName to (remoteValue ?: flag.defaultEnabled)
            }
        }
    }
}
