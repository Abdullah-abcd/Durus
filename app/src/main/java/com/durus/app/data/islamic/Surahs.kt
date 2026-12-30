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

    /** Does this title name surah n (1-based)? Short names need "سورة" before them to avoid false matches. */
    fun matches(title: String, n: Int): Boolean {
        val ar = names[n - 1].first
        val t = title.replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
        val a = ar.replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
        if (Regex("سور[ةه]\\s+$a(?![\\p{L}])").containsMatchIn(t)) return true
        return a.length >= 5 && Regex("(?<![\\p{L}])$a(?![\\p{L}])").containsMatchIn(t)
    }
}
