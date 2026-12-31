package com.hidaya.app

import com.hidaya.app.data.backup.BackupValidator
import com.hidaya.app.data.prefs.AppPreferences
import com.hidaya.app.data.prefs.CounterDisplayMode
import com.hidaya.app.data.prefs.HapticStrength
import com.hidaya.app.data.prefs.QuietHoursConfig
import com.hidaya.app.data.prefs.SalawatScheduleConfig
import com.hidaya.app.data.prefs.SalawatScheduleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit / Robolectric-ready tests verifying HIDAYA core offline domain logic:
 * - Misbaha (BEADS) counter default mode
 * - Quiet hours overnight windows
 * - Salawat "كل وقت بوقته" schedule configuration & intervals
 * - Schema v2 BackupValidator integrity, checksum, and migration
 */
class HidayaDomainTest {

    @Test
    fun defaultCounterDisplayModeIsBeads() {
        val prefs = AppPreferences()
        assertEquals(CounterDisplayMode.BEADS, prefs.counterDisplayMode)
        assertTrue(prefs.autoAdvanceWird)
        assertEquals(HapticStrength.MEDIUM, prefs.hapticStrength)
    }

    @Test
    fun salawatAllowedIntervalsIncludeAllRequestedOptions() {
        val expected = listOf(5, 15, 30, 60, 120, 180, 240)
        assertEquals(expected, SalawatScheduleConfig.ALLOWED_INTERVALS)
    }

    @Test
    fun quietHoursOvernightWindowEvaluatesCorrectly() {
        val qh = QuietHoursConfig(enabled = true, startHHMM = "23:00", endHHMM = "05:00")
        assertTrue(qh.contains("23:30"))
        assertTrue(qh.contains("02:15"))
        assertFalse(qh.contains("05:00"))
        assertFalse(qh.contains("14:00"))
    }

    @Test
    fun quietHoursDisabledAlwaysReturnsFalse() {
        val qh = QuietHoursConfig(enabled = false, startHHMM = "00:00", endHHMM = "23:59")
        assertFalse(qh.contains("12:00"))
    }

    @Test
    fun backupValidatorAcceptsSchemaV2WithSalawatScheduleAndMechanicalMode() {
        val checksum = BackupValidator.computeChecksum(
            athkarCount = 1,
            logsCount = 1,
            remindersCount = 1,
            totalTasbih = 33,
            mode = CounterDisplayMode.MECHANICAL,
            material = AppPreferences().beadMaterial
        )
        val raw = """
            {
              "schemaVersion": 2,
              "appId": "com.hidaya.app",
              "exportedAt": "2026-12-26T10:00:00Z",
              "checksum": "$checksum",
              "athkar": [
                {
                  "id": "dhikr-salawat",
                  "text": "اللهم صل وسلم على نبينا محمد",
                  "source": "صحيح مسلم",
                  "category": "salawat",
                  "targetCount": 100
                }
              ],
              "logs": [
                {
                  "id": "dhikr-salawat_2026-12-26",
                  "dhikrId": "dhikr-salawat",
                  "dateKey": "2026-12-26",
                  "count": 33,
                  "completedCycles": 0
                }
              ],
              "reminders": [
                {
                  "id": "rem-morning",
                  "title": "أذكار الصباح",
                  "spokenText": "حان وقت أذكار الصباح",
                  "timeHHMM": "05:30",
                  "daysOfWeek": [0,1,2,3,4,5,6],
                  "enabled": true,
                  "alertMode": "tts"
                }
              ],
              "preferences": {
                "themeMode": "dark_emerald",
                "counterDisplayMode": "mechanical",
                "beadMaterial": "pearl",
                "autoAdvanceWird": true,
                "hapticStrength": "strong",
                "salawatSchedule": {
                  "enabled": true,
                  "mode": "fixed_times",
                  "intervalMinutes": 30,
                  "fixedTimes": ["08:00", "99:99", "21:00"],
                  "randomMinMinutes": 20,
                  "randomMaxMinutes": 60,
                  "customAudioUri": "content://media/external/audio/123",
                  "respectSilentMode": true
                }
              }
            }
        """.trimIndent()

        val result = BackupValidator.validate(raw)
        assertTrue(result.valid)
        val payload = result.payload!!
        assertEquals(CounterDisplayMode.MECHANICAL, payload.preferences.counterDisplayMode)
        assertEquals(HapticStrength.STRONG, payload.preferences.hapticStrength)
        assertTrue(payload.preferences.autoAdvanceWird)
        assertEquals(SalawatScheduleMode.FIXED_TIMES, payload.preferences.salawatSchedule.mode)
        assertEquals(listOf("08:00", "21:00"), payload.preferences.salawatSchedule.fixedTimes)
        assertEquals(
            "content://media/external/audio/123",
            payload.preferences.salawatSchedule.customAudioUri
        )
    }

    @Test
    fun backupValidatorRejectsTamperedChecksum() {
        val raw = """
            {
              "schemaVersion": 2,
              "appId": "com.hidaya.app",
              "checksum": "fnv1a-deadbeef",
              "athkar": [],
              "logs": [],
              "reminders": []
            }
        """.trimIndent()
        val result = BackupValidator.validate(raw)
        assertFalse(result.valid)
    }
}
