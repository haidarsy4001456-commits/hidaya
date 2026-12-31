package com.hidaya.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.hidaya.app.MainActivity
import com.hidaya.app.R
import com.hidaya.app.data.local.AthkarDao
import com.hidaya.app.data.local.TasbihLogDao
import com.hidaya.app.data.prefs.NumeralStyle
import com.hidaya.app.data.prefs.PreferencesDataStore
import com.hidaya.app.data.prefs.formatNumeral
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * Offline Android Home Screen Widget for instant tap-to-count Tasbih without
 * opening the full app. Shares Room atomic storage and DataStore sessionCount,
 * displays the real active dhikr text, and respects the user's numeral style.
 */
@AndroidEntryPoint
class HidayaCounterWidget : AppWidgetProvider() {

    @Inject
    lateinit var tasbihLogDao: TasbihLogDao

    @Inject
    lateinit var athkarDao: AthkarDao

    @Inject
    lateinit var preferencesDataStore: PreferencesDataStore

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = preferencesDataStore.preferencesFlow.first()
                val activeText = runCatching {
                    athkarDao.getById(prefs.activeDhikrId)?.text
                }.getOrNull() ?: DEFAULT_DHIKR_TEXT

                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(
                        id,
                        buildRemoteViews(context, activeText, prefs.sessionCount, prefs.numeralStyle)
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_WIDGET_INCREMENT) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = preferencesDataStore.preferencesFlow.first()
                val activeDhikr = runCatching {
                    athkarDao.getById(prefs.activeDhikrId)
                }.getOrNull()
                val target = (activeDhikr?.targetCount ?: 33).coerceAtLeast(1)
                val nextCount = prefs.sessionCount + 1
                val todayKey = LocalDate.now().toString()
                tasbihLogDao.recordDhikrTapAtomic(
                    dhikrId = prefs.activeDhikrId,
                    dateKey = todayKey,
                    completedCycle = nextCount % target == 0
                )
                preferencesDataStore.update { it.copy(sessionCount = nextCount) }

                val activeText = activeDhikr?.text ?: DEFAULT_DHIKR_TEXT
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, HidayaCounterWidget::class.java))
                for (id in ids) {
                    manager.updateAppWidget(
                        id,
                        buildRemoteViews(context, activeText, nextCount, prefs.numeralStyle)
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(
        context: Context,
        dhikrText: String,
        count: Int,
        numeralStyle: NumeralStyle
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_hidaya_counter)
        views.setTextViewText(R.id.widget_dhikr, dhikrText)
        views.setTextViewText(R.id.widget_count, formatNumeral(count, numeralStyle))

        val incrementIntent = Intent(context, HidayaCounterWidget::class.java).apply {
            action = ACTION_WIDGET_INCREMENT
        }
        val incrementPending = PendingIntent.getBroadcast(
            context,
            4001,
            incrementIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_tap_btn, incrementPending)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            4002,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)
        return views
    }

    companion object {
        const val ACTION_WIDGET_INCREMENT = "com.hidaya.app.ACTION_WIDGET_INCREMENT"
        private const val DEFAULT_DHIKR_TEXT = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HidayaCounterWidget::class.java))
            if (ids.isEmpty()) return
            val updateIntent = Intent(context, HidayaCounterWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(updateIntent)
        }
    }
}
