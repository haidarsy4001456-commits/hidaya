package com.hidaya.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hidaya.app.data.prefs.PrayerSourceMode
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.repository.ReminderRepository
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.OnlinePrayerSyncService
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import com.hidaya.app.domain.prayer.withCoordinatesOverride
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class BootAndTimeReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderRepository: ReminderRepository
    @Inject lateinit var preferencesDataStore: PreferencesDataStore
    @Inject lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    reminderRepository.rescheduleAllEnabled()
                    val prefs = preferencesDataStore.preferencesFlow.first()
                    scheduler.scheduleSalawat(prefs.salawatSchedule, prefs.quietHours)
                    scheduler.scheduleFridaySalawat(prefs.fridaySalawatEnabled)
                    val city = IslamicCitiesCatalog.findById(prefs.prayerSettings.cityId)
                        .withCoordinatesOverride(
                            prefs.prayerSettings.customLat,
                            prefs.prayerSettings.customLng,
                            prefs.prayerSettings.customLocationLabel
                        )
                    val today = LocalDate.now()
                    val cachedOnline = if (prefs.prayerSettings.sourceMode == PrayerSourceMode.ONLINE) {
                        OnlinePrayerSyncService.loadCached(context, city, today, prefs.prayerSettings.asrHanafi)
                    } else null
                    val daily = cachedOnline ?: PrayerTimesEngine.calculateDaily(
                        city = city,
                        date = today,
                        asrHanafi = prefs.prayerSettings.asrHanafi
                    )
                    scheduler.scheduleDailyPrayers(daily, prefs.prayerSettings)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
