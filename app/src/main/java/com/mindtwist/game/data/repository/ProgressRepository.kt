package com.mindtwist.game.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mindtwist.game.data.model.UserProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mind_twist_prefs")

interface ProgressRepository {
    val progressFlow: Flow<UserProgress>
    suspend fun getProgress(): UserProgress
    suspend fun setCurrentLevelId(levelId: Int)
    suspend fun markLevelSolved(levelId: Int, nextLevelId: Int?)
    suspend fun unlockHintTier(levelId: Int, targetTier: Int, cost: Int = 1): Boolean
    suspend fun skipLevel(levelId: Int, nextLevelId: Int?, cost: Int = 1): Boolean
    suspend fun addBulbs(amount: Int)
    suspend fun setSoundEnabled(enabled: Boolean)
    suspend fun setVibrationEnabled(enabled: Boolean)
    suspend fun setRemoveAds(enabled: Boolean)
    suspend fun resetProgress()
}

class DataStoreProgressRepository(private val context: Context) : ProgressRepository {

    private object Keys {
        val CURRENT_LEVEL_ID = intPreferencesKey("current_level_id")
        val HIGHEST_UNLOCKED_LEVEL_ID = intPreferencesKey("highest_unlocked_level_id")
        val BULBS = intPreferencesKey("bulbs")
        val SOLVED_LEVELS = stringPreferencesKey("solved_levels")
        val HINTS_USED = stringPreferencesKey("hints_used")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val REMOVE_ADS = booleanPreferencesKey("remove_ads")
    }

    override val progressFlow: Flow<UserProgress> = context.dataStore.data.map { prefs ->
        UserProgress(
            currentLevelId = prefs[Keys.CURRENT_LEVEL_ID] ?: 1,
            highestUnlockedLevelId = prefs[Keys.HIGHEST_UNLOCKED_LEVEL_ID] ?: 1,
            bulbs = prefs[Keys.BULBS] ?: UserProgress.INITIAL_BULBS,
            solvedLevelIds = parseIntSet(prefs[Keys.SOLVED_LEVELS]),
            hintsUsedByLevel = parseHintMap(prefs[Keys.HINTS_USED]),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            removeAds = prefs[Keys.REMOVE_ADS] ?: false
        )
    }

    override suspend fun getProgress(): UserProgress = progressFlow.first()

    override suspend fun setCurrentLevelId(levelId: Int) {
        val clamped = levelId.coerceAtLeast(1)
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENT_LEVEL_ID] = clamped
            val highest = prefs[Keys.HIGHEST_UNLOCKED_LEVEL_ID] ?: 1
            if (clamped > highest) {
                prefs[Keys.HIGHEST_UNLOCKED_LEVEL_ID] = clamped
            }
        }
    }

    override suspend fun markLevelSolved(levelId: Int, nextLevelId: Int?) {
        context.dataStore.edit { prefs ->
            val solved = parseIntSet(prefs[Keys.SOLVED_LEVELS]).toMutableSet()
            solved.add(levelId)
            prefs[Keys.SOLVED_LEVELS] = serializeIntSet(solved)

            val highest = prefs[Keys.HIGHEST_UNLOCKED_LEVEL_ID] ?: 1
            val unlockTarget = nextLevelId ?: levelId
            if (unlockTarget > highest) {
                prefs[Keys.HIGHEST_UNLOCKED_LEVEL_ID] = unlockTarget
            }
        }
    }

    override suspend fun unlockHintTier(levelId: Int, targetTier: Int, cost: Int): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val currentBulbs = prefs[Keys.BULBS] ?: UserProgress.INITIAL_BULBS
            val hints = parseHintMap(prefs[Keys.HINTS_USED]).toMutableMap()
            val existingTier = hints[levelId] ?: 0
            if (existingTier >= targetTier) {
                success = true
                return@edit
            }
            if (currentBulbs >= cost) {
                prefs[Keys.BULBS] = currentBulbs - cost
                hints[levelId] = targetTier
                prefs[Keys.HINTS_USED] = serializeHintMap(hints)
                success = true
            }
        }
        return success
    }

    override suspend fun skipLevel(levelId: Int, nextLevelId: Int?, cost: Int): Boolean {
        var success = false
        context.dataStore.edit { prefs ->
            val currentBulbs = prefs[Keys.BULBS] ?: UserProgress.INITIAL_BULBS
            if (currentBulbs >= cost) {
                prefs[Keys.BULBS] = currentBulbs - cost
                val highest = prefs[Keys.HIGHEST_UNLOCKED_LEVEL_ID] ?: 1
                val unlockTarget = nextLevelId ?: levelId
                if (unlockTarget > highest) {
                    prefs[Keys.HIGHEST_UNLOCKED_LEVEL_ID] = unlockTarget
                }
                if (nextLevelId != null) {
                    prefs[Keys.CURRENT_LEVEL_ID] = nextLevelId
                }
                success = true
            }
        }
        return success
    }

    override suspend fun addBulbs(amount: Int) {
        if (amount <= 0) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.BULBS] ?: UserProgress.INITIAL_BULBS
            prefs[Keys.BULBS] = current + amount
        }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    override suspend fun setRemoveAds(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMOVE_ADS] = enabled }
    }

    override suspend fun resetProgress() {
        context.dataStore.edit { it.clear() }
    }

    private fun parseIntSet(raw: String?): Set<Int> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }

    private fun serializeIntSet(values: Set<Int>): String =
        values.sorted().joinToString(",")

    private fun parseHintMap(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = parts[0].toIntOrNull()
                val tier = parts[1].toIntOrNull()
                if (id != null && tier != null) id to tier else null
            } else null
        }.toMap()
    }

    private fun serializeHintMap(map: Map<Int, Int>): String =
        map.entries.sortedBy { it.key }.joinToString(";") { "${it.key}:${it.value}" }
}
