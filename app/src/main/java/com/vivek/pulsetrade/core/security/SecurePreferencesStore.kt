package com.vivek.pulsetrade.core.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vivek.pulsetrade.core.common.AppResult
import com.vivek.pulsetrade.core.common.DispatcherProvider
import com.vivek.pulsetrade.core.config.PulseTradeConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsetrade_secure_vault")

@Singleton
class SecurePreferencesStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val cryptoManager: CryptoManager,
    private val config: PulseTradeConfig,
    private val dispatchers: DispatcherProvider,
) {
    val privacyMaskEnabled: Flow<Boolean> = context.vaultDataStore.data
        .map { prefs -> prefs[KEY_PRIVACY_MASK] ?: false }
        .flowOn(dispatchers.io)

    val biometricOrdersEnabled: Flow<Boolean> = context.vaultDataStore.data
        .map { prefs -> prefs[KEY_BIOMETRIC_ORDERS] ?: true }
        .flowOn(dispatchers.io)

    val encryptedCashUsd: Flow<Double> = context.vaultDataStore.data
        .map { prefs -> decodeCash(prefs[KEY_CASH_CIPHER]) }
        .flowOn(dispatchers.io)

    suspend fun setPrivacyMask(enabled: Boolean) {
        withContext(dispatchers.io) {
            context.vaultDataStore.edit { it[KEY_PRIVACY_MASK] = enabled }
        }
    }

    suspend fun setBiometricOrdersEnabled(enabled: Boolean) {
        withContext(dispatchers.io) {
            context.vaultDataStore.edit { it[KEY_BIOMETRIC_ORDERS] = enabled }
        }
    }

    suspend fun readCashBalance(): Double = withContext(dispatchers.io) {
        val prefs = context.vaultDataStore.data.first()
        decodeCash(prefs[KEY_CASH_CIPHER])
    }

    suspend fun writeCashBalance(amountUsd: Double): AppResult<Unit> = withContext(dispatchers.io) {
        when (val enc = cryptoManager.encrypt(amountUsd.toString())) {
            is AppResult.Success -> {
                context.vaultDataStore.edit { it[KEY_CASH_CIPHER] = enc.data }
                AppResult.Success(Unit)
            }
            is AppResult.Failure -> enc
        }
    }

    private fun decodeCash(cipherText: String?): Double {
        if (cipherText.isNullOrBlank()) return config.initialPaperCashUsd
        return when (val decrypted = cryptoManager.decrypt(cipherText)) {
            is AppResult.Success -> decrypted.data.toDoubleOrNull() ?: config.initialPaperCashUsd
            is AppResult.Failure -> config.initialPaperCashUsd
        }
    }

    private companion object {
        val KEY_CASH_CIPHER = stringPreferencesKey("cash_balance_aes_gcm")
        val KEY_PRIVACY_MASK = booleanPreferencesKey("privacy_mask_enabled")
        val KEY_BIOMETRIC_ORDERS = booleanPreferencesKey("biometric_orders_enabled")
    }
}
