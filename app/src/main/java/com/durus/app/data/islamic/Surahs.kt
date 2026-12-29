package com.durus.app.data.islamic

/** The 114 surahs: Arabic name and transliteration. */
object Surahs {
    val names: List<Pair<String, String>> = listOf(
        "الفاتحة" to "Al-Fatiha", "البقرة" to "Al-Baqara", "آل عمران" to "Al Imran", "النساء" to "An-Nisa", "المائدة" to "Al-Ma'ida",
        "الأنعام" to "Al-An'am", "الأعراف" to "Al-A'raf", "الأنفال" to "Al-Anfal", "التوبة" to "At-Tawba", "يونس" to "Yunus",
        "هود" to "Hud", "يوسف" to "Yusuf", "الرعد" to "Ar-Ra'd", "إبراهيم" to "Ibrahim", "الحجر" to "Al-Hijr",
        "النحل" to "An-Nahl", "الإسراء" to "Al-Isra", "الكهف" to "Al-Kahf", "مريم" to "Maryam", "طه" to "Ta-Ha",
        "الأنبياء" to "Al-Anbiya", "الحج" to "Al-Hajj", "المؤمنون" to "Al-Mu'minun", "النور" to "An-Nur", "الفرقان" to "Al-Furqan",
        "الشعراء" to "Ash-Shu'ara", "النمل" to "An-Naml", "القصص" to "Al-Qasas", "العنكبوت" to "Al-'Ankabut", "الروم" to "Ar-Rum",
        "لقمان" to "Luqman", "السجدة" to "As-Sajda", "الأحزاب" to "Al-Ahzab", "سبأ" to "Saba", "فاطر" to "Fatir",
        "يس" to "Ya-Sin", "الصافات" to "As-Saffat", "ص" to "Sad", "الزمر" to "Az-Zumar", "غافر" to "Ghafir",
        "فصلت" to "Fussilat", "الشورى" to "Ash-Shura", "الزخرف" to "Az-Zukhruf", "الدخان" to "Ad-Dukhan", "الجاثية" to "Al-Jathiya",
        "الأحقاف" to "Al-Ahqaf", "محمد" to "Muhammad", "الفتح" to "Al-Fath", "الحجرات" to "Al-Hujurat", "ق" to "Qaf",
        "الذاريات" to "Adh-Dhariyat", "الطور" to "At-Tur", "النجم" to "An-Najm", "القمر" to "Al-Qamar", "الرحمن" to "Ar-Rahman",
        "الواقعة" to "Al-Waqi'a", "الحديد" to "Al-Hadid", "المجادلة" to "Al-Mujadila", "الحشر" to "Al-Hashr", "الممتحنة" to "Al-Mumtahana",
        "الصف" to "As-Saff", "الجمعة" to "Al-Jumu'a", "المنافقون" to "Al-Munafiqun", "التغابن" to "At-Taghabun", "الطلاق" to "At-Talaq",
        "التحريم" to "At-Tahrim", "الملك" to "Al-Mulk", "القلم" to "Al-Qalam", "الحاقة" to "Al-Haqqa", "المعارج" to "Al-Ma'arij",
        "نوح" to "Nuh", "الجن" to "Al-Jinn", "المزمل" to "Al-Muzzammil", "المدثر" to "Al-Muddaththir", "القيامة" to "Al-Qiyama",
        "الإنسان" to "Al-Insan", "المرسلات" to "Al-Mursalat", "النبأ" to "An-Naba", "النازعات" to "An-Nazi'at", "عبس" to "'Abasa",
        "التكوير" to "At-Takwir", "الانفطار" to "Al-Infitar", "المطففين" to "Al-Mutaffifin", "الانشقاق" to "Al-Inshiqaq", "البروج" to "Al-Buruj",
        "الطارق" to "At-Tariq", "الأعلى" to "Al-A'la", "الغاشية" to "Al-Ghashiya", "الفجر" to "Al-Fajr", "البلد" to "Al-Balad",
        "الشمس" to "Ash-Shams", "الليل" to "Al-Layl", "الضحى" to "Ad-Duha", "الشرح" to "Ash-Sharh", "التين" to "At-Tin",
        "العلق" to "Al-'Alaq", "القدر" to "Al-Qadr", "البينة" to "Al-Bayyina", "الزلزلة" to "Az-Zalzala", "العاديات" to "Al-'Adiyat",
        "القارعة" to "Al-Qari'a", "التكاثر" to "At-Takathur", "العصر" to "Al-'Asr", "الهمزة" to "Al-Humaza", "الفيل" to "Al-Fil",
        "قريش" to "Quraysh", "الماعون" to "Al-Ma'un", "الكوثر" to "Al-Kawthar", "الكافرون" to "Al-Kafirun", "النصر" to "An-Nasr",
        "المسد" to "Al-Masad", "الإخلاص" to "Al-Ikhlas", "الفلق" to "Al-Falaq", "الناس" to "An-Nas",
    )

    private val typed = setOf("sourate", "sourat", "surah", "surat", "sura", "سورة", "سوره")
    private val searchable by lazy { names.map { (ar, latin) -> listOf(ar, latin, latin.replace(Regex("[ '-]"), "")) } }

    /** Surahs (1-based) for what was typed: a number, or a name in Arabic or Latin letters, near enough. */
    fun search(query: String): List<Int> {
        val q = com.durus.app.data.search.TextNorm.tokens(query).filter { it !in typed && it != "سوره" }.joinToString(" ")
        if (q.isEmpty()) return if (query.isBlank()) names.indices.map { it + 1 } else emptyList()
        q.toIntOrNull()?.let { n -> return names.indices.map { it + 1 }.filter { it.toString().startsWith(n.toString()) } }
        val words = com.durus.app.data.search.NameMatcher.words(q)
        // First letters only ("k", "al", or ص and ق, two whole names): the words that begin with them, whole names first.
        if (words.isEmpty()) {
            fun tokens(i: Int) = searchable[i].flatMap(com.durus.app.data.search.TextNorm::tokens)
                .flatMap { listOf(it, com.durus.app.data.search.TextNorm.stem(it)) }
            return names.indices.filter { i -> tokens(i).any { it.startsWith(q) } }.sortedBy { i -> if (q in tokens(i)) 0 else 1 }.map { it + 1 }
        }
        val found = names.indices.filter { com.durus.app.data.search.NameMatcher.matches(q, searchable[it]) }
        // Written the same way first, sound-alikes after.
        return found.sortedBy { i -> if (searchable[i].any { t -> com.durus.app.data.search.NameMatcher.words(t).any { it.startsWith(words[0]) } }) 0 else 1 }
            .map { it + 1 }
    }

    /*
     * Which video is surah [n], whole. A wrong surah or a piece of one would be served as if it were the surah, so a doubtful
     * title is refused: better « not found » than something else. Only the title is read, nothing of the sound.
     */

    private val marks = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private fun plain(text: String) = marks.replace(text, "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
    private val spelled by lazy { names.map { plain(it.first) } }
    private fun word(words: String) = Regex("(?<![\\p{L}])(?:[وبف]?(?:ال)?)(?:$words)(?![\\p{L}])")
    /** A piece, several surahs, teaching, repeating, or a talk about a surah. */
    private val refused by lazy {
        listOf(
            word("جزء|اجزاء|قسم|حلقه|مقطع|مقاطع|اواخر|اوائل|خواتيم|خواتم|خاتمه|اخر|تفسير|شرح|خطبه|درس|دروس|محاضره|فضل|فوائد|تدبر|وقفات|رقيه|مكرر|مكرره|تكرار|معلم|اطفال|تعليم|سور|سورتي|سورتا|سورتين"),
            Regex("ما تيسر|من سور|من [0-9٠-٩]|(?i)\\bpart\\b"),
            // Two numbers joined: a range of verses (« 1-141 »).
            Regex("[0-9٠-٩]\\s*(?:[-–—~]|الي)\\s*[0-9٠-٩]"),
        )
    }
    /** A count of verses: a piece, unless the title says that it is complete. */
    private val verses by lazy { word("ايه|ايات") }
    private val complete = Regex("كامل")
    /** « (1) » after a title: one part of several, unless it is the number of the surah itself. */
    private val numbered = Regex("[(\\[]\\s*([0-9٠-٩])\\s*[)\\]]")
    /* Made once: the page asks about every surah and every saved video. */
    private val after by lazy { spelled.map { Regex("سوره\\s+$it(?![\\p{L}])") } }
    private val joined by lazy { spelled.map { Regex("(?<![\\p{L}])و\\s*$it(?![\\p{L}])") } }
    private val head by lazy { spelled.map { Regex("^[\\d\\s\\p{P}\\p{S}]*(?:تلاوه\\s+)?$it(?=\\s*(?:$|[\\p{P}\\p{S}\\d]))") } }
    private val listed by lazy { spelled.map { Regex("^\\s*(?:كامله\\s*)?[،,+&|/\\-–—]\\s*(?:سوره\\s+)?$it(?=\\s*(?:$|[^\\p{L}\\s]|(?:الشيخ|للشيخ|القارئ|بصوت)))") } }

    /** Is this title the whole surah [n] (1-based), as far as a title can say? */
    fun whole(title: String, n: Int): Boolean {
        val t = plain(title)
        val name = spelled[n - 1]
        if (refused.any { it.containsMatchIn(t) } || !complete.containsMatchIn(t) && verses.containsMatchIn(t)) return false
        if (numbered.findAll(t).any { m -> m.groupValues[1].map { Character.digit(it, 10) }.single() != n }) return false
        val said = after[n - 1].find(t)
            // Without « سورة »: only a long name, alone at the head of the title. A name further on may be the reciter's.
            ?: (if ("سوره" in t || name.length < 5) null else head[n - 1].find(t)) ?: return false
        val rest = t.substring(said.range.last + 1)
        // Another surah beside it: a video that holds several, and that begins or ends elsewhere.
        return spelled.indices.none { it != n - 1 && (listed[it].containsMatchIn(rest) || after[it].containsMatchIn(t) || joined[it].containsMatchIn(t)) }
    }

    /** Whole surah [n] among [videos]: among those whose title says it, one that says « كاملة » first, then the longest. */
    fun <T> longest(videos: List<T>, n: Int, title: (T) -> String, seconds: (T) -> Long): T? =
        videos.filter { whole(title(it), n) }.maxWithOrNull(compareBy<T> { complete.containsMatchIn(plain(title(it))) }.thenBy(seconds))

    // ---- the search by name, however it is written ----

    private val article = Regex("^(al|an|ar|as|ash|ach|at|ad|adh|az|el)[ '’-]+(?=.)")
    private val surah = Regex("^(sourate|sourat|surah|surat|sura|سوره)\\s+")
    /** One spelling for « Moulk » and « Mulk », « Yassine » and « Ya-Sin », « Baqarah » and « Baqara ». */
    private fun sound(text: String): String {
        val s = text.filter { it.isLetter() }.replace("tch", "sh").replace("ch", "sh").replace("dj", "j").replace("ou", "u").replace("oo", "u").replace("w", "u").replace("ee", "i")
        val sb = StringBuilder(); for (c in s) if (sb.isEmpty() || sb.last() != c) sb.append(c)
        while (sb.length > 3 && (sb.last() == 'h' || sb.last() == 'e')) sb.setLength(sb.length - 1)
        return sb.toString()
    }
    private class Name(val whole: String, val short: String, val arabic: String)
    private fun arabic(text: String) = com.durus.core.text.TextNorm.fold(text).removePrefix("ال")
    private fun latin(text: String) = article.replace(com.durus.core.text.TextNorm.fold(text), "")
    private val known: List<Name> by lazy { names.map { (ar, latin) -> Name(sound(com.durus.core.text.TextNorm.fold(latin)), sound(latin(latin)), arabic(ar)) } }

    /** The numbers of the surahs that [text] names, the nearest first: a name, a part of a name, or a number. */
    fun find(text: String): List<Int> = asked(text) { name, q -> q in name }
    /** The same, only from the beginning of the name and with three letters: for a search that looks for everything. */
    fun named(text: String): List<Int> = if (text.count { it.isLetter() } < 3) emptyList() else asked(text) { name, q -> name.startsWith(q) }

    private fun asked(text: String, has: (String, String) -> Boolean): List<Int> {
        val t = surah.replace(com.durus.core.text.TextNorm.fold(text), "")
        t.toIntOrNull()?.let { return if (it in 1..names.size) listOf(it) else emptyList() }
        val ar = arabic(t).trim(); val short = sound(latin(t)); val whole = sound(t)
        // « zzz »: nothing is left of it.
        if (ar.isEmpty() || short.isEmpty() || short.length == 1 && ar.length > 2) return emptyList()
        return known.indices.mapNotNull { i ->
            val n = known[i]
            val at = when {
                n.arabic == ar || n.short == short || n.whole == whole -> 0
                n.arabic.startsWith(ar) || n.short.startsWith(short) || n.whole.startsWith(whole) -> 1
                has(n.arabic, ar) || has(n.short, short) -> 2
                else -> return@mapNotNull null
            }
            at to i + 1
        }.sortedBy { it.first }.map { it.second }
    }
}
