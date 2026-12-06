package com.example

import com.example.data.local.AstronomicalPrayerCalculator
import com.example.domain.model.PrayerAlertConfig
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerNotificationSound
import com.example.domain.model.RamadanCompanionState
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.SuhoorAlarmMode
import com.example.domain.model.SuhoorAlarmSettings
import com.example.domain.model.UserSettings
import com.example.domain.model.defaultPrayerAlertConfigs
import com.example.notifications.SuhoorTimeCalculator
import com.example.sensors.QiblaMath
import com.example.ui.util.TimeFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ExampleUnitTest {
    @Test
    fun qiblaBearing_newYorkAndLondon_isAccurate() {
        val nycBearing = QiblaMath.calculateQiblaBearing(40.7128, -74.0060)
        assertTrue("Expected NYC Qibla near 58°, got $nycBearing", nycBearing in 55f..62f)

        val londonBearing = QiblaMath.calculateQiblaBearing(51.5074, -0.1278)
        assertTrue("Expected London Qibla near 119°, got $londonBearing", londonBearing in 115f..123f)
    }

    @Test
    fun astronomicalFallback_maintainsOrderingAndHanafiAsr() {
        val date = LocalDate.of(2026, 5, 15)
        val standard = AstronomicalPrayerCalculator.calculateDay(
            date = date,
            latitude = 51.5074,
            longitude = -0.1278,
            locationLabel = "London, UK",
            methodId = 3,
            schoolId = 0
        )
        val hanafi = AstronomicalPrayerCalculator.calculateDay(
            date = date,
            latitude = 51.5074,
            longitude = -0.1278,
            locationLabel = "London, UK",
            methodId = 3,
            schoolId = 1
        )

        val fajr = LocalTime.parse(standard.fajr24)
        val sunrise = LocalTime.parse(standard.sunrise24)
        val dhuhr = LocalTime.parse(standard.dhuhr24)
        val asrStd = LocalTime.parse(standard.asr24)
        val asrHanafi = LocalTime.parse(hanafi.asr24)
        val maghrib = LocalTime.parse(standard.maghrib24)
        val isha = LocalTime.parse(standard.isha24)

        assertTrue(fajr.isBefore(sunrise))
        assertTrue(sunrise.isBefore(dhuhr))
        assertTrue(dhuhr.isBefore(asrStd))
        assertTrue(asrStd.isBefore(asrHanafi))
        assertTrue(asrHanafi.isBefore(maghrib))
        assertTrue(maghrib.isBefore(isha))

        val (countdown, entries) = TimeFormatters.computeCountdownAndEntries(
            standard,
            now = dhuhr.plusMinutes(5)
        )
        assertEquals(PrayerName.ASR, countdown.nextPrayer)
        assertEquals(6, entries.size)
    }

    @Test
    fun subscriptionStatus_plansAndThreeDayTrialWorkCorrectly() {
        val freeStatus = SubscriptionStatus()
        assertFalse(freeStatus.isPro)
        assertFalse(freeStatus.isInFreeTrial)
        assertEquals(0, freeStatus.trialDaysRemaining)

        val now = System.currentTimeMillis()
        val monthlyTrial = SubscriptionStatus(
            activePlan = SubscriptionPlan.MONTHLY_29,
            trialStartedAtMillis = now
        )
        assertTrue(monthlyTrial.isPro)
        assertTrue(monthlyTrial.isInFreeTrial)
        assertEquals(3, monthlyTrial.trialDaysRemaining)
        assertEquals("₹29", SubscriptionPlan.MONTHLY_29.priceLabel)

        val twoDaysAgo = now - (2L * 24L * 60L * 60L * 1000L) - 1000L
        val yearlyLastDayTrial = SubscriptionStatus(
            activePlan = SubscriptionPlan.YEARLY_299,
            trialStartedAtMillis = twoDaysAgo
        )
        assertTrue(yearlyLastDayTrial.isPro)
        assertTrue(yearlyLastDayTrial.isInFreeTrial)
        assertEquals(1, yearlyLastDayTrial.trialDaysRemaining)
        assertEquals("₹299", SubscriptionPlan.YEARLY_299.priceLabel)

        val fourDaysAgo = now - (4L * 24L * 60L * 60L * 1000L)
        val expiredTrial = SubscriptionStatus(
            activePlan = SubscriptionPlan.YEARLY_299,
            trialStartedAtMillis = fourDaysAgo
        )
        assertTrue(expiredTrial.isPro)
        assertFalse(expiredTrial.isInFreeTrial)
        assertEquals(0, expiredTrial.trialDaysRemaining)
        assertTrue(expiredTrial.isTrialExpired)
        assertFalse(expiredTrial.hasActiveAccess)
        assertTrue(expiredTrial.isFreeContinuationAfterTrial)
        assertFalse(expiredTrial.shouldLockToPaymentMode)

        val loginTrialDay1 = SubscriptionStatus(
            activePlan = SubscriptionPlan.TRIAL,
            trialStartedAtMillis = now,
            isSubscriptionPaid = false,
            isCloudSynced = true
        )
        assertTrue(loginTrialDay1.isInFreeTrial)
        assertFalse(loginTrialDay1.isTrialExpired)
        assertTrue(loginTrialDay1.hasActiveAccess)
        assertEquals(3, loginTrialDay1.trialDaysRemaining)

        val paidMonthlyAfterTrial = SubscriptionStatus(
            activePlan = SubscriptionPlan.MONTHLY_29,
            trialStartedAtMillis = fourDaysAgo,
            isSubscriptionPaid = true,
            isCloudSynced = true,
            paidStartedAtMillis = now,
            paidExpiresAtMillis = now + (30L * SubscriptionStatus.DAY_MILLIS),
            referenceNowMillis = now
        )
        assertTrue(paidMonthlyAfterTrial.isPro)
        assertFalse(paidMonthlyAfterTrial.isInFreeTrial)
        assertFalse(paidMonthlyAfterTrial.isTrialExpired)
        assertTrue(paidMonthlyAfterTrial.hasActiveAccess)
        assertTrue(paidMonthlyAfterTrial.hasActivePaidSubscription)
        assertEquals(30, paidMonthlyAfterTrial.paidDaysRemaining)
        assertFalse(paidMonthlyAfterTrial.isRechargeReminderDue)

        val paidSixDaysLeft = paidMonthlyAfterTrial.copy(
            referenceNowMillis = now + (24L * SubscriptionStatus.DAY_MILLIS) + 1000L
        )
        assertEquals(6, paidSixDaysLeft.paidDaysRemaining)
        assertTrue(paidSixDaysLeft.isRechargeReminderDue)
        assertTrue(paidSixDaysLeft.hasActiveAccess)
        assertFalse(paidSixDaysLeft.isPaidExpired)

        val paidExpired = paidMonthlyAfterTrial.copy(
            referenceNowMillis = now + (30L * SubscriptionStatus.DAY_MILLIS) + 1000L
        )
        assertEquals(0, paidExpired.paidDaysRemaining)
        assertFalse(paidExpired.isRechargeReminderDue)
        assertTrue(paidExpired.isPaidExpired)
        assertFalse(paidExpired.hasActiveAccess)
    }

    @Test
    fun ramadanCompanion_suhoorTimeAndFastedCounterWorkCorrectly() {
        val beforeSehri = SuhoorAlarmSettings(
            enabled = true,
            mode = SuhoorAlarmMode.BEFORE_SEHRI,
            minutesBeforeSehri = 45
        )
        assertEquals("04:00", SuhoorTimeCalculator.resolveSuhoorTime24("04:45", beforeSehri))

        val customTime = SuhoorAlarmSettings(
            enabled = true,
            mode = SuhoorAlarmMode.CUSTOM_TIME,
            customTime24 = "03:50"
        )
        assertEquals("03:50", SuhoorTimeCalculator.resolveSuhoorTime24("04:45", customTime))

        val ramadan = RamadanCompanionState(
            ramadanHijriYear = 1448,
            fastedDays = setOf(0, 1, 2, 15, 30, 31),
            reflections = mapOf(1 to "Grateful for family Iftar.")
        )
        assertEquals(4, ramadan.fastedCount)
        assertEquals(4f / 30f, ramadan.progressFraction, 0.0001f)
    }

    @Test
    fun customizablePrayerNotifications_perPrayerSettingsWorkCorrectly() {
        val configs = defaultPrayerAlertConfigs().toMutableMap()
        configs[PrayerName.ASR] = PrayerAlertConfig(
            enabled = true,
            preReminderMinutes = 5,
            sound = PrayerNotificationSound.CRYSTAL_BELL
        )
        configs[PrayerName.DHUHR] = PrayerAlertConfig(
            enabled = false,
            preReminderMinutes = 15,
            sound = PrayerNotificationSound.SILENT
        )

        val settings = UserSettings(
            notificationsEnabled = true,
            prayerAlertConfigs = configs
        )

        val asrConfig = settings.alertConfigFor(PrayerName.ASR)
        assertTrue(asrConfig.enabled)
        assertEquals(5, asrConfig.preReminderMinutes)
        assertEquals(PrayerNotificationSound.CRYSTAL_BELL, asrConfig.sound)

        val dhuhrConfig = settings.alertConfigFor(PrayerName.DHUHR)
        assertFalse(dhuhrConfig.enabled)
        assertFalse(settings.enabledNotificationPrayers.contains(PrayerName.DHUHR))
        assertTrue(settings.enabledNotificationPrayers.contains(PrayerName.ASR))
    }
}
