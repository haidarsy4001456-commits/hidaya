package com.hidaya.app.data.backup

import com.hidaya.app.data.local.AthkarDao
import com.hidaya.app.data.local.ReminderDao
import com.hidaya.app.data.local.TasbihLogDao
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    private val athkarDao: AthkarDao,
    private val logDao: TasbihLogDao,
    private val reminderDao: ReminderDao,
    private val preferencesDataStore: PreferencesDataStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun exportJson(): String = withContext(ioDispatcher) {
        val athkar = athkarDao.getAll()
        val logs = logDao.getAll()
        val reminders = reminderDao.getAll()
        val prefs = preferencesDataStore.preferencesFlow.first()

        val checksum = BackupValidator.computeChecksum(
            athkar.size,
            logs.size,
            reminders.size,
            logs.sumOf { it.count },
            prefs.counterDisplayMode,
            prefs.beadMaterial
        )

        JSONObject().apply {
            put("schemaVersion", 2)
            put("appId", "com.hidaya.app")
            put("exportedAt", Instant.now().toString())
            put("checksum", checksum)
            put("athkar", JSONArray().apply {
                athkar.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("text", d.text)
                        put("virtue", d.virtue)
                        put("source", d.source)
                        put("grade", d.grade)
                        put("category", d.category.name.lowercase())
                        put("targetCount", d.targetCount)
                        put("isFavorite", d.isFavorite)
                        put("isCustom", d.isCustom)
                        put("sortOrder", d.sortOrder)
                        put("createdAt", d.createdAt)
                    })
                }
            })
            put("logs", JSONArray().apply {
                logs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("dhikrId", l.dhikrId)
                        put("dateKey", l.dateKey)
                        put("count", l.count)
                        put("completedCycles", l.completedCycles)
                        put("updatedAt", l.updatedAt)
                    })
                }
            })
            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("spokenText", r.spokenText)
                        put("timeHHMM", r.timeHHMM)
                        put("daysOfWeek", JSONArray(r.daysOfWeek))
                        put("enabled", r.enabled)
                        put("alertMode", r.alertMode.name.lowercase())
                        put("createdAt", r.createdAt)
                    })
                }
            })
            put("preferences", JSONObject().apply {
                put("themeMode", prefs.themeMode.name.lowercase())
                put("counterDisplayMode", prefs.counterDisplayMode.name.lowercase())
                put("beadMaterial", prefs.beadMaterial.name.lowercase())
                put("activeDhikrId", prefs.activeDhikrId)
                put("sessionCount", prefs.sessionCount)
                put("volumeKeysEnabled", prefs.volumeKeysEnabled)
                put("hapticEnabled", prefs.hapticEnabled)
                put("hapticStrength", prefs.hapticStrength.name.lowercase())
                put("soundEnabled", prefs.soundEnabled)
                put("autoAdvanceWird", prefs.autoAdvanceWird)
                put("ringFinish", prefs.ringFinish.name.lowercase())
                put("dailyDhikrGoal", prefs.dailyDhikrGoal)
                put("dailySalawatGoal", prefs.dailySalawatGoal)
                put("salawatReminderEnabled", prefs.salawatSchedule.enabled)
                put("salawatIntervalMinutes", prefs.salawatSchedule.intervalMinutes)
                put("salawatSchedule", JSONObject().apply {
                    put("enabled", prefs.salawatSchedule.enabled)
                    put("mode", prefs.salawatSchedule.mode.name.lowercase())
                    put("intervalMinutes", prefs.salawatSchedule.intervalMinutes)
                    put("fixedTimes", JSONArray(prefs.salawatSchedule.fixedTimes))
                    put("randomMinMinutes", prefs.salawatSchedule.randomMinMinutes)
                    put("randomMaxMinutes", prefs.salawatSchedule.randomMaxMinutes)
                    put("customAudioName", prefs.salawatSchedule.customAudioName)
                    put("customAudioUri", prefs.salawatSchedule.customAudioUri)
                    put("respectSilentMode", prefs.salawatSchedule.respectSilentMode)
                })
                put("quietHours", JSONObject().apply {
                    put("enabled", prefs.quietHours.enabled)
                    put("startHHMM", prefs.quietHours.startHHMM)
                    put("endHHMM", prefs.quietHours.endHHMM)
                })
            })
        }.toString(2)
    }

    suspend fun importBackup(payload: BackupPayloadV2, replaceAll: Boolean) = withContext(ioDispatcher) {
        if (replaceAll) {
            athkarDao.clearAll()
            logDao.clearAll()
            reminderDao.clearAll()
            athkarDao.upsertAll(payload.athkar)
            logDao.upsertAll(payload.logs)
            reminderDao.upsertAll(payload.reminders)
            preferencesDataStore.update { payload.preferences }
        } else {
            val currentAthkar = athkarDao.getAll().associateBy { it.id }.toMutableMap()
            payload.athkar.forEach { incoming ->
                val existing = currentAthkar[incoming.id]
                if (existing == null) currentAthkar[incoming.id] = incoming
                else if (incoming.isFavorite) currentAthkar[incoming.id] = existing.copy(isFavorite = true)
            }
            athkarDao.upsertAll(currentAthkar.values.toList())

            val currentLogs = logDao.getAll().associateBy { it.id }.toMutableMap()
            payload.logs.forEach { incoming ->
                val existing = currentLogs[incoming.id]
                if (existing == null || incoming.count > existing.count) {
                    currentLogs[incoming.id] = incoming
                }
            }
            logDao.upsertAll(currentLogs.values.toList())

            val currentRem = reminderDao.getAll().associateBy { it.id }.toMutableMap()
            payload.reminders.forEach { incoming ->
                if (!currentRem.containsKey(incoming.id)) currentRem[incoming.id] = incoming
            }
            reminderDao.upsertAll(currentRem.values.toList())
        }
    }
}
