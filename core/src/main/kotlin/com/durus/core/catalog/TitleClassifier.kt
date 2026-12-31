package com.durus.core.catalog

import com.durus.core.text.TextNorm

/** What a video is. [code] is the "k" field of the catalogue. */
enum class VideoKind(val code: String) {
    LESSON("c"), RECITATION("r"), KHUTBA("p");

    companion object {
        fun of(code: String?): VideoKind? = entries.firstOrNull { it.code == code }
    }
}

/**
 * [sure] is false when nothing in the title tells what the video is: [kind] is then only the most likely.
 * [lesson] is null when the title gives no readable number.
 */
data class TitleInfo(val kind: VideoKind, val sure: Boolean, val book: KnownBook?, val lesson: Int?, val subjects: List<String>)

/** Sorts a video by its title alone, by rules. Raise [RULES] whenever a rule or the dictionary changes: the server then sorts again. */
object TitleClassifier {
    const val RULES = 1

    /** [channelName] only settles titles that say nothing ("الشيخ ماهر المعيقلي" on a channel of recitations). */
    fun classify(title: String, channelName: String? = null): TitleInfo {
        val folded = TextNorm.fold(title)
        val text = clean(folded)
        val (kind, sure) = kind(folded, text, channelName)
        if (kind == VideoKind.RECITATION) return TitleInfo(kind, sure, null, null, listOf(Subjects.RECITATION))
        val number = LessonNumber.find(text)
        val keys = TextNorm.keys(text)
        val mention = BookDictionary.find(keys, lesson = number.announced || bookContext.containsMatchIn(plain(text)))
        val around = if (mention == null) keys else keys.subList(0, mention.from) + keys.subList(mention.until, keys.size)
        val lesson = number.value?.takeIf { mention != null || number.announced }
        return TitleInfo(kind, sure, mention?.book, lesson, Subjects.detect(withoutSurahs(around), mention?.book))
    }

    // ---- kind -------------------------------------------------------------------------------------------------

    private val verse = Regex("﴿[^﴾]*﴾?")
    private const val DAY = "(?:يوم )?(?:ال)?(?:جمعه|سبت|احد|اثنين|ثلاثاء|اربعاء|خميس)"

    private val lessonSign = words(
        "شرح|بشرح|درس|الدرس|دروس|محاضره|المحاضره|فتوي|فتاوي|الفتاوي|تفسير|التفسير|حكم|ماحكم|احكام|سوال|السوال|اسيله|هل|ما معني|ما هي|ما هو|معني|" +
            "حديث|احاديث|كتاب|باب|التعليق|تعليق|فوايد|فايده|موعظه|قصه|لماذا|كيف|كيفيه|متي|بماذا|ماذا|لم|نصيحه|فضل|فضايل|اهميه|الفرق|شبهه|" +
            "المجلس|مجالس|تحذير|التحذير|تدبر|وقفات|وقفه|تاملات|لطايف|هدايات|الوصايا|وصايا|قواعد|مساله|برنامج|لقاء|كلمه (?:توجيهيه|موثره|عن|في|حول|بعنوان)|وصيه|خطا|اخطاء|بدعه|" +
            "explanation|tafsir|tafseer|interpretation|lesson|lessons|ruling|rulings|virtue|virtues|question|questions|meaning|benefits|" +
            "explication|cours|lecon|jugement|question|pourquoi|comment",
    )
    /** Only as first words: a translated verse contains them too. */
    private val asked = Regex("^(?:\\d+ )?(?:why|how|what|is|who|when|should|can|does|do|must)(?= )")
    private val khutba = words("خطبه|خطبتي|خطبتا|الخطبه|خطب|khutbah|khutba|khutab|friday sermon")
    private val question = words("هل|حكم|ماحكم|ما|كيف|متي|لماذا|اداب|اهميه|شرح|كتاب|when|why|is|what|ruling")
    private val recited = words(
        "تلاوه|تلاوات|لتلاوات|لتلاوه|بتلاوه|تلاوته|التلاوه|سوره|لسوره|سور|لسور|لسورتي|سورتي|سورتا|السوره|ايات|ما ?تيسر|ماتيسر|عشاييه|فجريه|فجريات|مغربيه|المصحف|مصحف|ختمه|الختمه|القاري|للقاري|بصوت|" +
            "ترتيل|تراتيل|يرتل|مرتل|المرتل|دعاء القنوت|القنوت|تكبيرات|التهجد|الشفع والوتر|خواتيم|" +
            "recitation|murattal|surah|surat|sourate|quran recitation|salaah|qiraat|taraweeh recitation",
    )
    /** A prayer that was filmed (its imam, its day, its night), not a lesson about prayer. */
    private val prayer = Regex(
        "(?:^| )صلاه (?:ال)?(?:فجر|مغرب|عشاء|تراويح|تهجد|قيام|جمعه|عيد|كسوف|خسوف|استسقاء)(?: [^ ]+)?(?: [^ ]+)? (?:من|في|ليله|الشيخ|للشيخ|لفضيله|لمعالي|اليوم|$DAY|\\d+)(?= |$)" +
            "|(?:^| )(?:فجر|مغرب|عشاء|ليله|تراويح|تهجد|قيام) (?:$DAY|ليله|\\d+)(?= |$)" +
            "|^صلاه (?:ال)?(?:فجر|مغرب|عشاء|تراويح|تهجد|قيام|جمعه)(?= |$)" +
            "|(?:^| )من (?:تهجد|تراويح|صلوات) " +
            "|(?:^| )(?:asr|fajr|isha|maghrib|dhuhr|zuhr|taraweeh) (?:salaah|salah|prayer)(?= |$)",
    )
    private val recitationChannel = words("تلاوات|تلاوه|القران الكريم|القران|المصحف|القاري|recitation|quran|quraan|elquraan|recitations")
    private val bookContext = words("شرح|كتاب|الكتاب|متن|التعليق|تعليق|قراءه|الدرس|درس|دروس|المجلس|باب|من كتاب|explanation|book|sharh|lesson|commentary")

    private fun words(alternatives: String) = Regex("(?:^| )(?:$alternatives)(?= |$)")
    private fun plain(folded: String) = notWord.replace(folded, " ").trim()
    private val notWord = Regex("[^\\p{L}\\p{N}]+")

    private fun kind(folded: String, cleaned: String, channelName: String?): Pair<VideoKind, Boolean> {
        // Words of a verse say nothing about the video; numbers of dates help to see a filmed prayer.
        val said = plain(verse.replace(folded, " "))
        val about = plain(cleaned.replace(verse, " "))
        val isRecited = recited.containsMatchIn(said) || prayer.containsMatchIn(said)
        return when {
            khutba.containsMatchIn(said) && !question.containsMatchIn(about) -> VideoKind.KHUTBA to true
            lessonSign.containsMatchIn(about) || asked.containsMatchIn(about) -> VideoKind.LESSON to true
            isRecited -> VideoKind.RECITATION to true
            folded.startsWith('﴿') -> VideoKind.RECITATION to true
            channelName != null && recitationChannel.containsMatchIn(TextNorm.normalize(channelName)) -> VideoKind.RECITATION to false
            else -> VideoKind.LESSON to false
        }
    }

    // ---- cleaning ---------------------------------------------------------------------------------------------

    private const val MONTH = "(?:محرم|المحرم|صفر|(?:ال)?ربيع (?:الاول|الاخر|الثاني|اول|ثاني)|(?:ال)?جماد[يه]? (?:الاولي|الاول|الاخره|الاخر|الثانيه|الثاني|اول|اخر|ثاني)|" +
        "رجب|شعبان|رمضان|شوال|ذو القعده|ذي القعده|ذو الحجه|ذي الحجه|muharram|safar|rabi [^ ]+|jumada [^ ]+|rajab|sha ?ban|ramadan|shawwal|dh?ual-hijjah|dhu al-[^ ]+)"
    private const val YEAR = "(?:1[34]\\d\\d|19\\d\\d|20\\d\\d)"
    private val dates = listOf(
        Regex("(?<!\\d)\\d{1,2} ?[-/. ] ?\\d{1,2} ?[-/. ] ?$YEAR(?!\\d)(?: ?(?:ه|م)(?!\\p{L}))?"),
        Regex("(?<!\\d)$YEAR ?[-/. ] ?\\d{1,2} ?[-/. ] ?\\d{1,2}(?!\\d)(?: ?(?:ه|م)(?!\\p{L}))?"),
        Regex("(?:ليله )?(?<!\\d)\\d{1,2} ?[-/]? ?#?(?:من )?(?:شهر )?$MONTH(?!\\p{L})(?: ?[-/]? ?$YEAR)?(?: ?ه(?!\\p{L}))?"),
        Regex("(?<!\\p{L})$MONTH[ (]+$YEAR\\)?(?: ?ه(?!\\p{L}))?"),
        Regex("(?:عام |سنه |لعام )?(?<!\\d)$YEAR ?(?:ه|هـ|م|ah|h)(?!\\p{L})"),
        Regex("(?:عام |سنه |لعام )$YEAR(?!\\d)"),
    )
    /** Politeness and titles of the speaker, whose words ("صلى", "الإسلام", "العلامة") are not about the subject. */
    private val honorifics = Regex(
        "صلي الله عليه (?:وعلي اله )?وسلم|عليه الصلاه والسلام|عليه السلام|رضي الله عنه[ما]?|رحمه الله(?: تعالي)?|حفظه الله(?: ورعاه)?|غفر الله (?:لنا وله|له)|وفقه الله|عز وجل|" +
            "شيخ الاسلام(?! ابن)|موقع التوحيد|كبار العلماء|مشروع كبار العلماء|senior scholars(?: project)?|may allah have mercy on him|peace be upon him",
    )

    private val numberBetweenBars = Regex("_(?=\\d)|(?<=\\d)_")

    private fun clean(folded: String): String {
        var s = numberBetweenBars.replace(folded, "|").replace('_', ' ').replace('#', ' ').replace(Regex(" +"), " ")
        dates.forEach { s = it.replace(s, " ") }
        return honorifics.replace(s, " ")
    }

    private val surahWords = setOf("سوره", "سورتي", "سور", "surah", "surat", "sura")

    /** "سورة القيامة" is not about the Last Day: the word after "surah" is a name. */
    private fun withoutSurahs(keys: List<String>): List<String> =
        keys.filterIndexed { i, _ -> i == 0 || keys[i - 1] !in surahWords }
}

/** The number of the lesson in a folded title without dates. */
internal object LessonNumber {
    /** [announced]: the title says it is a lesson ("الدرس الثاني", "3 of 20"), even without naming a book. */
    class Found(val value: Int?, val announced: Boolean)

    private const val N = "(\\d{1,4})(?!\\d)"
    private const val WORD = "(?:الدرس|درس|الحلقه|حلقه|المجلس|مجلس|المحاضره|محاضره|الشريط|شريط|اللقاء|lesson|lecture|part|session|episode|cours|lecon|partie)"

    private val afterWord = Regex("(?<!\\p{L})$WORD[^\\p{L}\\d]{0,4}(?:رقم)?[^\\p{L}\\d]{0,4}$N")
    private val outOf = Regex("(?<!\\d)$N ?(?:من|of|sur|/) ?\\d{1,4}(?!\\d)")
    private val braces = Regex("\\{\\{ ?$N ?\\}\\}")
    /** "9-25": lesson 9 of 25. */
    private val outOfDash = Regex("(?<=\\p{L} )$N ?- ?(\\d{1,3})(?= ?(?:- ?)?(?:[^\\d\\s-]|\$))")
    private val lonely = listOf(
        Regex("[(\\[«{] ?$N ?[)\\]»}]"),
        Regex("^[^\\p{L}\\d]*$N ?(?:[-|.:)/\\\\]|\$)"),
        Regex("[|/\\\\–—-] ?$N ?(?:[|/\\\\–—-]|\$)"),
        Regex("(?<=\\p{L}) $N ?(?:[|/\\\\–—-]|\$)"),
        Regex("^[^\\p{L}\\d]*$N (?=شرح|التعليق|قراءه|تفسير|explanation)"),
        Regex("[)\\]] ?$N ?(?:[|/\\\\–—-]|\$)"),
        Regex("(?<=\\p{L}) $N (?=كتاب|باب|الجزء|الشيخ|للشيخ|لفضيله)"),
        Regex("(?<!\\p{L})الجزء ?$N"),
    )
    /** Numbers of verses, nights, hadiths or pages are not lessons. */
    private val notLesson = Regex(
        "(?<!\\p{L})(?:حديث|الحديث|الاحاديث|احاديث|الايه|ايه|الايات|ايات|ليله|عام|سنه|ص|صفحه|سوره \\p{L}+|hadith|verse|verses|page) ?(?:رقم )?[(\\[]? ?\\d+(?: ?(?:-|–|الي|و|,|،) ?\\d+)*",
    )

    fun find(title: String): Found {
        val text = notLesson.replace(title, " ")
        val word = afterWord.find(text)
        if (word != null) return Found(number(word), true)
        ordinal(text, lessonOrdinal)?.let { return Found(it, true) }
        outOf.find(text)?.takeIf { it.groupValues[1].toInt() > 0 && !Regex("(?:الي|من|الايه) ?$").containsMatchIn(text.substring(0, it.range.first)) }
            ?.let { return Found(number(it), true) }
        braces.find(text)?.let { return Found(number(it), false) }
        outOfDash.find(text)?.takeIf { it.groupValues[1].toInt() <= it.groupValues[2].toInt() }?.let { return Found(number(it), false) }
        for (pattern in lonely) pattern.findAll(text).firstNotNullOfOrNull(::number)?.let { return Found(it, false) }
        return Found(ordinal(text, partOrdinal), false)
    }

    /** Years left alone in a title are not lessons. */
    private fun number(m: MatchResult): Int? = m.groupValues[1].toInt().takeIf { it in 1..1299 }

    private val units = mapOf(
        "الاول" to 1, "الاولي" to 1, "الثاني" to 2, "الثانيه" to 2, "الثالث" to 3, "الثالثه" to 3, "الرابع" to 4, "الرابعه" to 4,
        "الخامس" to 5, "الخامسه" to 5, "السادس" to 6, "السادسه" to 6, "السابع" to 7, "السابعه" to 7, "الثامن" to 8, "الثامنه" to 8,
        "التاسع" to 9, "التاسعه" to 9, "العاشر" to 10, "العاشره" to 10, "الحادي" to 1, "الحاديه" to 1,
    )
    private val tens = mapOf(
        "العشرون" to 20, "العشرين" to 20, "الثلاثون" to 30, "الثلاثين" to 30, "الاربعون" to 40, "الاربعين" to 40, "الخمسون" to 50, "الخمسين" to 50,
        "الستون" to 60, "الستين" to 60, "السبعون" to 70, "السبعين" to 70, "الثمانون" to 80, "الثمانين" to 80, "التسعون" to 90, "التسعين" to 90,
    )
    private val hundreds = mapOf("الماءه" to 100, "المايه" to 100, "الميه" to 100, "المايتين" to 200, "الميتين" to 200)
    private val lessonOrdinal = Regex("(?<!\\p{L})$WORD ((?:\\p{L}+ ?){1,5})")
    /** "Part two" is often a part of one lesson: any number of the title comes first. */
    private val partOrdinal = Regex("(?<!\\p{L})الجزء ((?:\\p{L}+ ?){1,5})")

    /** "الدرس الخامس والثلاثون" = 35, "المجلس السادس عشر" = 16. */
    private fun ordinal(text: String, start: Regex): Int? {
        for (m in start.findAll(text)) {
            var total = 0
            var seen = false
            for (w in m.groupValues[1].trim().split(' ')) {
                val bare = if (w.length > 4 && w.startsWith("وال")) w.substring(1) else w
                val value = when {
                    bare == "عشر" || bare == "عشره" -> if (seen && total % 100 in 1..9) 10 else null
                    bare == "بعد" && seen -> 0
                    seen && bare == w && bare in units -> null // "الدرس الثاني الثالث": two numbers, the first counts
                    else -> units[bare] ?: tens[bare] ?: hundreds[bare]
                } ?: break
                total += value
                seen = true
            }
            if (seen && total > 0) return total
        }
        return null
    }
}
