package com.hidaya.app.data.backup

import com.hidaya.app.data.local.AthkarCategory
import com.hidaya.app.data.local.DhikrEntity
import com.hidaya.app.data.local.ReminderAlertMode
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.data.local.TasbihLogEntity
import com.hidaya.app.data.prefs.AppPreferences
import com.hidaya.app.data.prefs.BeadMaterial
import com.hidaya.app.data.prefs.CounterDisplayMode
import com.hidaya.app.data.prefs.QuietHoursConfig
import com.hidaya.app.data.prefs.RingFinish
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Edge-case unit tests covering Schema v2 backup integrity, ring finish & daily goals
 * sanitization, quiet hours spanning midnight, and legacy v1 migration.
 */
class BackupAndWirdEdgeCasesTest {

    @Test
    fun `quiet hours spanning midnight evaluates boundaries accurately`() {
        val qh = QuietHoursConfig(enabled = true, startHHMM = "23:30", endHHMM = "04:45")
        assertTrue(qh.contains("23:30"))
        assertTrue(qh.contains("00:00"))
        assertTrue(qh.contains("04:44"))
        assertFalse(qh.contains("04:45"))
        assertFalse(qh.contains("12:00"))
    }

    @Test
    fun `schema v2 validates ringFinish and clamps daily goals safely`() {
        val root = JSONObject().apply {
            put("schemaVersion", 2)
            put("appId", "com.hidaya.app")
            put("athkar", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "dhikr-1")
                    put("text", "سُبْحَانَ اللَّهِ")
                    put("source", "صحيح مسلم")
                    put("category", AthkarCategory.AFTER_PRAYER.name)
                    put("targetCount", 33)
                })
            })
            put("logs", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "dhikr-1_2026-12-26")
                    put("dhikrId", "dhikr-1")
                    put("dateKey", "2026-12-26")
                    put("count", 33)
                    put("completedCycles", 1)
                })
            })
            put("reminders", JSONArray())
            put("preferences", JSONObject().apply {
                put("counterDisplayMode", CounterDisplayMode.MECHANICAL.name)
                put("beadMaterial", BeadMaterial.PEARL.name)
                put("ringFinish", "OBSIDIAN")
                put("dailyDhikrGoal", 999999)
                put("dailySalawatGoal", 2)
            })
        }

        val res = BackupValidator.validate(root.toString())
        assertTrue(res.valid)
        assertEquals(RingFinish.OBSIDIAN, res.payload?.preferences?.ringFinish)
        assertEquals(10000, res.payload?.preferences?.dailyDhikrGoal)
        assertEquals(10, res.payload?.preferences?.dailySalawatGoal)
    }

    @Test
    fun `schema v2 rejects mismatched checksum and invalid dhikr target`() {
        val root = JSONObject().apply {
            put("schemaVersion", 2)
            put("appId", "com.hidaya.app")
            put("checksum", "fnv1a-00000000")
            put("athkar", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "bad")
                    put("text", "ذكر")
                    put("source", "تجربة")
                    put("targetCount", 50000)
                })
            })
            put("logs", JSONArray())
            put("reminders", JSONArray())
        }
        val res = BackupValidator.validate(root.toString())
        assertFalse(res.valid)
        assertTrue(res.errors.isNotEmpty())
    }

    @Test
    fun `migrates legacy v1 payload cleanly without reminders array`() {
        val legacy = JSONObject().apply {
            put("schemaVersion", 1)
            put("athkar", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "m1")
                    put("text", "الْحَمْدُ لِلَّهِ")
                    put("source", "صحيح مسلم")
                    put("category", "MORNING")
                    put("targetCount", 33)
                })
            })
            put("logs", JSONArray())
        }
        val res = BackupValidator.validate(legacy.toString())
        assertTrue(res.valid)
        assertTrue(res.migratedFromV1)
        assertEquals(2, res.payload?.schemaVersion)
    }
}
