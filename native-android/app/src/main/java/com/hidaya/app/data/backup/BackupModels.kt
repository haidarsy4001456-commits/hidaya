package com.hidaya.app.data.backup

import com.hidaya.app.data.local.DhikrEntity
import com.hidaya.app.data.local.ReminderEntity
import com.hidaya.app.data.local.TasbihLogEntity
import com.hidaya.app.data.prefs.AppPreferences

data class BackupPayloadV2(
    val schemaVersion: Int = 2,
    val appId: String = "com.hidaya.app",
    val exportedAt: String,
    val checksum: String,
    val athkar: List<DhikrEntity>,
    val logs: List<TasbihLogEntity>,
    val reminders: List<ReminderEntity>,
    val preferences: AppPreferences
)

data class BackupValidationResult(
    val valid: Boolean,
    val migratedFromV1: Boolean = false,
    val errors: List<String> = emptyList(),
    val payload: BackupPayloadV2? = null
)
