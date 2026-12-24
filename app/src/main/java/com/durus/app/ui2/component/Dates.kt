package com.durus.app.ui2.component

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.core.hijri.EventNotice
import com.durus.core.hijri.HijriDate
import com.durus.core.hijri.HijriEvent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** The language of the texts on the screen (that of the app, not always that of the phone). */
@Composable
fun appLocale(): Locale = LocalConfiguration.current.locales[0]

private fun String.capital(locale: Locale) = replaceFirstChar { it.titlecase(locale) }

/** « Jeudi 24 décembre ». Western digits in every language. */
fun longDate(day: LocalDate, locale: Locale): String =
    day.format(DateTimeFormatter.ofPattern(if (locale.language == "ar") "EEEE، d MMMM" else if (locale.language == "en") "EEEE, d MMMM" else "EEEE d MMMM", locale)).capital(locale)

/** « 24 décembre » */
fun dayAndMonth(day: LocalDate, locale: Locale): String = day.format(DateTimeFormatter.ofPattern("d MMMM", locale))

/** « 24 déc. » */
fun shortDate(day: LocalDate, locale: Locale): String = day.format(DateTimeFormatter.ofPattern("d MMM", locale))

/** « Hier », « Aujourd'hui », « Demain », then « Samedi » (or « Sam. » when [short]). */
@Composable
fun dayWord(day: LocalDate, today: LocalDate, locale: Locale = appLocale(), short: Boolean = false): String = when (day.toEpochDay() - today.toEpochDay()) {
    0L -> stringResource(R.string.ui2_today)
    1L -> stringResource(R.string.ui2_day_tomorrow)
    -1L -> stringResource(R.string.ui2_day_yesterday)
    else -> day.dayOfWeek.getDisplayName(if (short) TextStyle.SHORT_STANDALONE else TextStyle.FULL_STANDALONE, locale).capital(locale)
}

/** « 15 Rajab 1448 » */
@Composable
fun hijriText(d: HijriDate): String {
    val first = if (d.day == 1) stringResource(R.string.ui2_hijri_first) else d.day.toString()
    return stringResource(R.string.ui2_hijri_date, first, stringArrayResource(R.array.ui2_hijri_months)[d.month - 1], d.year.toString())
}

@StringRes
fun eventName(event: HijriEvent): Int = when (event) {
    HijriEvent.EID_FITR -> R.string.ui2_event_eid_fitr
    HijriEvent.EID_ADHA -> R.string.ui2_event_eid_adha
    HijriEvent.ARAFAH -> R.string.ui2_event_arafah
    HijriEvent.ASHURA -> R.string.ui2_event_ashura
    HijriEvent.TASHRIQ -> R.string.ui2_event_tashriq
    HijriEvent.WHITE_DAYS -> R.string.ui2_event_white_days
    HijriEvent.LAST_TEN_NIGHTS -> R.string.ui2_event_last_ten
    HijriEvent.RAMADAN -> R.string.ui2_event_ramadan
    HijriEvent.TEN_DHUL_HIJJA -> R.string.ui2_event_ten_days
    HijriEvent.SIX_SHAWWAL -> R.string.ui2_event_six_shawwal
    HijriEvent.FRIDAY -> R.string.ui2_event_friday
    HijriEvent.MONDAY_THURSDAY -> R.string.ui2_event_monday_thursday
}

/** « Jours blancs · dans 2 jours », « Ramadan · dans environ 10 jours » */
@Composable
fun eventText(n: EventNotice): String {
    val when_ = when {
        n.inDays == 0 -> stringResource(R.string.ui2_event_today)
        n.inDays == 1 -> stringResource(if (n.about) R.string.ui2_event_tomorrow_about else R.string.ui2_event_tomorrow)
        else -> stringResource(if (n.about) R.string.ui2_event_in_about else R.string.ui2_event_in, n.inDays.toString())
    }
    return stringResource(eventName(n.event)) + " · " + when_
}
