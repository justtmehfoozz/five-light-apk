package com.example.data.model

import androidx.compose.runtime.Immutable
import org.json.JSONObject

enum class AdhkarSession(val id: String, val label: String, val completedTitle: String) {
    MORNING("morning", "Morning", "Morning Adhkar Completed"),
    EVENING("evening", "Evening", "Evening Adhkar Completed");

    companion object {
        fun fromId(id: String?): AdhkarSession =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MORNING
    }
}

@Immutable
data class AdhkarVariant(
    val title: String? = null,
    val arabic: String? = null,
    val transliteration: String? = null,
    val translation: String? = null,
    val romanUrdu: String? = null,
    val repeatCount: Int? = null,
    val benefit: String? = null,
    val source: String? = null
)

@Immutable
data class AdhkarEntry(
    val id: String,
    val title: String,
    val sessions: Set<AdhkarSession>,
    val arabic: String,
    val transliteration: String = "",
    val translation: String = "",
    val romanUrdu: String = "",
    val repeatCount: Int = 1,
    val benefit: String = "",
    val source: String = "",
    val morningVariant: AdhkarVariant? = null,
    val eveningVariant: AdhkarVariant? = null
) {
    fun forSession(session: AdhkarSession): ResolvedAdhkar {
        val variant = when (session) {
            AdhkarSession.MORNING -> morningVariant
            AdhkarSession.EVENING -> eveningVariant
        }
        return ResolvedAdhkar(
            id = id,
            session = session,
            title = variant?.title ?: title,
            arabic = variant?.arabic ?: arabic,
            transliteration = variant?.transliteration ?: transliteration,
            translation = variant?.translation ?: translation,
            romanUrdu = variant?.romanUrdu ?: romanUrdu,
            repeatCount = variant?.repeatCount ?: repeatCount,
            benefit = variant?.benefit ?: benefit,
            source = variant?.source ?: source
        )
    }

    fun matchesTitle(queryTitle: String): Boolean {
        return title.equals(queryTitle, ignoreCase = true) ||
            morningVariant?.title?.equals(queryTitle, ignoreCase = true) == true ||
            eveningVariant?.title?.equals(queryTitle, ignoreCase = true) == true
    }
}

@Immutable
data class ResolvedAdhkar(
    val id: String,
    val session: AdhkarSession,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val romanUrdu: String,
    val repeatCount: Int,
    val benefit: String,
    val source: String
) {
    fun translationFor(selectedTranslation: QuranTranslation): String =
        if (selectedTranslation == QuranTranslation.ROMAN_URDU && romanUrdu.isNotBlank()) {
            romanUrdu
        } else {
            translation
        }
}

/**
 * Single canonical list of Daily Adhkar. Shared items are stored once; session-specific text,
 * benefit, or source overrides live inside morningVariant / eveningVariant.
 *
 * Existing Arabic, transliteration, translation, repeat counts, benefits, and sources are
 * preserved verbatim from the prior lists, with only Ayat al-Kursi's benefit and source updated
 * per explicit specification.
 */
object AdhkarData {

    private val BOTH_SESSIONS = setOf(AdhkarSession.MORNING, AdhkarSession.EVENING)
    private val MORNING_ONLY = setOf(AdhkarSession.MORNING)
    private val EVENING_ONLY = setOf(AdhkarSession.EVENING)

    val DAILY_ADHKAR: List<AdhkarEntry> = listOf(
        AdhkarEntry(
            id = "ayat_al_kursi",
            title = "Ayat al-Kursi (The Throne Verse)",
            sessions = BOTH_SESSIONS,
            arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            transliteration = "Allahu la ilaha illa Huwal-Hayyul-Qayyum. La ta'khudhuhu sinatun wa la nawm. Lahu ma fis-samawati wa ma fil-ard. Man dhal-ladhi yashfa'u 'indahu illa bi-idhnih. Ya'lamu ma bayna aydihim wa ma khalfahum, wa la yuhituna bi-shay'im-min 'ilmihi illa bima sha'. Wasi'a kursiyyuhus-samawati wal-ard, wa la ya'uduhu hifzuhuma, wa Huwal-'Aliyyul-'Azim.",
            translation = "Allah - there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great.",
            romanUrdu = "Allah woh zinda e javed (hamesha rehne wali) hasti hai, jo tamaam qayinaat ko sambhale huey hai, uske siwa koi khuda nahin hai, woh na sota hai aur na usey oung lagti hai, zameen aur asmaano mein jo kuch hai usi ka hai, kaun hai jo uski janaab mein uski ijazat ke bagair sifarish kar sakey? Jo kuch bandon ke saamne hai usey bhi woh jaanta hai aur jo kuch unsey ojhal hai ussey bhi woh waqif hai, aur uski maloomaat mein se koi cheez unki giraft e idraak mein nahin aa sakti illa yeh ke kisi cheez ka ilm woh khud hi unko dena chahey, uski hukumat asmaano aur zameen par chayi hui hai aur unki nigehbaani uske liye koi thaka dene wala kaam nahin hai, bas wahi ek buzurg o bartar zaat hai",
            repeatCount = 1,
            source = "Quran 2:255; virtue: Mustadrak al-Hakim, narration of Ubayy ibn Ka'b.",
            morningVariant = AdhkarVariant(
                benefit = "Whoever recites it in the morning is protected from the jinn until evening."
            ),
            eveningVariant = AdhkarVariant(
                benefit = "Whoever recites it in the evening is protected from the jinn until morning."
            )
        ),
        AdhkarEntry(
            id = "sayyid_al_istighfar",
            title = "Sayyid al-Istighfar (Master of Forgiveness)",
            sessions = BOTH_SESSIONS,
            arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            transliteration = "Allahumma Anta Rabbi la ilaha illa Ant, khalaqtani wa ana 'abduk, wa ana 'ala 'ahdika wa wa'dika mastata't, a'udhu bika min sharri ma sana't, abu'u laka bini'matika 'alay, wa abu'u bidhanbi faghfir li fa-innahu la yaghfirudh-dhunuba illa Ant.",
            translation = "O Allah, You are my Lord, there is no deity except You. You created me and I am Your servant, and I abide by Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favor upon me and I acknowledge my sin, so forgive me, for none forgives sins except You.",
            romanUrdu = "Ae Allah! Tu mera Rab hai, tere siwa koi mabood nahi. Tu ne mujhe paida kiya aur main tera banda hoon. Main apni taaqat ke mutabiq tere ahad aur waade par qaayam hoon. Maine jo kuch kiya uski burai se teri panah maangta hoon. Main apne upar teri nemat ka iqraar karta hoon aur apne gunah ka bhi iqraar karta hoon. Pas mujhe bakhsh de, kyunki tere siwa koi gunahon ko nahi bakhshta.",
            repeatCount = 1,
            source = "Sahih al-Bukhari 6306",
            morningVariant = AdhkarVariant(
                benefit = "Whoever recites this with conviction in the morning and dies that day will enter Paradise."
            ),
            eveningVariant = AdhkarVariant(
                benefit = "Whoever recites this with conviction in the evening and dies that night will enter Paradise."
            )
        ),
        AdhkarEntry(
            id = "protection_against_harm",
            title = "Protection Against All Harm",
            sessions = BOTH_SESSIONS,
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillahil-ladhi la yadurru ma'as-mihi shai'un fil-ardi wa la fis-sama'i, wa Huwas-Sami'ul-'Alim.",
            translation = "In the Name of Allah with Whose Name there is protection against every kind of harm in the earth or in the heaven, and He is the All-Hearing and All-Knowing.",
            romanUrdu = "Allah ke naam se, jiske naam ke saath zameen aur aasman mein koi cheez nuqsaan nahi pahuncha sakti, aur woh khoob sunne wala, khoob jaanne wala hai.",
            repeatCount = 3,
            source = "Sunan Abi Dawud 5088 & Jami' at-Tirmidhi 3388",
            morningVariant = AdhkarVariant(
                benefit = "Recited 3 times in the morning; nothing will harm the reciter until evening."
            ),
            eveningVariant = AdhkarVariant(
                benefit = "Recited 3 times in the evening; nothing will harm the reciter until morning."
            )
        ),
        AdhkarEntry(
            id = "gratitude_and_sovereignty",
            title = "Morning Gratitude & Sovereignty",
            sessions = BOTH_SESSIONS,
            arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
            transliteration = "Asbahna wa asbahal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in Qadir. Rabbi as'aluka khayra ma fi hadhal-yawmi wa khayra ma ba'dah, wa a'udhu bika min sharri ma fi hadhal-yawmi wa sharri ma ba'dah. Rabbi a'udhu bika minal-kasali wa su'il-kibar, Rabbi a'udhu bika min 'adhabin fin-nari wa 'adhabin fil-qabr.",
            translation = "We have reached the morning and at this very time unto Allah belongs all sovereignty, and all praise is for Allah. None has the right to be worshipped except Allah alone, with no partner. To Him belongs sovereignty and praise, and He is over all things Omnipotent. My Lord, I ask You for the good of this day and the good of what comes after it, and I seek refuge in You from the evil of this day and the evil of what comes after it. My Lord, I seek refuge in You from laziness and the misery of old age. My Lord, I seek refuge in You from punishment in the Fire and punishment in the grave.",
            romanUrdu = "Humne subah ki aur Allah ki saari badshahat ne bhi subah ki, aur tamam tareef Allah ke liye hai. Allah ke siwa koi mabood nahi, woh akela hai, uska koi shareek nahi. Usi ki badshahat hai, usi ke liye tareef hai, aur woh har cheez par qadir hai. Ae mere Rab! Main tujhse is din ki aur iske baad ki bhalai maangta hoon, aur is din ki aur iske baad ki burai se teri panah maangta hoon. Ae mere Rab! Main susti aur budhape ki kharabi se teri panah maangta hoon. Ae mere Rab! Main aag ke azaab aur qabr ke azaab se teri panah maangta hoon.",
            repeatCount = 1,
            source = "Sahih Muslim 2723",
            benefit = "Supplication for divine protection, guidance, and goodness throughout the day.",
            eveningVariant = AdhkarVariant(
                title = "Evening Gratitude & Sovereignty",
                arabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
                transliteration = "Amsayna wa amsal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa Huwa 'ala kulli shay'in Qadir. Rabbi as'aluka khayra ma fi hadhihil-laylati wa khayra ma ba'daha, wa a'udhu bika min sharri ma fi hadhihil-laylati wa sharri ma ba'daha. Rabbi a'udhu bika minal-kasali wa su'il-kibar, Rabbi a'udhu bika min 'adhabin fin-nari wa 'adhabin fil-qabr.",
                translation = "We have reached the evening and at this very time unto Allah belongs all sovereignty, and all praise is for Allah. None has the right to be worshipped except Allah alone, with no partner. To Him belongs sovereignty and praise, and He is over all things Omnipotent. My Lord, I ask You for the good of this night and the good of what comes after it, and I seek refuge in You from the evil of this night and the evil of what comes after it. My Lord, I seek refuge in You from laziness and the misery of old age. My Lord, I seek refuge in You from punishment in the Fire and punishment in the grave.",
                romanUrdu = "Humne shaam ki aur Allah ki saari badshahat ne bhi shaam ki, aur tamam tareef Allah ke liye hai. Allah ke siwa koi mabood nahi, woh akela hai, uska koi shareek nahi. Usi ki badshahat hai, usi ke liye tareef hai, aur woh har cheez par qadir hai. Ae mere Rab! Main tujhse is raat ki aur iske baad ki bhalai maangta hoon, aur is raat ki aur iske baad ki burai se teri panah maangta hoon. Ae mere Rab! Main susti aur budhape ki kharabi se teri panah maangta hoon. Ae mere Rab! Main aag ke azaab aur qabr ke azaab se teri panah maangta hoon.",
                benefit = "Supplication for divine protection, peace, and goodness throughout the night."
            )
        ),
        AdhkarEntry(
            id = "seeking_refuge_perfect_words",
            title = "Seeking Refuge in Perfect Words of Allah",
            sessions = EVENING_ONLY,
            arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A'udhu bikalimatil-lahit-tammati min sharri ma khalaq.",
            translation = "I seek refuge in the perfect words of Allah from the evil of that which He has created.",
            romanUrdu = "Main Allah ke mukammal kalimaat ki panah maangta hoon har us cheez ki burai se jo usne paida ki.",
            repeatCount = 3,
            source = "Jami' at-Tirmidhi 3604",
            benefit = "Whoever says it 3 times in the evening, no venomous sting will harm him that night."
        ),
        AdhkarEntry(
            id = "pleased_with_allah",
            title = "Pleased with Allah, Islam & the Prophet ﷺ",
            sessions = BOTH_SESSIONS,
            arabic = "رَضِيتُ بِاللَّهِ رَبًّـا وَبِالإِسْلَامِ دِينًـا وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّـا",
            transliteration = "Raditu billahi Rabban wa bil-Islami dinan wa bi-Muhammadin sallallahu 'alayhi wa sallama Nabiyya.",
            translation = "I am pleased with Allah as my Lord, with Islam as my religion, and with Muhammad ﷺ as my Prophet.",
            romanUrdu = "Main Allah ke Rab hone par, Islam ke deen hone par aur Muhammad sallallahu 'alayhi wa sallam ke Nabi hone par raazi hoon.",
            repeatCount = 3,
            source = "Jami' at-Tirmidhi 3389 & Sunan Abi Dawud 5072; grading differs.",
            morningVariant = AdhkarVariant(
                benefit = "Allah has promised to please whoever recites this 3 times in the morning."
            ),
            eveningVariant = AdhkarVariant(
                benefit = "Allah has promised to please whoever recites this 3 times in the evening."
            )
        ),
        AdhkarEntry(
            id = "hasbiyallah",
            title = "Sufficiency in Allah (Hasbiyallah)",
            sessions = BOTH_SESSIONS,
            arabic = "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ ۖ عَلَيْهِ تَوَكَّلْتُ ۖ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            transliteration = "Hasbiyallahu la ilaha illa Huwa, 'alayhi tawakkaltu wa Huwa Rabbul-'Arshil-'Azim.",
            translation = "Sufficient for me is Allah; there is no deity except Him. On Him I have relied, and He is the Lord of the Great Throne.",
            romanUrdu = "Mujhe Allah kaafi hai, uske siwa koi mabood nahi. Usi par maine bharosa kiya, aur woh Arsh-e-Azeem ka Rab hai.",
            repeatCount = 7,
            source = "Sunan Abi Dawud 5081, statement of Abu al-Darda (RA); grading differs.",
            benefit = "Whoever says it 7 times morning and evening, Allah will suffice him in what concerns him."
        ),
        AdhkarEntry(
            id = "glorification_by_creation",
            title = "Words of Glorification",
            sessions = MORNING_ONLY,
            arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ وَرِضَا نَفْسِهِ وَزِنَةَ عَرْشِهِ وَمِدَادَ كَلِمَاتِهِ",
            transliteration = "Subhanallahi wa bihamdihi, 'adada khalqihi, wa rida nafsihi, wa zinata 'arshihi, wa midada kalimatih.",
            translation = "Glory and praise be to Allah, as many as the number of His creation, as much as pleases Him, as heavy as His Throne, and as extensive as His words.",
            romanUrdu = "Allah paak hai aur usi ki tareef hai, uski makhlooq ki taadaad ke barabar, uski raza ke mutabiq, uske Arsh ke wazan ke barabar aur uske kalimaat ki siyahi ke barabar.",
            repeatCount = 3,
            source = "Sahih Muslim 2726",
            benefit = "The Prophet ﷺ taught that these words, said 3 times, outweigh a long morning of other remembrance."
        )
    )

    fun itemsForSession(session: AdhkarSession): List<ResolvedAdhkar> {
        return DAILY_ADHKAR
            .filter { session in it.sessions }
            .map { it.forSession(session) }
    }
}

@Immutable
data class AdhkarSessionProgress(
    val counts: Map<String, Int> = emptyMap(),
    val currentIndex: Int = 0
) {
    fun completedCount(items: List<ResolvedAdhkar>): Int =
        items.count { (counts[it.id] ?: 0) >= it.repeatCount }

    fun firstUnfinishedIndex(items: List<ResolvedAdhkar>): Int? {
        val idx = items.indexOfFirst { (counts[it.id] ?: 0) < it.repeatCount }
        return if (idx >= 0) idx else null
    }

    fun isAllComplete(items: List<ResolvedAdhkar>): Boolean =
        items.isNotEmpty() && items.all { (counts[it.id] ?: 0) >= it.repeatCount }

    fun toJson(): JSONObject = JSONObject().apply {
        put("currentIndex", currentIndex)
        put("counts", JSONObject().apply {
            counts.forEach { (k, v) -> put(k, v) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject?): AdhkarSessionProgress {
            if (obj == null) return AdhkarSessionProgress()
            val index = obj.optInt("currentIndex", 0).coerceAtLeast(0)
            val countsObj = obj.optJSONObject("counts")
            val map = mutableMapOf<String, Int>()
            if (countsObj != null) {
                val keys = countsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = countsObj.optInt(key, 0).coerceAtLeast(0)
                }
            }
            return AdhkarSessionProgress(counts = map, currentIndex = index)
        }
    }
}

@Immutable
data class AdhkarReaderPrefs(
    val arabicFontSizeSp: Float = DEFAULT_ARABIC_SIZE_SP,
    val showTransliteration: Boolean = true,
    val showTranslation: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("arabicFontSizeSp", arabicFontSizeSp.toDouble())
        put("showTransliteration", showTransliteration)
        put("showTranslation", showTranslation)
    }

    companion object {
        const val MIN_ARABIC_SIZE_SP = 20f
        const val MAX_ARABIC_SIZE_SP = 40f
        const val DEFAULT_ARABIC_SIZE_SP = 26f

        fun fromJson(obj: JSONObject?): AdhkarReaderPrefs {
            if (obj == null) return AdhkarReaderPrefs()
            return AdhkarReaderPrefs(
                arabicFontSizeSp = obj.optDouble("arabicFontSizeSp", DEFAULT_ARABIC_SIZE_SP.toDouble())
                    .toFloat()
                    .coerceIn(MIN_ARABIC_SIZE_SP, MAX_ARABIC_SIZE_SP),
                showTransliteration = obj.optBoolean("showTransliteration", true),
                showTranslation = obj.optBoolean("showTranslation", true)
            )
        }
    }
}

@Immutable
data class AdhkarPersistedState(
    val cycleKey: String = "",
    val lastSelectedSession: AdhkarSession = AdhkarSession.MORNING,
    val morning: AdhkarSessionProgress = AdhkarSessionProgress(),
    val evening: AdhkarSessionProgress = AdhkarSessionProgress(),
    val readerPrefs: AdhkarReaderPrefs = AdhkarReaderPrefs(),
    val updatedAt: Long = 0L
) {
    fun progressFor(session: AdhkarSession): AdhkarSessionProgress =
        when (session) {
            AdhkarSession.MORNING -> morning
            AdhkarSession.EVENING -> evening
        }

    fun withProgress(session: AdhkarSession, progress: AdhkarSessionProgress): AdhkarPersistedState =
        when (session) {
            AdhkarSession.MORNING -> copy(morning = progress)
            AdhkarSession.EVENING -> copy(evening = progress)
        }

    fun toJsonString(): String = JSONObject().apply {
        put("cycleKey", cycleKey)
        put("lastSelectedSession", lastSelectedSession.id)
        put("morning", morning.toJson())
        put("evening", evening.toJson())
        put("readerPrefs", readerPrefs.toJson())
        put("updatedAt", updatedAt)
    }.toString()

    companion object {
        fun fromJsonString(json: String?): AdhkarPersistedState {
            if (json.isNullOrBlank()) return AdhkarPersistedState()
            return try {
                val obj = JSONObject(json)
                AdhkarPersistedState(
                    cycleKey = obj.optString("cycleKey", ""),
                    lastSelectedSession = AdhkarSession.fromId(obj.optString("lastSelectedSession")),
                    morning = AdhkarSessionProgress.fromJson(obj.optJSONObject("morning")),
                    evening = AdhkarSessionProgress.fromJson(obj.optJSONObject("evening")),
                    readerPrefs = AdhkarReaderPrefs.fromJson(obj.optJSONObject("readerPrefs")),
                    updatedAt = obj.optLong("updatedAt", 0L)
                )
            } catch (_: Exception) {
                AdhkarPersistedState()
            }
        }
    }
}
