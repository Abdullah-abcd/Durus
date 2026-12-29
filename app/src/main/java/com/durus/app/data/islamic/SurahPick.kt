package com.durus.app.data.islamic

/**
 * Which video may be played as "surah n by this reciter". Strict on purpose: better to say "not found" than to play
 * an excerpt, another surah or another voice. It only reads titles, channel names and lengths: it does not hear the voice.
 */
object SurahPick {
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
            "تقليد|يقلد|تفسير|شرح|فوائد|فضل|قالون|ورش|شعبه|الدوري|السوسي|البزي|قنبل)(?![\\p{L}])",
    )

    /** « 1 - 57 » is a part of a surah; a date has a third number. */
    private val verses = Regex("(?<![\\d/-])(?<![\\d/-] )\\d{1,3} ?[-–—] ?\\d{1,3}(?! ?[-–—/]? ?\\d)")

    /** A recording from a prayer is often only a part: it must be long enough for a slow recitation. */
    private val prayer = Regex("(?<![\\p{L}])[وبل]?(?:ال|لل)?(صلاه|تراويح|تهجد|قيام|فجر|مغرب|عشاء|خسوف|كسوف)(?![\\p{L}])")

    fun normal(s: String): String = s.replace(Regex("[\u064B-\u065F\u0670\u0640]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
        .map { if (it.isDigit()) Character.digit(it, 10).digitToChar() else it }.joinToString("")

    private fun has(text: String, word: String) = Regex("(?<![\\p{L}])(?:ال)?${Regex.escape(word.removePrefix("ال"))}(?![\\p{L}])").containsMatchIn(text)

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
     * [surah] is the Arabic name of surah [n], [surahs] the 114 names. [reciter] null: a row of several voices,
     * no voice is promised. [all]: every reciter's Arabic name, [reciter] included.
     */
    fun accepts(title: String, channel: String, seconds: Long, n: Int, surahs: List<String>, reciter: String?, all: List<String>): Boolean {
        val w = words[n - 1]
        val t = normal(title)
        if (notWhole.containsMatchIn(t) || verses.containsMatchIn(t)) return false
        val fromPrayer = prayer.containsMatchIn(t.replace("سوره ${normal(surahs[n - 1])}", " "))
        val fastest = if (fromPrayer) 1.5 else if (w > 1000) 1.8 else 2.5
        if (seconds < w / fastest || seconds > w / 0.6 + 420) return false
        val name = Regex.escape(normal(surahs[n - 1]))
        val named = Regex("سوره\\s+$name(?![\\p{L}])").containsMatchIn(t) ||
            Regex("(?<![\\p{L}])$name\\s+كامله(?![\\p{L}])").containsMatchIn(t)
        if (!named || Regex("سوره(?![\\p{L}])").findAll(t).count() > 1) return false
        // « سورة البقرة وآل عمران », « سورة الضحى، والتين » are two surahs.
        val joined = surahs.indices.any { i ->
            i != n - 1 && Regex("(?<![\\p{L}])و ?${Regex.escape(normal(surahs[i]))}(?![\\p{L}])").containsMatchIn(t)
        }
        if (joined) return false
        if (reciter == null) return true
        val mine = keys(reciter, all)
        // Another reciter named in the title, alone or with him: we cannot say whose voice it is.
        val own = normal(reciter)
        val other = all.any { o -> o != reciter && keys(o, all).all { has(t, it) } && !keys(o, all).all { has(own, it) } }
        val c = normal(channel)
        return !other && (mine.all { has(t, it) } || mine.all { has(c, it) })
    }
}
