package com.example.data.mushaf

import androidx.compose.runtime.Immutable

/**
 * First-ayah boundary reference (surah:ayah) compared numerically by surah, then ayah.
 */
@Immutable
data class AyahPosition(
    val surah: Int,
    val ayah: Int
) : Comparable<AyahPosition> {
    override fun compareTo(other: AyahPosition): Int {
        val bySurah = surah.compareTo(other.surah)
        return if (bySurah != 0) bySurah else ayah.compareTo(other.ayah)
    }

    override fun toString(): String = "$surah:$ayah"
}

/**
 * Authoritative Juz (30) and Rub al-Hizb (240 quarters; 4 per Hizb) start boundaries as surah:ayah pairs.
 */
object MushafJuzHizbData {

    val JUZ_STARTS: List<AyahPosition> = listOf(
        AyahPosition(1, 1),
        AyahPosition(2, 142),
        AyahPosition(2, 253),
        AyahPosition(3, 93),
        AyahPosition(4, 24),
        AyahPosition(4, 148),
        AyahPosition(5, 82),
        AyahPosition(6, 111),
        AyahPosition(7, 88),
        AyahPosition(8, 41),
        AyahPosition(9, 93),
        AyahPosition(11, 6),
        AyahPosition(12, 53),
        AyahPosition(15, 1),
        AyahPosition(17, 1),
        AyahPosition(18, 75),
        AyahPosition(21, 1),
        AyahPosition(23, 1),
        AyahPosition(25, 21),
        AyahPosition(27, 56),
        AyahPosition(29, 46),
        AyahPosition(33, 31),
        AyahPosition(36, 28),
        AyahPosition(39, 32),
        AyahPosition(41, 47),
        AyahPosition(46, 1),
        AyahPosition(51, 31),
        AyahPosition(58, 1),
        AyahPosition(67, 1),
        AyahPosition(78, 1)
    )

    val RUB_STARTS: List<AyahPosition> = listOf(
        // Hizb 1 (q 1..4)
        AyahPosition(1, 1), AyahPosition(2, 26), AyahPosition(2, 44), AyahPosition(2, 60),
        // Hizb 2 (q 5..8)
        AyahPosition(2, 75), AyahPosition(2, 92), AyahPosition(2, 106), AyahPosition(2, 124),
        // Hizb 3 (q 9..12)
        AyahPosition(2, 142), AyahPosition(2, 158), AyahPosition(2, 177), AyahPosition(2, 189),
        // Hizb 4 (q 13..16)
        AyahPosition(2, 203), AyahPosition(2, 219), AyahPosition(2, 233), AyahPosition(2, 243),
        // Hizb 5 (q 17..20)
        AyahPosition(2, 253), AyahPosition(2, 263), AyahPosition(2, 272), AyahPosition(2, 283),
        // Hizb 6 (q 21..24)
        AyahPosition(3, 15), AyahPosition(3, 33), AyahPosition(3, 52), AyahPosition(3, 75),
        // Hizb 7 (q 25..28)
        AyahPosition(3, 93), AyahPosition(3, 113), AyahPosition(3, 133), AyahPosition(3, 153),
        // Hizb 8 (q 29..32)
        AyahPosition(3, 171), AyahPosition(3, 186), AyahPosition(4, 1), AyahPosition(4, 12),
        // Hizb 9 (q 33..36)
        AyahPosition(4, 24), AyahPosition(4, 36), AyahPosition(4, 58), AyahPosition(4, 74),
        // Hizb 10 (q 37..40)
        AyahPosition(4, 88), AyahPosition(4, 100), AyahPosition(4, 114), AyahPosition(4, 135),
        // Hizb 11 (q 41..44)
        AyahPosition(4, 148), AyahPosition(4, 163), AyahPosition(5, 1), AyahPosition(5, 12),
        // Hizb 12 (q 45..48)
        AyahPosition(5, 27), AyahPosition(5, 41), AyahPosition(5, 51), AyahPosition(5, 67),
        // Hizb 13 (q 49..52)
        AyahPosition(5, 82), AyahPosition(5, 97), AyahPosition(5, 109), AyahPosition(6, 13),
        // Hizb 14 (q 53..56)
        AyahPosition(6, 36), AyahPosition(6, 59), AyahPosition(6, 74), AyahPosition(6, 95),
        // Hizb 15 (q 57..60)
        AyahPosition(6, 111), AyahPosition(6, 127), AyahPosition(6, 141), AyahPosition(6, 151),
        // Hizb 16 (q 61..64)
        AyahPosition(7, 1), AyahPosition(7, 31), AyahPosition(7, 47), AyahPosition(7, 65),
        // Hizb 17 (q 65..68)
        AyahPosition(7, 88), AyahPosition(7, 117), AyahPosition(7, 142), AyahPosition(7, 156),
        // Hizb 18 (q 69..72)
        AyahPosition(7, 171), AyahPosition(7, 189), AyahPosition(8, 1), AyahPosition(8, 22),
        // Hizb 19 (q 73..76)
        AyahPosition(8, 41), AyahPosition(8, 61), AyahPosition(9, 1), AyahPosition(9, 19),
        // Hizb 20 (q 77..80)
        AyahPosition(9, 34), AyahPosition(9, 46), AyahPosition(9, 60), AyahPosition(9, 75),
        // Hizb 21 (q 81..84)
        AyahPosition(9, 93), AyahPosition(9, 111), AyahPosition(9, 122), AyahPosition(10, 11),
        // Hizb 22 (q 85..88)
        AyahPosition(10, 26), AyahPosition(10, 53), AyahPosition(10, 71), AyahPosition(10, 90),
        // Hizb 23 (q 89..92)
        AyahPosition(11, 6), AyahPosition(11, 24), AyahPosition(11, 41), AyahPosition(11, 61),
        // Hizb 24 (q 93..96)
        AyahPosition(11, 84), AyahPosition(11, 108), AyahPosition(12, 7), AyahPosition(12, 30),
        // Hizb 25 (q 97..100)
        AyahPosition(12, 53), AyahPosition(12, 77), AyahPosition(12, 101), AyahPosition(13, 5),
        // Hizb 26 (q 101..104)
        AyahPosition(13, 19), AyahPosition(13, 35), AyahPosition(14, 10), AyahPosition(14, 28),
        // Hizb 27 (q 105..108)
        AyahPosition(15, 1), AyahPosition(15, 49), AyahPosition(16, 1), AyahPosition(16, 30),
        // Hizb 28 (q 109..112)
        AyahPosition(16, 51), AyahPosition(16, 75), AyahPosition(16, 90), AyahPosition(16, 111),
        // Hizb 29 (q 113..116)
        AyahPosition(17, 1), AyahPosition(17, 23), AyahPosition(17, 50), AyahPosition(17, 70),
        // Hizb 30 (q 117..120)
        AyahPosition(17, 99), AyahPosition(18, 17), AyahPosition(18, 32), AyahPosition(18, 51),
        // Hizb 31 (q 121..124)
        AyahPosition(18, 75), AyahPosition(18, 99), AyahPosition(19, 22), AyahPosition(19, 59),
        // Hizb 32 (q 125..128)
        AyahPosition(20, 1), AyahPosition(20, 55), AyahPosition(20, 83), AyahPosition(20, 111),
        // Hizb 33 (q 129..132)
        AyahPosition(21, 1), AyahPosition(21, 29), AyahPosition(21, 51), AyahPosition(21, 83),
        // Hizb 34 (q 133..136)
        AyahPosition(22, 1), AyahPosition(22, 19), AyahPosition(22, 38), AyahPosition(22, 60),
        // Hizb 35 (q 137..140)
        AyahPosition(23, 1), AyahPosition(23, 36), AyahPosition(23, 75), AyahPosition(24, 1),
        // Hizb 36 (q 141..144)
        AyahPosition(24, 21), AyahPosition(24, 35), AyahPosition(24, 53), AyahPosition(25, 1),
        // Hizb 37 (q 145..148)
        AyahPosition(25, 21), AyahPosition(25, 53), AyahPosition(26, 1), AyahPosition(26, 52),
        // Hizb 38 (q 149..152)
        AyahPosition(26, 111), AyahPosition(26, 181), AyahPosition(27, 1), AyahPosition(27, 27),
        // Hizb 39 (q 153..156)
        AyahPosition(27, 56), AyahPosition(27, 82), AyahPosition(28, 12), AyahPosition(28, 29),
        // Hizb 40 (q 157..160)
        AyahPosition(28, 51), AyahPosition(28, 76), AyahPosition(29, 1), AyahPosition(29, 26),
        // Hizb 41 (q 161..164)
        AyahPosition(29, 46), AyahPosition(30, 1), AyahPosition(30, 31), AyahPosition(30, 54),
        // Hizb 42 (q 165..168)
        AyahPosition(31, 22), AyahPosition(32, 11), AyahPosition(33, 1), AyahPosition(33, 18),
        // Hizb 43 (q 169..172)
        AyahPosition(33, 31), AyahPosition(33, 51), AyahPosition(33, 60), AyahPosition(34, 10),
        // Hizb 44 (q 173..176)
        AyahPosition(34, 24), AyahPosition(34, 46), AyahPosition(35, 15), AyahPosition(35, 41),
        // Hizb 45 (q 177..180)
        AyahPosition(36, 28), AyahPosition(36, 60), AyahPosition(37, 22), AyahPosition(37, 83),
        // Hizb 46 (q 181..184)
        AyahPosition(37, 145), AyahPosition(38, 21), AyahPosition(38, 52), AyahPosition(39, 8),
        // Hizb 47 (q 185..188)
        AyahPosition(39, 32), AyahPosition(39, 53), AyahPosition(40, 1), AyahPosition(40, 21),
        // Hizb 48 (q 189..192)
        AyahPosition(40, 41), AyahPosition(40, 66), AyahPosition(41, 9), AyahPosition(41, 25),
        // Hizb 49 (q 193..196)
        AyahPosition(41, 47), AyahPosition(42, 13), AyahPosition(42, 27), AyahPosition(42, 51),
        // Hizb 50 (q 197..200)
        AyahPosition(43, 24), AyahPosition(43, 57), AyahPosition(44, 17), AyahPosition(45, 12),
        // Hizb 51 (q 201..204)
        AyahPosition(46, 1), AyahPosition(46, 21), AyahPosition(47, 10), AyahPosition(47, 33),
        // Hizb 52 (q 205..208)
        AyahPosition(48, 18), AyahPosition(49, 1), AyahPosition(49, 14), AyahPosition(50, 27),
        // Hizb 53 (q 209..212)
        AyahPosition(51, 31), AyahPosition(52, 24), AyahPosition(53, 26), AyahPosition(54, 9),
        // Hizb 54 (q 213..216)
        AyahPosition(55, 1), AyahPosition(56, 1), AyahPosition(56, 75), AyahPosition(57, 16),
        // Hizb 55 (q 217..220)
        AyahPosition(58, 1), AyahPosition(58, 14), AyahPosition(59, 11), AyahPosition(60, 7),
        // Hizb 56 (q 221..224)
        AyahPosition(62, 1), AyahPosition(63, 4), AyahPosition(65, 1), AyahPosition(66, 1),
        // Hizb 57 (q 225..228)
        AyahPosition(67, 1), AyahPosition(68, 1), AyahPosition(69, 1), AyahPosition(70, 19),
        // Hizb 58 (q 229..232)
        AyahPosition(72, 1), AyahPosition(73, 20), AyahPosition(75, 1), AyahPosition(76, 19),
        // Hizb 59 (q 233..236)
        AyahPosition(78, 1), AyahPosition(80, 1), AyahPosition(82, 1), AyahPosition(84, 1),
        // Hizb 60 (q 237..240)
        AyahPosition(87, 1), AyahPosition(90, 1), AyahPosition(94, 1), AyahPosition(100, 9)
    )

    /** 60 Hizb starts derived from every 4th entry in [RUB_STARTS] (quarters 1, 5, 9, ...). */
    val HIZB_STARTS: List<AyahPosition> by lazy {
        RUB_STARTS.filterIndexed { index, _ -> index % 4 == 0 }
    }

    /** Returns the starting ayah for Hizb [hizbNumber] (1..60), i.e., quarter 1, 5, 9, ... */
    fun hizbStartAyah(hizbNumber: Int): AyahPosition {
        val safeHizb = hizbNumber.coerceIn(1, HIZB_STARTS.size)
        return RUB_STARTS[(safeHizb - 1) * 4]
    }

    /** Returns 1..30 for the Juz containing (surah, ayah). */
    fun juzForAyah(surah: Int, ayah: Int): Int {
        val target = AyahPosition(surah, ayah)
        var result = 1
        for (i in JUZ_STARTS.indices) {
            if (target >= JUZ_STARTS[i]) {
                result = i + 1
            } else {
                break
            }
        }
        return result
    }

    /** Returns 1..240 for the quarter (rub) containing (surah, ayah). */
    fun quarterForAyah(surah: Int, ayah: Int): Int {
        val target = AyahPosition(surah, ayah)
        var result = 1
        for (i in RUB_STARTS.indices) {
            if (target >= RUB_STARTS[i]) {
                result = i + 1
            } else {
                break
            }
        }
        return result
    }

    /** Returns 1..60 for the Hizb containing quarter [quarterIndex] (1..240). */
    fun hizbForQuarter(quarterIndex: Int): Int {
        val safeQ = quarterIndex.coerceIn(1, RUB_STARTS.size)
        return ((safeQ - 1) / 4) + 1
    }

    /**
     * Formats quarter index q (1..240):
     * - (q-1) % 4 == 0 -> "Hizb N"
     * - (q-1) % 4 == 1 -> "¼ Hizb N"
     * - (q-1) % 4 == 2 -> "½ Hizb N"
     * - (q-1) % 4 == 3 -> "¾ Hizb N"
     */
    fun hizbQuarterLabel(quarterIndex: Int): String {
        val safeQ = quarterIndex.coerceIn(1, RUB_STARTS.size)
        val hizb = hizbForQuarter(safeQ)
        return when ((safeQ - 1) % 4) {
            1 -> "¼ Hizb $hizb"
            2 -> "½ Hizb $hizb"
            3 -> "¾ Hizb $hizb"
            else -> "Hizb $hizb"
        }
    }

    /** Returns 1..60 for the Hizb containing (surah, ayah). */
    fun hizbForAyah(surah: Int, ayah: Int): Int = hizbForQuarter(quarterForAyah(surah, ayah))

    /** Returns the first AYAH word reference on [pageData], skipping surah_name and basmallah lines. */
    fun firstAyahOfPage(pageData: MushafPageData?): AyahPosition? {
        if (pageData == null) return null
        for (line in pageData.lines) {
            if (line.type != MushafLineType.AYAH) continue
            for (word in line.words) {
                if (word.surah > 0 && word.ayah > 0) {
                    return AyahPosition(word.surah, word.ayah)
                }
            }
        }
        return null
    }

    fun juzForPage(pageData: MushafPageData?): Int {
        val first = firstAyahOfPage(pageData) ?: return 1
        return juzForAyah(first.surah, first.ayah)
    }

    fun quarterForPage(pageData: MushafPageData?): Int {
        val first = firstAyahOfPage(pageData) ?: return 1
        return quarterForAyah(first.surah, first.ayah)
    }

    fun hizbForPage(pageData: MushafPageData?): Int = hizbForQuarter(quarterForPage(pageData))

    fun hizbQuarterLabelForPage(pageData: MushafPageData?): String =
        hizbQuarterLabel(quarterForPage(pageData))
}
