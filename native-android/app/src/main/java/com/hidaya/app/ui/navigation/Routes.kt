package com.hidaya.app.ui.navigation

enum class HidayaRoute(val route: String, val labelAr: String) {
    HOME("home", "الرئيسية"),
    ATHKAR("athkar", "الأذكار"),
    QIBLA("qibla", "القبلة"),
    COUNTER("counter", "المسبحة"),
    SETTINGS("settings", "الإعدادات"),
    REMINDERS("reminders", "التنبيهات"),
    STATS("stats", "الإحصائيات");

    companion object {
        val bottomTabs = listOf(HOME, ATHKAR, COUNTER, QIBLA, SETTINGS)
        val railTabs = listOf(HOME, ATHKAR, COUNTER, QIBLA, REMINDERS, STATS, SETTINGS)
    }
}
