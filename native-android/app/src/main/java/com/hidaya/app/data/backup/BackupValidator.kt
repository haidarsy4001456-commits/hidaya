package com.hidaya.app.data.backup

import com.hidaya.app.data.local.AthkarCategory
import com.hidaya.app.data.local.DhikrEntity
import com.hidaya.app.data.local.ReminderAlertMode
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.data.local.TasbihLogEntity
import com.hidaya.app.data.prefs.AppPreferences
import com.hidaya.app.data.prefs.AppThemeMode
import com.hidaya.app.data.prefs.BeadMaterial
import com.hidaya.app.data.prefs.CounterDisplayMode
import com.hidaya.app.data.prefs.HapticStrength
import com.hidaya.app.data.prefs.QuietHoursConfig
import com.hidaya.app.data.prefs.RingFinish
import com.hidaya.app.data.prefs.SalawatScheduleConfig
import com.hidaya.app.data.prefs.SalawatScheduleMode
import org.json.JSONArray
import org.json.JSONObject

object BackupValidator {
    private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")
    private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun computeChecksum(
        athkarCount: Int,
        logsCount: Int,
        remindersCount: Int,
        totalTasbih: Int,
        mode: CounterDisplayMode,
        material: BeadMaterial
    ): String {
        val input = "{\"a\":$athkarCount,\"l\":$logsCount,\"r\":$remindersCount,\"t\":$totalTasbih,\"m\":\"${mode.name.lowercase()}\",\"b\":\"${material.name.lowercase()}\"}"
        var hash = 0x811c9dc5.toInt()
        for (ch in input) {
            hash = hash xor ch.code
            hash *= 0x01000193
        }
        return "fnv1a-${Integer.toUnsignedString(hash, 16).padStart(8, '0')}"
    }

    fun validate(rawJson: String): BackupValidationResult {
        val root = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return BackupValidationResult(
                valid = false,
                errors = listOf("صيغة الملف غير صالحة (تعذر قراءة JSON).")
            )

        val errors = mutableListOf<String>()
        val version = root.optInt("schemaVersion", -1)
        val migratedFromV1 = version == 1
        if (version != 1 && version != 2) {
            errors.add("إصدار المخطط غير مدعوم ($version).")
        }

        val appId = root.optString("appId", "com.hidaya.app")
        if (appId != "com.hidaya.app") {
            errors.add("معرّف التطبيق غير متطابق ($appId).")
        }

        val athkar = parseAthkar(root.optJSONArray("athkar"), errors)
        val logs = parseLogs(root.optJSONArray("logs"), errors)
        val reminders = parseReminders(root.optJSONArray("reminders"), migratedFromV1, errors)
        val prefs = parsePrefs(root.optJSONObject("preferences"))

        val checksum = root.optString("checksum", "")
        if (version == 2 && checksum.isNotEmpty() && errors.isEmpty()) {
            val expected = computeChecksum(
                athkar.size,
                logs.size,
                reminders.size,
                logs.sumOf { it.count },
                prefs.counterDisplayMode,
                prefs.beadMaterial
            )
            if (checksum != expected) {
                errors.add("فشل التحقق من سلامة الملف (Checksum غير متطابق).")
            }
        }

        if (errors.isNotEmpty()) {
            return BackupValidationResult(valid = false, migratedFromV1 = migratedFromV1, errors = errors)
        }

        val finalChecksum = computeChecksum(
            athkar.size,
            logs.size,
            reminders.size,
            logs.sumOf { it.count },
            prefs.counterDisplayMode,
            prefs.beadMaterial
        )

        return BackupValidationResult(
            valid = true,
            migratedFromV1 = migratedFromV1,
            payload = BackupPayloadV2(
                schemaVersion = 2,
                appId = "com.hidaya.app",
                exportedAt = root.optString("exportedAt", ""),
                checksum = finalChecksum,
                athkar = athkar,
                logs = logs,
                reminders = reminders,
                preferences = prefs
            )
        )
    }

    private fun parseAthkar(arr: JSONArray?, errors: MutableList<String>): List<DhikrEntity> {
        if (arr == null) {
            errors.add("قائمة الأذكار مفقودة.")
            return emptyList()
        }
        val list = mutableListOf<DhikrEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val text = obj.optString("text").trim()
            val target = obj.optInt("targetCount", 0)
            if (id.isEmpty() || text.isEmpty() || target !in 1..10000) {
                errors.add("بيانات الذكر رقم ${i + 1} غير صالحة.")
                continue
            }
            val category = runCatching {
                AthkarCategory.valueOf(obj.optString("category", "GENERAL").uppercase())
            }.getOrDefault(AthkarCategory.GENERAL)
            list.add(
                DhikrEntity(
                    id = id,
                    text = text,
                    virtue = obj.optString("virtue").takeIf { it.isNotBlank() },
                    source = obj.optString("source").ifBlank { "ذكر مخصص" },
                    grade = obj.optString("grade").takeIf { it.isNotBlank() },
                    category = category,
                    targetCount = target,
                    isFavorite = obj.optBoolean("isFavorite", false),
                    isCustom = obj.optBoolean("isCustom", false),
                    sortOrder = obj.optInt("sortOrder", i + 1),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun parseLogs(arr: JSONArray?, errors: MutableList<String>): List<TasbihLogEntity> {
        if (arr == null) {
            errors.add("سجل التسبيحات مفقود.")
            return emptyList()
        }
        val list = mutableListOf<TasbihLogEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val dhikrId = obj.optString("dhikrId").trim()
            val dateKey = obj.optString("dateKey").trim()
            val count = obj.optInt("count", -1)
            if (id.isEmpty() || dhikrId.isEmpty() || !DATE_REGEX.matches(dateKey) || count !in 0..1_000_000) {
                errors.add("سجل التسبيح رقم ${i + 1} غير صالح.")
                continue
            }
            list.add(
                TasbihLogEntity(
                    id = id,
                    dhikrId = dhikrId,
                    dateKey = dateKey,
                    count = count,
                    completedCycles = obj.optInt("completedCycles", 0).coerceAtLeast(0),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun parseReminders(
        arr: JSONArray?,
        migratedFromV1: Boolean,
        errors: MutableList<String>
    ): List<ReminderEntity> {
        if (arr == null) {
            if (!migratedFromV1) errors.add("قائمة التذكيرات مفقودة.")
            return emptyList()
        }
        val list = mutableListOf<ReminderEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            val time = obj.optString("timeHHMM").trim()
            if (id.isEmpty() || title.isEmpty() || !TIME_REGEX.matches(time)) {
                errors.add("التذكير رقم ${i + 1} غير صالح.")
                continue
            }
            val daysArr = obj.optJSONArray("daysOfWeek")
            val days = buildList {
                if (daysArr != null) {
                    for (j in 0 until daysArr.length()) {
                        val d = daysArr.optInt(j, -1)
                        if (d in 0..6) add(d)
                    }
                }
            }.ifEmpty { (0..6).toList() }

            val mode = runCatching {
                ReminderAlertMode.valueOf(obj.optString("alertMode", "CHIME").uppercase())
            }.getOrDefault(ReminderAlertMode.CHIME)

            list.add(
                ReminderEntity(
                    id = id,
                    title = title,
                    spokenText = obj.optString("spokenText", title),
                    timeHHMM = time,
                    daysOfWeek = days.distinct().sorted(),
                    enabled = obj.optBoolean("enabled", true),
                    alertMode = mode,
                    lastTriggeredDateKey = obj.optString("lastTriggeredDateKey").takeIf { it.isNotBlank() },
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun parsePrefs(obj: JSONObject?): AppPreferences {
        if (obj == null) return AppPreferences()
        val qh = obj.optJSONObject("quietHours")
        val schedObj = obj.optJSONObject("salawatSchedule")
        val defaultSched = SalawatScheduleConfig()

        val salawatSchedule = if (schedObj != null) {
            val fixedArr = schedObj.optJSONArray("fixedTimes")
            val fixedList = buildList {
                if (fixedArr != null) {
                    for (i in 0 until fixedArr.length()) {
                        val t = fixedArr.optString(i).trim()
                        if (TIME_REGEX.matches(t)) add(t)
                    }
                }
            }.distinct().sorted().ifEmpty { defaultSched.fixedTimes }

            val rawInterval = schedObj.optInt("intervalMinutes", defaultSched.intervalMinutes)
            val safeInterval = if (rawInterval in SalawatScheduleConfig.ALLOWED_INTERVALS) rawInterval else 15
            val minRandom = schedObj.optInt("randomMinMinutes", defaultSched.randomMinMinutes).coerceIn(5, 180)
            val maxRandom = schedObj.optInt("randomMaxMinutes", defaultSched.randomMaxMinutes)
                .coerceIn(minRandom + 5, 240)
            val rawUri = schedObj.optString("customAudioUri").takeIf {
                it.startsWith("content://") || it.startsWith("file://")
            }

            SalawatScheduleConfig(
                enabled = schedObj.optBoolean("enabled", true),
                mode = runCatching {
                    SalawatScheduleMode.valueOf(schedObj.optString("mode", "INTERVAL").uppercase())
                }.getOrDefault(SalawatScheduleMode.INTERVAL),
                intervalMinutes = safeInterval,
                fixedTimes = fixedList,
                randomMinMinutes = minRandom,
                randomMaxMinutes = maxRandom,
                customAudioName = schedObj.optString("customAudioName").takeIf { it.isNotBlank() },
                customAudioUri = rawUri,
                respectSilentMode = schedObj.optBoolean("respectSilentMode", true)
            )
        } else {
            defaultSched.copy(
                enabled = obj.optBoolean("salawatReminderEnabled", true),
                intervalMinutes = obj.optInt("salawatIntervalMinutes", 15).let {
                    if (it in SalawatScheduleConfig.ALLOWED_INTERVALS) it else 15
                }
            )
        }

        return AppPreferences(
            themeMode = runCatching {
                AppThemeMode.valueOf(obj.optString("themeMode", "DARK_EMERALD").uppercase())
            }.getOrDefault(AppThemeMode.DARK_EMERALD),
            counterDisplayMode = runCatching {
                CounterDisplayMode.valueOf(obj.optString("counterDisplayMode", "BEADS").uppercase())
            }.getOrDefault(CounterDisplayMode.BEADS),
            beadMaterial = runCatching {
                BeadMaterial.valueOf(obj.optString("beadMaterial", "PEARL").uppercase())
            }.getOrDefault(BeadMaterial.PEARL),
            activeDhikrId = obj.optString("activeDhikrId", "dhikr-salawat"),
            sessionCount = obj.optInt("sessionCount", 0).coerceAtLeast(0),
            volumeKeysEnabled = obj.optBoolean("volumeKeysEnabled", true),
            hapticEnabled = obj.optBoolean("hapticEnabled", true),
            hapticStrength = runCatching {
                HapticStrength.valueOf(obj.optString("hapticStrength", "MEDIUM").uppercase())
            }.getOrDefault(HapticStrength.MEDIUM),
            soundEnabled = obj.optBoolean("soundEnabled", true),
            autoAdvanceWird = obj.optBoolean("autoAdvanceWird", true),
            ringFinish = runCatching {
                RingFinish.valueOf(obj.optString("ringFinish", "EMERALD").uppercase())
            }.getOrDefault(RingFinish.EMERALD),
            dailyDhikrGoal = obj.optInt("dailyDhikrGoal", 300).coerceIn(10, 10000),
            dailySalawatGoal = obj.optInt("dailySalawatGoal", 100).coerceIn(10, 10000),
            salawatReminderEnabled = salawatSchedule.enabled,
            salawatIntervalMinutes = salawatSchedule.intervalMinutes,
            salawatSchedule = salawatSchedule,
            quietHours = QuietHoursConfig(
                enabled = qh?.optBoolean("enabled", true) ?: true,
                startHHMM = qh?.optString("startHHMM", "23:00") ?: "23:00",
                endHHMM = qh?.optString("endHHMM", "05:00") ?: "05:00"
            ),
            prayerSettings = obj.optJSONObject("prayerSettings")?.let { ps ->
                com.hidaya.app.data.prefs.PrayerSettingsConfig(
                    cityId = ps.optString("cityId", "riyadh"),
                    asrHanafi = ps.optBoolean("asrHanafi", false),
                    alertsEnabled = ps.optBoolean("alertsEnabled", true),
                    sourceMode = runCatching {
                        com.hidaya.app.data.prefs.PrayerSourceMode.valueOf(
                            ps.optString("sourceMode", "OFFLINE").uppercase()
                        )
                    }.getOrDefault(com.hidaya.app.data.prefs.PrayerSourceMode.OFFLINE),
                    lastSyncedAt = ps.optLong("lastSyncedAt", 0L),
                    fajrAlert = ps.optBoolean("fajrAlert", true),
                    dhuhrAlert = ps.optBoolean("dhuhrAlert", true),
                    asrAlert = ps.optBoolean("asrAlert", true),
                    maghribAlert = ps.optBoolean("maghribAlert", true),
                    ishaAlert = ps.optBoolean("ishaAlert", true),
                    dailyWirdLabel = ps.optString("dailyWirdLabel", "سورة الكهف - آية 15"),
                    dailyWirdPercent = ps.optInt("dailyWirdPercent", 65).coerceIn(0, 100)
                )
            } ?: com.hidaya.app.data.prefs.PrayerSettingsConfig()
        )
    }
}
