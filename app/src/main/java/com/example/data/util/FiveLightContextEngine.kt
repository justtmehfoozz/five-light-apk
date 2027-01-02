package com.example.data.util

import com.example.data.db.PrayerLogEntity
import com.example.data.model.CalendarEventMoment
import com.example.data.model.DayWorshipState
import com.example.data.model.FiveLightContextState
import com.example.data.model.FiveLightMoment
import com.example.data.model.HijriDate
import com.example.data.model.NextOpportunityItem
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.model.RightNowActionType
import com.example.data.model.TonightSummary
import com.example.data.model.WeeklyWorshipOverview
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

import com.example.data.model.AdhkarSession
import com.example.data.model.JourneyNodeType
import com.example.data.model.NaflPrayerItem
import com.example.data.model.NaflType
import com.example.data.model.PrayerJourneyNode
import com.example.data.model.RightNowItem
import java.util.TimeZone

object FiveLightContextEngine {

    fun computeContextState(
        fardPrayers: List<PrayerItem>,
        is24Hour: Boolean = false,
        hijriDate: HijriDate,
        weeklyLogsMap: Map<String, PrayerLogEntity> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis(),
        rightNowItem: RightNowItem? = null,
        prayerDayDateString: String = "",
        prayerDayPrayers: List<PrayerItem> = fardPrayers
    ): FiveLightContextState {
        val tonight = computeTonightSummary(fardPrayers, is24Hour, nowMillis)
        val nextOpp = computeNextOpportunity(fardPrayers, is24Hour, nowMillis, rightNowItem)
        val moment = computeMoment(fardPrayers, nowMillis)
        val calendarMom = computeCalendarMoment(hijriDate)
        val weeklyOverview = computeWeeklyOverview(
            fardPrayers = prayerDayPrayers,
            weeklyLogsMap = weeklyLogsMap,
            nowMillis = nowMillis,
            prayerDayDateString = prayerDayDateString
        )

        return FiveLightContextState(
            tonight = tonight,
            nextOpportunity = nextOpp,
            moment = moment,
            calendarMoment = calendarMom,
            weeklyOverview = weeklyOverview
        )
    }

    private fun computeTonightSummary(
        fardPrayers: List<PrayerItem>,
        is24Hour: Boolean,
        nowMillis: Long
    ): TonightSummary? {
        val tahajjudWindow = PrayerCalc.calculateTahajjudWindow(fardPrayers, is24Hour, nowMillis) ?: return null

        val nightIshaMillis = tahajjudWindow.ishaMillis
        val nightFajrMillis = tahajjudWindow.fajrMillis
        val lastThirdStartMillis = tahajjudWindow.startMillis

        val ishaStr = tahajjudWindow.ishaFormatted
        val fajrStr = tahajjudWindow.endFormatted
        val lastThirdStartStr = tahajjudWindow.startFormatted
        val tahajjudWindowStr = tahajjudWindow.windowFormatted

        val fajr = fardPrayers.find { it.name == PrayerName.FAJR } ?: return null
        val isha = fardPrayers.find { it.name == PrayerName.ISHA } ?: return null
        val maghrib = fardPrayers.find { it.name == PrayerName.MAGHRIB }

        val isLastThirdActive = tahajjudWindow.isCurrent
        val isIshaActive = nowMillis >= nightIshaMillis && nowMillis < lastThirdStartMillis
        val isFajrActive = nowMillis >= nightFajrMillis && nowMillis < (nightFajrMillis + 90 * 60 * 1000L)

        val todayMaghribMillis = maghrib?.timeMillis ?: (isha.timeMillis - 90 * 60 * 1000L)
        val nightStartMillis = minOf(todayMaghribMillis, isha.timeMillis - 2 * 3600 * 1000L)

        val isNightActive = (nowMillis < fajr.timeMillis) || (nowMillis >= nightStartMillis)

        val headerTitle = if (isLastThirdActive) "The Last Third Has Begun" else "The Last Third Is Approaching"
        val subtitleText = if (isLastThirdActive) "A blessed time for Qiyam al-Layl." else "A blessed time for Qiyam al-Layl is near."

        return TonightSummary(
            ishaTimeFormatted = ishaStr,
            fajrTimeFormatted = fajrStr,
            lastThirdStartFormatted = lastThirdStartStr,
            tahajjudWindowFormatted = tahajjudWindowStr,
            isNightActive = isNightActive,
            isLastThirdActive = isLastThirdActive,
            isIshaActive = isIshaActive,
            isTahajjudActive = isLastThirdActive,
            isFajrActive = isFajrActive,
            headerTitle = headerTitle,
            subtitleText = subtitleText,
            ishaTimeMillis = nightIshaMillis,
            fajrTimeMillis = nightFajrMillis,
            lastThirdStartMillis = lastThirdStartMillis
        )
    }

    private const val VIRTUE_FAJR = "Whoever prays it is under Allah's protection. (Muslim 657)"
    private const val VIRTUE_DHUHR = "The five prayers are like a river that washes away sins. (Bukhari 528)"
    private const val VIRTUE_JUMMA = "Whoever makes wudu well, comes to Jumu'ah, listens and stays silent is forgiven what is between it and the next Friday, plus three days. (Muslim 857)"
    private const val VIRTUE_ASR = "Whoever prays the two cool prayers (Fajr and Asr) will enter Paradise. (Bukhari 574)"
    private const val VIRTUE_MAGHRIB = "The five daily prayers expiate what is between them, if major sins are avoided. (Muslim 233)"
    private const val VIRTUE_ISHA = "Praying it in congregation is like standing half the night. (Muslim 656)"
    private const val VIRTUE_DUHA = "Two rak'ahs suffice for the charity due on every joint. (Muslim 720)"
    private const val VIRTUE_ISHRAQ = "After Fajr in congregation, dhikr until sunrise, then two rak'ahs: reward like Hajj and Umrah. (Tirmidhi 586, grading differs)"
    private const val VIRTUE_TAHAJJUD = "In the last third of the night Allah answers those who call on Him. (Bukhari 1145)"
    private const val VIRTUE_ADHKAR = "One who remembers his Lord is like the living compared to the dead. (Bukhari 6407)"

    fun computePrayerJourney(
        fardPrayers: List<PrayerItem>,
        naflPrayers: List<NaflPrayerItem>,
        todayPrayerLog: PrayerLogEntity?,
        is24Hour: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
        previousNightLog: PrayerLogEntity? = null,
        todayDateString: String = "",
        yesterdayDateString: String = "",
        isFriday: Boolean = false
    ): List<PrayerJourneyNode> {
        val fajr = fardPrayers.find { it.name == PrayerName.FAJR }
        val sunrise = fardPrayers.find { it.name == PrayerName.SUNRISE }
        val dhuhr = fardPrayers.find { it.name == PrayerName.DHUHR }
        val asr = fardPrayers.find { it.name == PrayerName.ASR }
        val maghrib = fardPrayers.find { it.name == PrayerName.MAGHRIB }
        val isha = fardPrayers.find { it.name == PrayerName.ISHA }

        val ishraq = naflPrayers.find { it.type == NaflType.ISHRAQ }
        val duha = naflPrayers.find { it.type == NaflType.DUHA }
        val tz = PrayerCalc.activeTimeZone ?: TimeZone.getDefault()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val dayMs = 24L * 3600L * 1000L

        val resolvedTodayDate = todayDateString.ifBlank { sdf.format(Date(nowMillis)) }
        val resolvedYesterdayDate = yesterdayDateString.ifBlank { sdf.format(Date(nowMillis - dayMs)) }

        val isBeforeFajr = fajr != null && nowMillis < fajr.timeMillis
        val tahajjudWindow = PrayerCalc.calculateTahajjudWindow(fardPrayers, is24Hour, nowMillis)

        fun fmt(ms: Long): String = PrayerCalc.formatTime(ms, is24Hour, PrayerCalc.activeTimeZone)

        val list = mutableListOf<PrayerJourneyNode>()

        // Overnight handling: midnight to Fajr belongs to the previous night.
        if (isBeforeFajr && maghrib != null) {
            val prevMaghribMillis = if (maghrib.timeMillis >= fajr!!.timeMillis) {
                maghrib.timeMillis - dayMs
            } else {
                maghrib.timeMillis
            }
            val prevIshaMillis = if (isha != null) {
                if (isha.timeMillis >= fajr.timeMillis) isha.timeMillis - dayMs else isha.timeMillis
            } else {
                null
            }
            val prevMaghribEnd = prevIshaMillis ?: fajr.timeMillis
            list.add(
                PrayerJourneyNode(
                    id = "maghrib",
                    title = "Maghrib",
                    subtitle = "Last night",
                    arabicTitle = "المغرب",
                    timeFormatted = fmt(prevMaghribMillis),
                    type = JourneyNodeType.FARD,
                    isCompleted = previousNightLog?.isCompleted(PrayerName.MAGHRIB) == true,
                    isMissed = previousNightLog?.isMissed(PrayerName.MAGHRIB) == true,
                    timeMillis = prevMaghribMillis,
                    endTimeMillis = prevMaghribEnd,
                    windowFormatted = "${fmt(prevMaghribMillis)} – ${fmt(prevMaghribEnd)}",
                    virtue = VIRTUE_MAGHRIB,
                    dateString = resolvedYesterdayDate,
                    prayerName = PrayerName.MAGHRIB
                )
            )
            if (isha != null && prevIshaMillis != null) {
                val prevIshaEnd = tahajjudWindow?.startMillis ?: fajr.timeMillis
                list.add(
                    PrayerJourneyNode(
                        id = "isha",
                        title = "Isha",
                        subtitle = "Last night",
                        arabicTitle = "العشاء",
                        timeFormatted = fmt(prevIshaMillis),
                        type = JourneyNodeType.FARD,
                        isCompleted = previousNightLog?.isCompleted(PrayerName.ISHA) == true,
                        isMissed = previousNightLog?.isMissed(PrayerName.ISHA) == true,
                        timeMillis = prevIshaMillis,
                        endTimeMillis = prevIshaEnd,
                        windowFormatted = "${fmt(prevIshaMillis)} – ${fmt(prevIshaEnd)}",
                        virtue = VIRTUE_ISHA,
                        dateString = resolvedYesterdayDate,
                        prayerName = PrayerName.ISHA
                    )
                )
            }
            if (tahajjudWindow != null) {
                list.add(
                    PrayerJourneyNode(
                        id = "tahajjud",
                        title = "Tahajjud",
                        subtitle = "Last third",
                        arabicTitle = "التهجد",
                        timeFormatted = tahajjudWindow.startFormatted,
                        type = JourneyNodeType.NAFL,
                        timeMillis = tahajjudWindow.startMillis,
                        endTimeMillis = tahajjudWindow.endMillis,
                        windowFormatted = tahajjudWindow.windowFormatted,
                        virtue = VIRTUE_TAHAJJUD,
                        dateString = resolvedTodayDate,
                        naflType = NaflType.TAHAJJUD
                    )
                )
            }
        }

        if (fajr != null) {
            val fajrEnd = sunrise?.timeMillis ?: (fajr.timeMillis + 90 * 60 * 1000L)
            list.add(
                PrayerJourneyNode(
                    id = "fajr",
                    title = "Fajr",
                    arabicTitle = "الفجر",
                    timeFormatted = fajr.timeFormatted,
                    type = JourneyNodeType.FARD,
                    isCompleted = todayPrayerLog?.isCompleted(PrayerName.FAJR) == true,
                    isMissed = todayPrayerLog?.isMissed(PrayerName.FAJR) == true,
                    timeMillis = fajr.timeMillis,
                    endTimeMillis = fajrEnd,
                    windowFormatted = "${fajr.timeFormatted} – ${fmt(fajrEnd)}",
                    virtue = VIRTUE_FAJR,
                    dateString = resolvedTodayDate,
                    prayerName = PrayerName.FAJR
                )
            )
            val morningStart = if (sunrise != null) {
                minOf(fajr.timeMillis + 15 * 60 * 1000L, (sunrise.timeMillis - 60_000L).coerceAtLeast(fajr.timeMillis))
            } else {
                fajr.timeMillis + 15 * 60 * 1000L
            }
            val morningEnd = sunrise?.timeMillis ?: (fajr.timeMillis + 90 * 60 * 1000L)
            list.add(
                PrayerJourneyNode(
                    id = "morning_adhkar",
                    title = "Morning Adhkar",
                    arabicTitle = "أذكار الصباح",
                    timeFormatted = fmt(morningStart),
                    type = JourneyNodeType.ADHKAR,
                    timeMillis = morningStart,
                    endTimeMillis = morningEnd,
                    windowFormatted = "${fajr.timeFormatted} – ${fmt(morningEnd)}",
                    virtue = VIRTUE_ADHKAR,
                    dateString = resolvedTodayDate,
                    adhkarSession = AdhkarSession.MORNING
                )
            )
        }

        if (sunrise != null) {
            val ishraqStart = sunrise.timeMillis + 18 * 60 * 1000L
            val ishraqEnd = sunrise.timeMillis + 45 * 60 * 1000L
            val ishraqWindow = "${fmt(ishraqStart)} – ${fmt(ishraqEnd)}"
            list.add(
                PrayerJourneyNode(
                    id = "ishraq",
                    title = "Ishraq",
                    arabicTitle = "الإشراق",
                    timeFormatted = ishraq?.timeFormatted?.takeIf { !it.contains("–") } ?: fmt(ishraqStart),
                    type = JourneyNodeType.NAFL,
                    timeMillis = ishraqStart,
                    endTimeMillis = ishraqEnd,
                    windowFormatted = ishraqWindow,
                    virtue = VIRTUE_ISHRAQ,
                    dateString = resolvedTodayDate,
                    naflType = NaflType.ISHRAQ
                )
            )
        }

        if (sunrise != null && dhuhr != null) {
            val duhaStart = sunrise.timeMillis + 30 * 60 * 1000L
            val duhaEnd = (dhuhr.timeMillis - 15 * 60 * 1000L).coerceAtLeast(duhaStart)
            list.add(
                PrayerJourneyNode(
                    id = "duha",
                    title = "Duha",
                    arabicTitle = "الضحى",
                    timeFormatted = duha?.timeFormatted?.takeIf { !it.contains("–") } ?: fmt(duhaStart),
                    type = JourneyNodeType.NAFL,
                    timeMillis = duhaStart,
                    endTimeMillis = duhaEnd,
                    windowFormatted = "${fmt(duhaStart)} – ${fmt(duhaEnd)}",
                    virtue = VIRTUE_DUHA,
                    dateString = resolvedTodayDate,
                    naflType = NaflType.DUHA
                )
            )
        }

        if (dhuhr != null) {
            val dhuhrEnd = asr?.timeMillis ?: (dhuhr.timeMillis + 3 * 3600 * 1000L)
            list.add(
                PrayerJourneyNode(
                    id = "dhuhr",
                    title = if (isFriday) "Jumu'ah" else "Dhuhr",
                    arabicTitle = if (isFriday) "الجمعة" else "الظهر",
                    timeFormatted = dhuhr.timeFormatted,
                    type = JourneyNodeType.FARD,
                    isCompleted = todayPrayerLog?.isCompleted(PrayerName.DHUHR) == true,
                    isMissed = todayPrayerLog?.isMissed(PrayerName.DHUHR) == true,
                    timeMillis = dhuhr.timeMillis,
                    endTimeMillis = dhuhrEnd,
                    windowFormatted = "${dhuhr.timeFormatted} – ${fmt(dhuhrEnd)}",
                    virtue = if (isFriday) VIRTUE_JUMMA else VIRTUE_DHUHR,
                    dateString = resolvedTodayDate,
                    prayerName = PrayerName.DHUHR
                )
            )
        }

        if (asr != null) {
            val asrEnd = maghrib?.timeMillis ?: (asr.timeMillis + 2 * 3600 * 1000L)
            list.add(
                PrayerJourneyNode(
                    id = "asr",
                    title = "Asr",
                    arabicTitle = "العصر",
                    timeFormatted = asr.timeFormatted,
                    type = JourneyNodeType.FARD,
                    isCompleted = todayPrayerLog?.isCompleted(PrayerName.ASR) == true,
                    isMissed = todayPrayerLog?.isMissed(PrayerName.ASR) == true,
                    timeMillis = asr.timeMillis,
                    endTimeMillis = asrEnd,
                    windowFormatted = "${asr.timeFormatted} – ${fmt(asrEnd)}",
                    virtue = VIRTUE_ASR,
                    dateString = resolvedTodayDate,
                    prayerName = PrayerName.ASR
                )
            )
            // Evening Adhkar starts at Asr and sits between Asr and Maghrib.
            list.add(
                PrayerJourneyNode(
                    id = "evening_adhkar",
                    title = "Evening Adhkar",
                    arabicTitle = "أذكار المساء",
                    timeFormatted = asr.timeFormatted,
                    type = JourneyNodeType.ADHKAR,
                    timeMillis = asr.timeMillis,
                    endTimeMillis = asrEnd,
                    windowFormatted = "${asr.timeFormatted} – ${fmt(asrEnd)}",
                    virtue = VIRTUE_ADHKAR,
                    dateString = resolvedTodayDate,
                    adhkarSession = AdhkarSession.EVENING
                )
            )
        }

        if (!isBeforeFajr) {
            if (maghrib != null) {
                val maghribEnd = isha?.timeMillis ?: (maghrib.timeMillis + 90 * 60 * 1000L)
                list.add(
                    PrayerJourneyNode(
                        id = "maghrib",
                        title = "Maghrib",
                        arabicTitle = "المغرب",
                        timeFormatted = maghrib.timeFormatted,
                        type = JourneyNodeType.FARD,
                        isCompleted = todayPrayerLog?.isCompleted(PrayerName.MAGHRIB) == true,
                        isMissed = todayPrayerLog?.isMissed(PrayerName.MAGHRIB) == true,
                        timeMillis = maghrib.timeMillis,
                        endTimeMillis = maghribEnd,
                        windowFormatted = "${maghrib.timeFormatted} – ${fmt(maghribEnd)}",
                        virtue = VIRTUE_MAGHRIB,
                        dateString = resolvedTodayDate,
                        prayerName = PrayerName.MAGHRIB
                    )
                )
            }

            if (isha != null) {
                val ishaEnd = tahajjudWindow?.startMillis ?: ((fajr?.timeMillis ?: isha.timeMillis) + dayMs)
                list.add(
                    PrayerJourneyNode(
                        id = "isha",
                        title = "Isha",
                        arabicTitle = "العشاء",
                        timeFormatted = isha.timeFormatted,
                        type = JourneyNodeType.FARD,
                        isCompleted = todayPrayerLog?.isCompleted(PrayerName.ISHA) == true,
                        isMissed = todayPrayerLog?.isMissed(PrayerName.ISHA) == true,
                        timeMillis = isha.timeMillis,
                        endTimeMillis = ishaEnd,
                        windowFormatted = "${isha.timeFormatted} – ${fmt(ishaEnd)}",
                        virtue = VIRTUE_ISHA,
                        dateString = resolvedTodayDate,
                        prayerName = PrayerName.ISHA
                    )
                )
            }

            if (tahajjudWindow != null) {
                list.add(
                    PrayerJourneyNode(
                        id = "tahajjud",
                        title = "Tahajjud",
                        subtitle = "Last third",
                        arabicTitle = "التهجد",
                        timeFormatted = tahajjudWindow.startFormatted,
                        type = JourneyNodeType.NAFL,
                        timeMillis = tahajjudWindow.startMillis,
                        endTimeMillis = tahajjudWindow.endMillis,
                        windowFormatted = tahajjudWindow.windowFormatted,
                        virtue = VIRTUE_TAHAJJUD,
                        dateString = resolvedTodayDate,
                        naflType = NaflType.TAHAJJUD
                    )
                )
            }
        }

        val sorted = list.sortedWith(
            compareBy<PrayerJourneyNode>(
                { it.timeMillis },
                {
                    when (it.type) {
                        JourneyNodeType.FARD -> 1
                        JourneyNodeType.ADHKAR -> 2
                        JourneyNodeType.NAFL -> 3
                    }
                }
            )
        )

        var currentFound = false
        return sorted.mapIndexed { index, node ->
            val nextDistinctTime = sorted.drop(index + 1)
                .firstOrNull { it.timeMillis > node.timeMillis }
                ?.timeMillis ?: Long.MAX_VALUE
            val isNow = !currentFound && (nowMillis >= node.timeMillis && nowMillis < nextDistinctTime)
            if (isNow) currentFound = true
            val isUpcoming = nowMillis < node.timeMillis
            val isActiveWindow = node.endTimeMillis > node.timeMillis &&
                nowMillis >= node.timeMillis && nowMillis < node.endTimeMillis
            val isPassed = !isNow && !isActiveWindow && !isUpcoming
            node.copy(
                isCurrentNow = isNow,
                isUpcoming = isUpcoming,
                isActiveWindow = isActiveWindow,
                isPassed = isPassed
            )
        }
    }

    private fun computeNextOpportunity(
        fardPrayers: List<PrayerItem>,
        is24Hour: Boolean,
        nowMillis: Long,
        rightNowItem: RightNowItem? = null
    ): NextOpportunityItem? {
        val fajr = fardPrayers.find { it.name == PrayerName.FAJR }
        val sunrise = fardPrayers.find { it.name == PrayerName.SUNRISE }
        val dhuhr = fardPrayers.find { it.name == PrayerName.DHUHR }
        val asr = fardPrayers.find { it.name == PrayerName.ASR }
        val maghrib = fardPrayers.find { it.name == PrayerName.MAGHRIB }
        val isha = fardPrayers.find { it.name == PrayerName.ISHA }

        val sunriseMillis = sunrise?.timeMillis ?: 0L
        val dhuhrMillis = dhuhr?.timeMillis ?: 0L
        val asrMillis = asr?.timeMillis ?: 0L
        val maghribMillis = maghrib?.timeMillis ?: 0L
        val fajrMillis = fajr?.timeMillis ?: 0L

        // 1. Post-Fajr until Sunrise: Morning Adhkar is Right Now -> Next is Duha Prayer
        if (fajrMillis > 0 && sunriseMillis > 0 && nowMillis in fajrMillis until sunriseMillis) {
            val duhaStartMillis = sunriseMillis + 30 * 60 * 1000L
            val mins = ((duhaStartMillis - nowMillis) / 60000).coerceAtLeast(1)
            val timeStr = if (mins >= 60) "Begins in ${mins / 60}h ${mins % 60}m" else "Begins in $mins mins"
            return NextOpportunityItem(
                title = "Duha Prayer",
                subtitle = "Voluntary Morning Prayer",
                timeFormatted = timeStr,
                actionText = "View Prayer",
                actionType = RightNowActionType.VIEW_PRAYER
            )
        }

        // 2. Sunrise to Ishraq (~18 min post sunrise): Ishraq Window is Right Now -> Next is Duha Prayer
        val ishraqStart = sunriseMillis + 18 * 60 * 1000L
        if (sunriseMillis > 0 && nowMillis in sunriseMillis until ishraqStart) {
            val duhaStartMillis = sunriseMillis + 30 * 60 * 1000L
            val mins = ((duhaStartMillis - nowMillis) / 60000).coerceAtLeast(1)
            return NextOpportunityItem(
                title = "Duha Prayer",
                subtitle = "Voluntary Morning Prayer",
                timeFormatted = "Begins in $mins mins",
                actionText = "View Prayer",
                actionType = RightNowActionType.VIEW_PRAYER
            )
        }

        // 3. During Duha window: Duha Prayer Window is Right Now -> Next is Dhuhr Prayer
        val duhaEnd = dhuhrMillis - 15 * 60 * 1000L
        if (ishraqStart > 0 && duhaEnd > ishraqStart && nowMillis in ishraqStart until duhaEnd) {
            return NextOpportunityItem(
                title = "Dhuhr Prayer",
                subtitle = "Obligatory Noon Prayer",
                timeFormatted = dhuhr?.timeFormatted ?: "",
                actionText = "View Prayer",
                actionType = RightNowActionType.VIEW_PRAYER
            )
        }

        // 4. Pre-Dhuhr & Dhuhr window
        if (dhuhrMillis > 0 && asrMillis > 0 && nowMillis in duhaEnd until asrMillis) {
            return NextOpportunityItem(
                title = "Asr Prayer",
                subtitle = "Obligatory Afternoon Prayer",
                timeFormatted = asr?.timeFormatted ?: "",
                actionText = "View Prayer",
                actionType = RightNowActionType.VIEW_PRAYER
            )
        }

        // 5. Post-Asr: Evening Adhkar is active in Right Now -> Next is Maghrib Prayer
        if (asrMillis > 0 && maghribMillis > 0 && nowMillis in asrMillis until maghribMillis) {
            return NextOpportunityItem(
                title = "Maghrib Prayer",
                subtitle = "Obligatory Sunset Prayer",
                timeFormatted = maghrib?.timeFormatted ?: "",
                actionText = "View Prayer",
                actionType = RightNowActionType.VIEW_PRAYER
            )
        }

        // 6. Post-Maghrib: Post-Maghrib Window is active in Right Now -> Next is Isha Prayer
        val ishaMillis = isha?.timeMillis ?: 0L
        if (maghribMillis > 0 && ishaMillis > 0 && nowMillis in maghribMillis until ishaMillis) {
            return NextOpportunityItem(
                title = "Isha Prayer",
                subtitle = "Obligatory Night Prayer",
                timeFormatted = isha?.timeFormatted ?: "",
                actionText = "View Prayer",
                actionType = RightNowActionType.VIEW_PRAYER
            )
        }

        // 7. Night time before & during Tahajjud (uses Maghrib -> next Fajr window)
        val tahajjudWindow = PrayerCalc.calculateTahajjudWindow(fardPrayers, is24Hour, nowMillis)
        if (tahajjudWindow != null) {
            val nightStart = if (ishaMillis > 0 && nowMillis >= tahajjudWindow.ishaMillis) {
                tahajjudWindow.ishaMillis
            } else {
                tahajjudWindow.maghribMillis
            }
            if (nowMillis in nightStart until tahajjudWindow.startMillis) {
                val mins = ((tahajjudWindow.startMillis - nowMillis) / 60000).coerceAtLeast(1)
                val hours = mins / 60
                val remMins = mins % 60
                val timeStr = if (hours > 0) "Begins in ${hours}h ${remMins}m" else "Begins in ${remMins}m"

                return NextOpportunityItem(
                    title = "Tahajjud Window",
                    subtitle = "Last Third of the Night",
                    timeFormatted = timeStr,
                    actionText = "View Prayer",
                    actionType = RightNowActionType.VIEW_PRAYER
                )
            } else if (tahajjudWindow.isCurrent) {
                // 8. During Tahajjud window: Tahajjud is active in Right Now -> Next is Fajr Prayer
                return NextOpportunityItem(
                    title = "Fajr Prayer",
                    subtitle = "Obligatory Dawn Prayer",
                    timeFormatted = tahajjudWindow.endFormatted,
                    actionText = "View Prayer",
                    actionType = RightNowActionType.VIEW_PRAYER
                )
            }
        }

        return null
    }

    private fun computeMoment(
        fardPrayers: List<PrayerItem>,
        nowMillis: Long
    ): FiveLightMoment? {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)

        // Friday (Jumu'ah)
        if (dayOfWeek == Calendar.FRIDAY) {
            return FiveLightMoment(
                title = "Jumu'ah Mubarak",
                message = "It's Friday, a day of blessings. Remember to recite Surah Al-Kahf and send Salawat upon the Prophet ﷺ.",
                tag = "Friday",
                actionText = "Open Quran",
                actionType = RightNowActionType.OPEN_QURAN
            )
        }

        val maghrib = fardPrayers.find { it.name == PrayerName.MAGHRIB }
        val isha = fardPrayers.find { it.name == PrayerName.ISHA }
        val fajr = fardPrayers.find { it.name == PrayerName.FAJR }

        val maghribMillis = maghrib?.timeMillis ?: 0L
        val ishaMillis = isha?.timeMillis ?: 0L
        val fajrMillis = fajr?.timeMillis ?: 0L

        // Post-Maghrib quiet moment
        if (maghribMillis > 0 && ishaMillis > 0 && nowMillis in maghribMillis until ishaMillis) {
            return FiveLightMoment(
                title = "A Quiet Evening Moment",
                message = "Maghrib has entered. Take a few peaceful moments for dhikr and reflection before continuing your evening.",
                tag = "Evening Dhikr",
                actionText = "Open Tasbeeh",
                actionType = RightNowActionType.OPEN_ADHKAR
            )
        }

        // Post-Fajr Morning Barakah
        if (fajrMillis > 0 && nowMillis in fajrMillis until fajrMillis + 90 * 60 * 1000L) {
            return FiveLightMoment(
                title = "Morning Barakah",
                message = "The early morning hours carry special barakah. Begin your day with morning adhkar and intention.",
                tag = "Morning Remembrance",
                actionText = "Open Adhkar",
                actionType = RightNowActionType.OPEN_ADHKAR
            )
        }

        return null
    }

    private fun computeCalendarMoment(hijriDate: HijriDate): CalendarEventMoment? {
        val events = HijriCalc.KEY_ISLAMIC_EVENTS
        val todayEvent = events.find {
            (it.hijriMonthNumber == hijriDate.monthNumber || it.hijriMonthName == hijriDate.monthName) && it.hijriDay == hijriDate.day
        }

        if (todayEvent != null) {
            return CalendarEventMoment(
                eventTitle = todayEvent.title,
                arabicTitle = todayEvent.arabicTitle,
                description = todayEvent.description,
                isToday = true
            )
        }

        // Check if Ramadan
        if (hijriDate.monthNumber == 9) {
            val isLastTen = hijriDate.day >= 21
            val desc = if (isLastTen) {
                "The blessed last ten nights of Ramadan. A time to seek Laylat al-Qadr with prayer and recitation."
            } else {
                "Ramadan Mubarak. A month of fasting, Quran recitation, and elevated worship."
            }
            return CalendarEventMoment(
                eventTitle = if (isLastTen) "Last 10 Nights of Ramadan" else "Ramadan Mubarak",
                arabicTitle = "شهر رمضان المبارك",
                description = desc,
                isToday = true
            )
        }

        return null
    }

    private fun computeWeeklyOverview(
        fardPrayers: List<PrayerItem>,
        weeklyLogsMap: Map<String, PrayerLogEntity>,
        nowMillis: Long,
        prayerDayDateString: String = ""
    ): WeeklyWorshipOverview {
        val anchorDate = try {
            if (prayerDayDateString.isNotBlank()) {
                java.time.LocalDate.parse(prayerDayDateString)
            } else {
                java.time.Instant.ofEpochMilli(nowMillis)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
            }
        } catch (_: Exception) {
            java.time.Instant.ofEpochMilli(nowMillis)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
        }

        val daysFromMonday = anchorDate.dayOfWeek.value - java.time.DayOfWeek.MONDAY.value
        val mondayDate = anchorDate.minusDays(daysFromMonday.toLong())
        val todayStr = anchorDate.toString()
        val days = mutableListOf<DayWorshipState>()

        val fajrTime = fardPrayers.find { it.name == PrayerName.FAJR }?.timeMillis
        val dhuhrTime = fardPrayers.find { it.name == PrayerName.DHUHR }?.timeMillis
        val asrTime = fardPrayers.find { it.name == PrayerName.ASR }?.timeMillis
        val maghribTime = fardPrayers.find { it.name == PrayerName.MAGHRIB }?.timeMillis
        val ishaTime = fardPrayers.find { it.name == PrayerName.ISHA }?.timeMillis

        for (i in 0 until 7) {
            val dayDate = mondayDate.plusDays(i.toLong())
            val dateStr = dayDate.toString()
            val dayName = when (dayDate.dayOfWeek) {
                java.time.DayOfWeek.MONDAY -> "M"
                java.time.DayOfWeek.TUESDAY -> "T"
                java.time.DayOfWeek.WEDNESDAY -> "W"
                java.time.DayOfWeek.THURSDAY -> "T"
                java.time.DayOfWeek.FRIDAY -> "F"
                java.time.DayOfWeek.SATURDAY -> "S"
                java.time.DayOfWeek.SUNDAY -> "S"
                null -> "M"
            }
            val log = weeklyLogsMap[dateStr]
            val isToday = dateStr == todayStr

            val fajrStatus = PrayerLogEntity.resolvePrayerStatus(log, PrayerName.FAJR, fajrTime, dateStr, todayStr, nowMillis)
            val dhuhrStatus = PrayerLogEntity.resolvePrayerStatus(log, PrayerName.DHUHR, dhuhrTime, dateStr, todayStr, nowMillis)
            val asrStatus = PrayerLogEntity.resolvePrayerStatus(log, PrayerName.ASR, asrTime, dateStr, todayStr, nowMillis)
            val maghribStatus = PrayerLogEntity.resolvePrayerStatus(log, PrayerName.MAGHRIB, maghribTime, dateStr, todayStr, nowMillis)
            val ishaStatus = PrayerLogEntity.resolvePrayerStatus(log, PrayerName.ISHA, ishaTime, dateStr, todayStr, nowMillis)

            days.add(
                DayWorshipState(
                    dayOfWeekName = dayName,
                    dateString = dateStr,
                    isToday = isToday,
                    fajrStatus = fajrStatus,
                    dhuhrStatus = dhuhrStatus,
                    asrStatus = asrStatus,
                    maghribStatus = maghribStatus,
                    ishaStatus = ishaStatus
                )
            )
        }

        return WeeklyWorshipOverview(days = days)
    }
}
