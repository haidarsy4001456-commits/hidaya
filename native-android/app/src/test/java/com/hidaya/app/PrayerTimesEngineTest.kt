package com.hidaya.app

import com.hidaya.app.domain.prayer.DailyAyahsBank
import com.hidaya.app.domain.prayer.IslamicCitiesCatalog
import com.hidaya.app.domain.prayer.PrayerKey
import com.hidaya.app.domain.prayer.PrayerTimesEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PrayerTimesEngineTest {

    @Test
    fun catalogHasArabAndIslamicCitiesWithRiyadhDefault() {
        assertTrue(IslamicCitiesCatalog.all.size >= 38)
        assertEquals("riyadh", IslamicCitiesCatalog.findById(null).id)
        assertEquals("riyadh", IslamicCitiesCatalog.findById("unknown").id)
        assertEquals("مصر", IslamicCitiesCatalog.findById("cairo").countryAr)
    }

    @Test
    fun qiblaBearingsMatchExpectedRanges() {
        val riyadh = IslamicCitiesCatalog.findById("riyadh")
        val riyadhQibla = PrayerTimesEngine.calculateQiblaBearing(riyadh.lat, riyadh.lng)
        assertTrue("Riyadh Qibla was $riyadhQibla", riyadhQibla in 240..249)

        val cairo = IslamicCitiesCatalog.findById("cairo")
        val cairoQibla = PrayerTimesEngine.calculateQiblaBearing(cairo.lat, cairo.lng)
        assertTrue("Cairo Qibla was $cairoQibla", cairoQibla in 132..140)

        val damascus = IslamicCitiesCatalog.findById("damascus")
        val damascusQibla = PrayerTimesEngine.calculateQiblaBearing(damascus.lat, damascus.lng)
        assertTrue("Damascus Qibla was $damascusQibla", damascusQibla in 160..169)
    }

    @Test
    fun prayersAreStrictlyOrderedAndHanafiAsrIsLater() {
        val city = IslamicCitiesCatalog.findById("riyadh")
        val date = LocalDate.of(2026, 6, 21)
        val shafi = PrayerTimesEngine.calculateDaily(city, date, asrHanafi = false)
        val hanafi = PrayerTimesEngine.calculateDaily(city, date, asrHanafi = true)

        val mins = shafi.prayers.map { it.minutesSinceMidnight }
        assertEquals(5, mins.size)
        assertTrue(mins[0] < shafi.sunriseMinutes)
        assertTrue(shafi.sunriseMinutes < mins[1])
        assertTrue(mins[1] < mins[2])
        assertTrue(mins[2] < mins[3])
        assertTrue(mins[3] < mins[4])
        assertTrue(hanafi.prayers[2].minutesSinceMidnight > shafi.prayers[2].minutesSinceMidnight)
    }

    @Test
    fun nextPrayerRollsOverToTomorrowFajrAfterIsha() {
        val city = IslamicCitiesCatalog.findById("riyadh")
        val daily = PrayerTimesEngine.calculateDaily(city, LocalDate.of(2026, 12, 29))
        val info = PrayerTimesEngine.computeNextPrayer(daily, LocalTime.of(23, 55, 0))
        assertEquals(PrayerKey.FAJR, info.next.key)
        assertTrue(info.isTomorrow)
        assertEquals(0, info.activeIndex)
        assertTrue(info.remainingSeconds > 0)
    }

    @Test
    fun dailyAyahIsDeterministicAndNonEmpty() {
        val date = LocalDate.of(2026, 1, 1)
        val a1 = DailyAyahsBank.forDate(date)
        val a2 = DailyAyahsBank.forDate(date)
        assertEquals(a1.text, a2.text)
        assertTrue(a1.text.isNotBlank())
        assertTrue(a1.surahRef.isNotBlank())
    }
}
