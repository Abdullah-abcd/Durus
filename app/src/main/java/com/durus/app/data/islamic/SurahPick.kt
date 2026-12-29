package com.durus.app.data.islamic

/**
 * Which video may be played as "surah n by this reciter". Strict on purpose: better to say "not found" than to play
 * an excerpt, another surah or another voice. It only reads titles, channel names and lengths: it does not hear the voice.
 */
object SurahPick {
    private val spelled by lazy { Surahs.names.map { normal(it.first) } }
    /** Words of each surah (Uthmani text, api.quran.com): they give the shortest length a whole surah can have. */
    private val words = intArrayOf(
        29, 6117, 3481, 3747, 2804, 3050, 3320, 1234, 2498, 1833, 1917, 1777,
        854, 830, 655, 1844, 1556, 1579, 961, 1335, 1169, 1274, 1050, 1316,
        893, 1318, 1151, 1430, 976, 817, 546, 372, 1287, 883, 775, 725,
        861, 733, 1172, 1219, 794, 860, 830, 346, 488, 643, 539, 560,
        347, 373, 360, 312, 360, 342, 351, 379, 574, 472, 445, 348,
        221, 175, 180, 241, 287, 249, 333, 300, 258, 217, 226, 285,
        199, 255, 164, 243, 181, 173, 179, 133, 104, 80, 169, 107,
        109, 61, 72, 92, 137, 82, 54, 71, 40, 27, 34, 72,
        30, 94, 36, 40, 36, 28, 14, 33, 23, 17, 25, 10,
        26, 19, 23, 15, 23, 20,
    )

    /** Excerpts, parts, two voices, imitations, lessons, and other readings than Hafs (they differ for a memoriser). */
    private val notWhole = Regex(
        "(?<![\\p{L}])[وبل]?(من سوره|اخر سوره|اول سوره|وسط سوره|فواتح|خاتمه|تيسر|مقطع|مقتطف|مقتطفات|ايه|الايه|ايات|الايات|اواخر|اوائل|خواتيم|خواتم|مطلع|بدايه|نهايه|" +
            "جزء|الجزء|ربع|الربع|حزب|الحزب|الشيخين|الشيخان|سورتي|سورتا|المعوذتين|والمعوذتين|" +
            "تقليد|يقلد|تفسير|شرح|فوائد|فضل|قالون|ورش|شعبه|الدوري|السوسي|البزي|قنبل|" +
            // A piece, a lesson, a repetition for memorising: not a recitation of the surah.
            "اجزاء|قسم|حلقه|الحلقه|حلقات|الحلقات|مقاطع|مرات|خطبه|درس|دروس|محاضره|وقفات|رقيه|مكرر|مكرره|تكرار|معلم|المعلم|اطفال|الاطفال|للاطفال|تعليم|سور|سورتين)(?![\\p{L}])|(?i)\\bpart\\b",
    )

    /** « 1 - 57 » is a part of a surah; a date has a third number. */
    private val verses = Regex("(?<![\\d/-])(?<![\\d/-] )\\d{1,3} ?(?:[-–—~]|الي) ?\\d{1,3}(?! ?[-–—/]? ?\\d)")
    /** « 286 آية » in a title that says it is complete is its length, not a part. */
    private val counted = Regex("\\d+ ?(?:ايه|ايات)(?![\\p{L}])")
    /** « وأول البقرة », « ج1 », « 1/2 », « (الأول) », « 10 x » : a part, two surahs, or a repetition. A date has three numbers. */
    private val pieces by lazy {
        Regex("(?<![\\p{L}])[وبل]?(?:اول|اخر|اواخر|اوائل|بدايه|نهايه) (?:${spelled.joinToString("|")})(?![\\p{L}])|" +
            "(?<![\\p{L}])ج ?\\d|[(\\[]\\s*(?:الاول|الاولي|الثاني|الثانيه|الثالث|الثالثه|الرابع|الرابعه)\\s*[)\\]]|\\d ?مره(?![\\p{L}])")
    }
    private val fraction = Regex("(?<![\\d/])([1-9]) ?/ ?([1-9])(?![\\d/])")
    /** Names that are also a man's name or a common word: alone after the surah, they prove nothing. */
    private val ordinary = setOf("محمد", "يوسف", "ابراهيم", "يونس", "هود", "نوح", "مريم", "لقمان", "طه", "ق", "ص", "الرحمن", "الملك", "الحج",
        "النور", "الفتح", "النصر", "التوبه", "الانسان", "الفجر", "العصر", "الجمعه")
    /** « سورة يس الرحمن الواقعة »: the surah names that follow one another, without « و » nor punctuation. */
    private val run by lazy {
        val one = "(?:${spelled.sortedByDescending { it.length }.joinToString("|")})(?![\\p{L}])"
        Regex("^(?:\\s+كامله)?((?:\\s+(?:سوره\\s+)?$one)+)")
    }
    private val nameIn by lazy { Regex("(?<![\\p{L}])(?:${spelled.sortedByDescending { it.length }.joinToString("|")})(?![\\p{L}])") }

    /** « (1) » after a title: one part of several, unless it is the number of the surah itself. */
    private val numbered = Regex("[(\\[]\\s*(\\d)\\s*[)\\]]")
    /** « … سورة الملك - القلم »: another surah set beside it, without the word « سورة » or « و ». */
    private val listed by lazy {
        spelled.map { Regex("^\\s*(?:كامله\\s*)?[،,+&|/\\-–—]\\s*(?:سوره\\s+)?$it(?=\\s*(?:$|[^\\p{L}\\s]|(?:الشيخ|للشيخ|القارئ|بصوت)))") }
    }

    /** A recording from a prayer is often only a part: it must be long enough for a slow recitation. */
    private val prayer = Regex("(?<![\\p{L}])[وبل]?(?:ال|لل)?(صلاه|تراويح|تهجد|قيام|فجر|مغرب|عشاء|خسوف|كسوف)(?![\\p{L}])")

    /** What may stand before a family name without being another man's given name. */
    private val honorifics = setOf("الشيخ", "للشيخ", "شيخ", "القارئ", "للقارئ", "قارئ", "المقرئ", "بصوت", "تلاوه", "الدكتور", "د", "فضيله", "الامام", "امام",
        "كامله", "كاملا", "كامل")
    private val token = Regex("\\p{L}+|[^\\p{L}\\s]+")
    private val abd = Regex("(?<![\\p{L}])عبد ")

    /**
     * Where [text] writes the family name of [reciter] (normal): is it him each time? A man of the same family who is
     * not offered must not pass. null: the family name is not there. An unknown word before it: not sure, so no.
     */
    private fun sameMan(text: String, reciter: String, surah: String): Boolean? {
        val name = abd.replace(reciter.trim(), "عبد").split(Regex("\\s+"))
        val family = name.last().removePrefix("ال")
        val words = token.findAll(abd.replace(text, "عبد")).map { it.value }.toList()
        val verdicts = words.indices.filter { words[it].removePrefix("ال") == family }.map { at ->
            var i = at - 1
            val before = mutableListOf<String>()
            while (i >= 0 && (words[i] == "بن" || words[i] == "ابن" || words[i] in name)) before += words[i--]
            val his = before.filter { it != "بن" && it != "ابن" }
            if (his.isNotEmpty()) name.first() in his
            else i < 0 || !words[i][0].isLetter() || words[i] in honorifics || words[i] == surah.substringAfterLast(' ')
        }
        return if (verdicts.isEmpty()) null else verdicts.all { it }
    }

    fun normal(s: String): String = s.replace(Regex("[\u064B-\u065F\u0670\u0640]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
        .map { if (it.isDigit()) Character.digit(it, 10).digitToChar() else it }.joinToString("")

    /* Made once: the page asks about every surah and every saved recitation. */
    private val known = java.util.concurrent.ConcurrentHashMap<String, Regex>()
    private fun has(text: String, word: String) = known.getOrPut(word) { Regex("(?<![\\p{L}])(?:ال)?${Regex.escape(word.removePrefix("ال"))}(?![\\p{L}])") }.containsMatchIn(text)
    private val named by lazy { spelled.map { Regex("سوره\\s+$it(?![\\p{L}])|(?<![\\p{L}])$it\\s+كامله(?![\\p{L}])") } }
    private val joined by lazy { spelled.map { Regex("(?<![\\p{L}])و ?$it(?![\\p{L}])") } }
    private val anySurah = Regex("سوره(?![\\p{L}])")
    private val completeWord = Regex("كامل")

    /** The whole surah [n] among [videos]: one that says « كاملة » first, then the longest. Null: none is surely it. */
    fun <T> longest(videos: List<T>, n: Int, reciter: String?, all: List<String>, title: (T) -> String, channel: (T) -> String, seconds: (T) -> Long): T? =
        videos.filter { accepts(title(it), channel(it), seconds(it), n, reciter, all) }
            .maxWithOrNull(compareBy<T> { completeWord.containsMatchIn(normal(title(it))) }.thenBy(seconds))

    /**
     * The words that name a reciter: the last word of his Arabic name, with the first one when another reciter
     * ends the same way. [all]: the Arabic names of every reciter offered.
     */
    fun keys(name: String, all: List<String>): List<String> {
        val parts = normal(name).trim().split(Regex("\\s+"))
        val shared = all.any { it != name && normal(it).trim().split(Regex("\\s+")).last() == parts.last() }
        return if (shared) listOf(parts.first(), parts.last()) else listOf(parts.last())
    }

    /**
     * Is this video the whole surah [n] (1-based) by [reciter] (his Arabic name)? null: a row of several voices,
     * no voice is promised. [all]: every reciter's Arabic name, [reciter] included.
     */
    fun accepts(title: String, channel: String, seconds: Long, n: Int, reciter: String?, all: List<String>): Boolean {
        val name = spelled[n - 1]
        var t = normal(title)
        // Cheap first: most titles are about something else.
        if (name !in t) return false
        val w = words[n - 1]
        if (completeWord.containsMatchIn(t)) t = counted.replace(t, " ")
        if (notWhole.containsMatchIn(t) || verses.containsMatchIn(t) || pieces.containsMatchIn(t)) return false
        if (fraction.findAll(t).any { it.groupValues[1].toInt() <= it.groupValues[2].toInt() }) return false
        if (numbered.findAll(t).any { Character.digit(it.groupValues[1][0], 10) != n }) return false
        val fromPrayer = prayer.containsMatchIn(t.replace("سوره $name", " "))
        val fastest = if (fromPrayer) 1.5 else if (w > 1000) 1.8 else 2.5
        if (seconds < w / fastest || seconds > w / 0.6 + 420) return false
        val said = named[n - 1].find(t) ?: return false
        if (anySurah.findAll(t).count() > 1) return false
        val rest = t.substring(said.range.last + 1)
        // « سورة البقرة وآل عمران », « سورة الضحى، والتين », « سورة الفرقان | الشعراء » are two surahs.
        if (spelled.indices.any { i -> i != n - 1 && (joined[i].containsMatchIn(t) || listed[i].containsMatchIn(rest)) }) return false
        val following = run.find(rest)?.groupValues?.get(1).orEmpty()
        if (nameIn.findAll(following).any { it.value != name && it.value !in ordinary }) return false
        if (reciter == null) return true
        val mine = keys(reciter, all)
        // Another reciter named in the title, alone or with him: we cannot say whose voice it is.
        val own = normal(reciter)
        val other = all.any { o -> o != reciter && keys(o, all).all { has(t, it) } && !keys(o, all).all { has(own, it) } }
        val c = normal(channel)
        // The title speaks first; the channel only when the title does not give the family name.
        return !other && (mine.all { has(t, it) } || mine.all { has(c, it) }) && (sameMan(t, own, name) ?: sameMan(c, own, name)) != false
    }
}
