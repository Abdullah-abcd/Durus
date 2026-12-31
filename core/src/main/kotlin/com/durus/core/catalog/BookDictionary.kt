package com.durus.core.catalog

import com.durus.core.text.TextNorm

/**
 * A book taught by the scholars. [level] (1 beginner, 2 intermediate, 3 advanced) is filled only for the books whose
 * level was already reviewed in the app; null means "not confirmed" and nothing is shown.
 */
class KnownBook internal constructor(
    val id: String,
    val titleAr: String,
    val titleLatin: String,
    val subject: String,
    val level: Int?,
    /** What titles call it. The title of the book is left out when these words are ordinary ones ("the good word"). */
    names: List<String>,
    /** An ordinary word or another title may look like this name: it counts only in a title that announces a lesson. */
    internal val needsContext: Boolean,
    /** Also the name of a chapter or of the explained text: any other book named in the title wins. */
    internal val yields: Boolean,
) {
    internal val keys: List<List<String>> = names.map(TextNorm::keys).filter { it.isNotEmpty() }.distinct()
}

/** Recognises the book a title is about. Names are compared after [TextNorm.keys]: spelling and vowels do not matter. */
object BookDictionary {
    val books: List<KnownBook> = buildList {
        fun book(id: String, ar: String, latin: String, subject: String, vararg names: String, level: Int? = null, context: Boolean = false, yields: Boolean = false, ordinary: Boolean = false) =
            add(KnownBook(id, ar, latin, subject, level, if (ordinary) names.toList() else names.toList() + ar + latin, context, yields))

        // Creed
        book("thalatha", "الأصول الثلاثة", "Al-Usul ath-Thalatha", "aqida", "ثلاثة الأصول", "الثلاثة الأصول", "Thalathat al-Usul", "Three Fundamental Principles", level = 1)
        book("qawaid", "القواعد الأربع", "Al-Qawa'id al-Arba'", "aqida", "القواعد الأربعة", "Four Principles", level = 1)
        book("nawaqid", "نواقض الإسلام", "Nawaqid al-Islam", "aqida", "النواقض العشرة", "Nullifiers of Islam", level = 1)
        book("tawhid", "كتاب التوحيد", "Kitab at-Tawhid", "aqida", "Kitaab at-Tawheed", "Book of Tawhid", level = 2, yields = true)
        book("tawhid_khuzayma", "كتاب التوحيد لابن خزيمة", "Kitab at-Tawhid (Ibn Khuzayma)", "aqida", "التوحيد لابن خزيمة")
        book("sunna_muzani", "شرح السنة للمزني", "Sharh as-Sunna (al-Muzani)", "aqida", "كتاب السنة للمزني")
        book("kashf", "كشف الشبهات", "Kashf ash-Shubuhat", "aqida", level = 2)
        book("wasitiyya", "العقيدة الواسطية", "Al-'Aqida al-Wasitiyya", "aqida", "الواسطية", "Wasitiyya", level = 2)
        book("sunna_ahmad", "أصول السنة", "Usul as-Sunna", "aqida", level = 2)
        book("barbahari", "شرح السنة للبربهاري", "Sharh as-Sunna (al-Barbahari)", "aqida", "شرح السنة للإمام البربهاري", "كتاب البربهاري", "شرح البربهاري", level = 3)
        book("fath_majid", "فتح المجيد", "Fath al-Majid", "aqida", "Fath al-Majeed")
        book("qurra", "قرة عيون الموحدين", "Qurrat 'Uyun al-Muwahhidin", "aqida")
        book("qawl_mufid", "القول المفيد", "Al-Qawl al-Mufid", "aqida", context = true)
        book("qawl_sadid", "القول السديد", "Al-Qawl as-Sadid", "aqida", context = true)
        book("tahawiyya", "العقيدة الطحاوية", "Al-'Aqida at-Tahawiyya", "aqida", "الطحاوية", "Tahawiyya")
        book("hamawiyya", "الفتوى الحموية", "Al-Fatwa al-Hamawiyya", "aqida", "الحموية", "Hamawiyya")
        book("tadmuriyya", "الرسالة التدمرية", "At-Tadmuriyya", "aqida", "التدمرية")
        book("lumah", "لمعة الاعتقاد", "Lum'at al-I'tiqad", "aqida")
        book("maarij", "معارج القبول", "Ma'arij al-Qabul", "aqida")
        book("sullam", "سلم الوصول", "Sullam al-Wusul", "aqida", yields = true)
        book("nuniyya", "نونية ابن القيم", "An-Nuniyya", "aqida", "النونية", "الكافية الشافية")
        book("qawaid_muthla", "القواعد المثلى", "Al-Qawa'id al-Muthla", "aqida")
        book("jahiliyya", "مسائل الجاهلية", "Masa'il al-Jahiliyya", "aqida")
        book("usul_iman", "أصول الإيمان", "Usul al-Iman", "aqida", context = true)
        book("fadl_islam", "فضل الإسلام", "Fadl al-Islam", "aqida", context = true)
        book("ubudiyya", "رسالة العبودية", "Al-'Ubudiyya", "aqida", "كتاب العبودية", "شرح العبودية")
        book("furqan", "الفرقان بين أولياء الرحمن وأولياء الشيطان", "Al-Furqan bayna Awliya ar-Rahman", "aqida", "الفرقان بين")
        book("safariniyya", "العقيدة السفارينية", "As-Saffariniyya", "aqida", "السفارينية")
        book("haiyya", "حائية ابن أبي داود", "Al-Ha'iyya", "aqida", "الحائية")
        book("lamiyya", "لامية شيخ الإسلام", "Lamiyyat Shaykh al-Islam", "aqida", "لامية ابن تيمية", "اللامية المنسوبة")
        book("sharia_ajurri", "الشريعة للآجري", "Ash-Shari'a (al-Ajurri)", "aqida", "كتاب الشريعة")
        book("iman_awsat", "الإيمان الأوسط", "Al-Iman al-Awsat", "aqida")
        book("iqtida", "اقتضاء الصراط المستقيم", "Iqtida as-Sirat al-Mustaqim", "aqida")
        book("minhaj_sunna", "منهاج السنة النبوية", "Minhaj as-Sunna", "aqida", "كتاب منهاج السنة", "شرح منهاج السنة")
        book("tathir", "تطهير الاعتقاد", "Tathir al-I'tiqad", "aqida")
        book("usul_azima", "أصول عظيمة من قواعد الإسلام", "Usul 'Azima min Qawa'id al-Islam", "aqida")
        book("usul_sitta", "الأصول الستة", "Al-Usul as-Sitta", "aqida", "شرح الأصول الستة", "رسالة الأصول الستة", "متن الأصول الستة", ordinary = true)
        book("durus_muhimma", "الدروس المهمة لعامة الأمة", "Ad-Durus al-Muhimma", "aqida", "الدروس المهمة")

        // Hadith
        book("arbain", "الأربعون النووية", "Al-Arba'un an-Nawawiyya", "hadith", "الأربعين النووية", "الأربعين للنووي", "الأربعين حديثا النووية", "Arbain Nawawi", "Forty Hadith", level = 1)
        book("umdah", "عمدة الأحكام", "'Umdat al-Ahkam", "hadith", level = 2)
        book("bulugh", "بلوغ المرام", "Bulugh al-Maram", "hadith", level = 3)
        book("riyad", "رياض الصالحين", "Riyad as-Salihin", "hadith", "Riyadh as-Saliheen", level = 2)
        book("bukhari", "صحيح البخاري", "Sahih al-Bukhari", "hadith", "صحيح الإمام البخاري", "الجامع الصحيح للبخاري")
        book("muslim", "صحيح مسلم", "Sahih Muslim", "hadith", "صحيح الإمام مسلم")
        book("abu_dawud", "سنن أبي داود", "Sunan Abi Dawud", "hadith", "سنن أبي داوود", "سنن أبو داود", "سنن الإمام أبي داود", "Sunan Abu Dawud", "Sunan Abu Dawood")
        book("tirmidhi", "سنن الترمذي", "Sunan at-Tirmidhi", "hadith", "جامع الترمذي", "سنن الإمام الترمذي", "جامع الإمام الترمذي", "شرح الترمذي", "Jami' at-Tirmidhi")
        book("nasai", "سنن النسائي", "Sunan an-Nasa'i", "hadith", "سنن الإمام النسائي", "السنن الصغرى للنسائي")
        book("ibn_majah", "سنن ابن ماجه", "Sunan Ibn Majah", "hadith", "سنن الإمام ابن ماجه")
        book("darimi", "سنن الدارمي", "Sunan ad-Darimi", "hadith")
        book("musnad", "مسند الإمام أحمد", "Musnad Ahmad", "hadith", "مسند أحمد")
        book("muwatta", "الموطأ", "Al-Muwatta", "hadith", "موطأ مالك", "Muwatta Malik")
        book("muharrar", "المحرر في الحديث", "Al-Muharrar", "hadith", "المحرر لابن عبد الهادي", "كتاب المحرر")
        book("nayl", "نيل الأوطار", "Nayl al-Awtar", "hadith")
        book("muntaqa", "منتقى الأخبار", "Muntaqa al-Akhbar", "hadith", "المنتقى من أخبار المصطفى")
        book("subul", "سبل السلام", "Subul as-Salam", "hadith", "كتاب سبل السلام", "شرح سبل السلام", "سبل السلام شرح", "سبل السلام للصنعاني", ordinary = true)
        book("fath_bari", "فتح الباري", "Fath al-Bari", "hadith")
        book("targhib", "الترغيب والترهيب", "At-Targhib wa at-Tarhib", "hadith", "At-Targhib wat-Tarhib")
        book("adab_mufrad", "الأدب المفرد", "Al-Adab al-Mufrad", "hadith")
        book("lulu", "اللؤلؤ والمرجان", "Al-Lu'lu wa al-Marjan", "hadith")
        book("shamail", "الشمائل المحمدية", "Ash-Shama'il al-Muhammadiyya", "hadith", "شمائل الترمذي", "شمائل النبي")
        book("jami_ulum", "جامع العلوم والحكم", "Jami' al-'Ulum wa al-Hikam", "hadith", "Jami al-Ulum wal-Hikam")
        book("mishkat", "مشكاة المصابيح", "Mishkat al-Masabih", "hadith")
        book("silsila_sahiha", "السلسلة الصحيحة", "As-Silsila as-Sahiha", "hadith", "سلسلة الصحيحة", "سلسلة الأحاديث الصحيحة")
        book("silsila_daifa", "السلسلة الضعيفة", "As-Silsila ad-Da'ifa", "hadith", "سلسلة الأحاديث الضعيفة")
        book("arbain_sughra", "الأربعون الصغرى للبيهقي", "Al-Arba'un as-Sughra", "hadith", "الأربعين الصغرى")
        book("bahjat", "بهجة قلوب الأبرار", "Bahjat Qulub al-Abrar", "hadith")
        book("nukhba", "نخبة الفكر", "Nukhbat al-Fikar", "hadith", "نزهة النظر")
        book("bayquniyya", "المنظومة البيقونية", "Al-Bayquniyya", "hadith", "البيقونية")
        book("mawqiza", "الموقظة", "Al-Muqiza", "hadith", context = true)
        book("baith", "الباعث الحثيث", "Al-Ba'ith al-Hathith", "hadith", "اختصار علوم الحديث")
        book("ilal", "علل الترمذي", "'Ilal at-Tirmidhi", "hadith", "شرح العلل", "العلل الصغير")

        // Fiqh and its principles
        book("adab_mashy", "آداب المشي إلى الصلاة", "Adab al-Mashy ila as-Salah", "prayer", level = 1)
        book("shurut_salah", "شروط الصلاة وأركانها وواجباتها", "Shurut as-Salah", "prayer", "شروط الصلاة وأركانها")
        book("manasik", "مناسك الحج والعمرة", "Manasik al-Hajj wa al-'Umra", "hajj", level = 1, context = true)
        book("tahqiq_idah", "التحقيق والإيضاح", "At-Tahqiq wa al-Idah", "hajj")
        book("zad", "زاد المستقنع", "Zad al-Mustaqni'", "fiqh", yields = true)
        book("mumti", "الشرح الممتع", "Ash-Sharh al-Mumti'", "fiqh")
        book("rawd", "الروض المربع", "Ar-Rawd al-Murbi'", "fiqh")
        book("umdat_fiqh", "عمدة الفقه", "'Umdat al-Fiqh", "fiqh")
        book("manhaj_salikin", "منهج السالكين", "Manhaj as-Salikin", "fiqh")
        book("dalil", "دليل الطالب", "Dalil at-Talib", "fiqh")
        book("manar_sabil", "منار السبيل", "Manar as-Sabil", "fiqh")
        book("khiraqi", "مختصر الخرقي", "Mukhtasar al-Khiraqi", "fiqh")
        book("mulakhkhas", "الملخص الفقهي", "Al-Mulakhkhas al-Fiqhi", "fiqh")
        book("tashil", "التسهيل في الفقه", "At-Tashil", "fiqh", "كتاب التسهيل", "شرح التسهيل")
        book("muqni", "المقنع", "Al-Muqni'", "fiqh", context = true)
        book("kafi", "الكافي", "Al-Kafi", "fiqh", context = true)
        book("mughni", "المغني", "Al-Mughni", "fiqh", context = true)
        book("bidayat_abid", "بداية العابد", "Bidayat al-'Abid", "fiqh")
        book("bidayat_mujtahid", "بداية المجتهد", "Bidayat al-Mujtahid", "fiqh")
        book("akhsar", "أخصر المختصرات", "Akhsar al-Mukhtasarat", "fiqh")
        book("kashshaf", "كشاف القناع", "Kashshaf al-Qina'", "fiqh")
        book("muntaha", "منتهى الإرادات", "Muntaha al-Iradat", "fiqh")
        book("abu_shuja", "متن أبي شجاع", "Matn Abi Shuja'", "fiqh", "الغاية والتقريب")
        book("durar_bahiyya", "الدرر البهية", "Ad-Durar al-Bahiyya", "fiqh", "الدراري المضية")
        book("siyasa", "السياسة الشرعية", "As-Siyasa ash-Shar'iyya", "fiqh", context = true)
        book("rahbiyya", "المنظومة الرحبية", "Ar-Rahbiyya", "fiqh", "الرحبية")
        book("waraqat", "الورقات", "Al-Waraqat", "fiqh", context = true)
        book("ishara", "الإشارة في أصول الفقه", "Al-Ishara fi Usul al-Fiqh", "fiqh")
        book("rawdat_nazir", "روضة الناظر", "Rawdat an-Nazir", "fiqh")
        book("usul_min_ilm", "الأصول من علم الأصول", "Al-Usul min 'Ilm al-Usul", "fiqh")
        book("qawaid_fiqhiyya", "منظومة القواعد الفقهية", "Al-Qawa'id al-Fiqhiyya", "fiqh", "القواعد الفقهية", context = true)
        book("qawaid_ibn_rajab", "قواعد ابن رجب", "Qawa'id Ibn Rajab", "fiqh", "القواعد لابن رجب")
        book("ilam", "إعلام الموقعين", "I'lam al-Muwaqqi'in", "fiqh")

        // Qur'an
        book("ibn_kathir", "تفسير ابن كثير", "Tafsir Ibn Kathir", "tafsir", "تفسير الحافظ ابن كثير", "تفسير القرآن العظيم لابن كثير")
        book("saadi", "تفسير السعدي", "Tafsir as-Sa'di", "tafsir", "تيسير الكريم الرحمن", "تفسير الشيخ السعدي")
        book("tabari", "تفسير الطبري", "Tafsir at-Tabari", "tafsir")
        book("baghawi", "تفسير البغوي", "Tafsir al-Baghawi", "tafsir")
        book("qurtubi", "تفسير القرطبي", "Tafsir al-Qurtubi", "tafsir")
        book("adwa", "أضواء البيان", "Adwa al-Bayan", "tafsir", "Adhwa al-Bayan")
        book("jalalayn", "تفسير الجلالين", "Tafsir al-Jalalayn", "tafsir", "الجلالين")
        book("ahkam_quran", "أحكام القرآن لابن العربي", "Ahkam al-Qur'an", "tafsir", "كتاب أحكام القرآن", "شرح أحكام القرآن", "تفسير أحكام القرآن")
        book("muqaddimat_tafsir", "مقدمة التفسير", "Muqaddimat at-Tafsir", "tafsir", "مقدمة في أصول التفسير", "مقدمة أصول التفسير", "أصول في التفسير")
        book("tuhfat_atfal", "تحفة الأطفال", "Tuhfat al-Atfal", "tajwid")
        book("jazariyya", "المقدمة الجزرية", "Al-Jazariyya", "tajwid", "الجزرية")
        book("shatibiyya", "الشاطبية", "Ash-Shatibiyya", "tajwid", "حرز الأماني", context = true)

        // Arabic
        book("ajurrumiyya", "الآجرومية", "Al-Ajurrumiyya", "arabic", "الأجرومية", "Ajrumiyya", level = 1)
        book("alfiyya", "ألفية ابن مالك", "Alfiyyat Ibn Malik", "arabic", "ابن عقيل على الألفية", "شرح ابن عقيل")
        book("qatr", "قطر الندى", "Qatr an-Nada", "arabic")
        book("mulha", "ملحة الإعراب", "Mulhat al-I'rab", "arabic")
        book("qawaid_irab", "قواعد الإعراب", "Qawa'id al-I'rab", "arabic")
        book("yatima", "المنظومة اليتيمة في النحو", "Al-Yatima", "arabic", "منظومة اليتيمة", "الدرة اليتيمة")

        // Character, life of the Prophet, hearts
        book("ramadan_majalis", "مجالس شهر رمضان", "Majalis Shahr Ramadan", "fasting", level = 1)
        book("zad_maad", "زاد المعاد", "Zad al-Ma'ad", "sira")
        book("tahdhib_sira", "تهذيب السيرة", "Tahdhib as-Sira", "sira", "مختصر السيرة", "سيرة ابن هشام")
        book("durra_sira", "الدرة المضية في سيرة النبي", "Ad-Durra al-Mudiyya fi as-Sira", "sira", "الدرة المضية في السيرة")
        book("fusul", "الفصول في سيرة الرسول", "Al-Fusul fi Sirat ar-Rasul", "sira", "الفصول في السيرة", "الفصول في اختصار سيرة")
        book("hilya", "حلية طالب العلم", "Hilyat Talib al-'Ilm", "reminders")
        book("wabil", "الوابل الصيب", "Al-Wabil as-Sayyib", "reminders")
        book("jawab_kafi", "الجواب الكافي", "Al-Jawab al-Kafi", "reminders", "الداء والدواء", context = true)
        book("madarij", "مدارج السالكين", "Madarij as-Salikin", "reminders")
        book("ighatha", "إغاثة اللهفان", "Ighathat al-Lahfan", "reminders")
        book("kabair", "كتاب الكبائر", "Kitab al-Kaba'ir", "reminders")
        book("adab_shariyya", "الآداب الشرعية", "Al-Adab ash-Shar'iyya", "reminders", context = true)
        book("mandhumat_adab", "منظومة الآداب", "Manzumat al-Adab", "reminders", "غذاء الألباب")
        book("kalim_tayyib", "الكلم الطيب", "Al-Kalim at-Tayyib", "reminders", "كتاب الكلم الطيب", "شرح الكلم الطيب", "صحيح الكلم الطيب", ordinary = true)
        book("jami_bayan_ilm", "جامع بيان العلم وفضله", "Jami' Bayan al-'Ilm", "reminders", "جامع بيان العلم")
        book("majmu_fatawa", "مجموع الفتاوى لابن تيمية", "Majmu' al-Fatawa", "fiqh", "مجموع فتاوى ابن تيمية", "مجموع فتاوى شيخ الإسلام")
        book("majmu_fawaid", "مجموع الفوائد للسعدي", "Majmu' al-Fawa'id", "reminders", "كتاب مجموع الفوائد")
    }

    private val byId = books.associateBy { it.id }

    /** First word of a name → names starting with it: a title is read once, whatever the size of the dictionary. */
    private val byFirstWord: Map<String, List<Pair<List<String>, KnownBook>>> =
        books.flatMap { b -> b.keys.map { it to b } }.groupBy { it.first.first() }

    operator fun get(id: String): KnownBook? = byId[id]

    internal class Mention(val book: KnownBook, val from: Int, val until: Int)

    /** Book the title is about. [lesson]: the title announces a lesson ("explanation of", "lesson 4", "2 of 30"). */
    internal fun find(keys: List<String>, lesson: Boolean): Mention? {
        val all = keys.indices.flatMap { i ->
            byFirstWord[keys[i]].orEmpty()
                .filter { (name, _) -> i + name.size <= keys.size && keys.subList(i, i + name.size) == name }
                .map { (name, book) -> Mention(book, i, i + name.size) }
        }
        val whole = all.filter { m -> all.none { it.from <= m.from && it.until >= m.until && it.until - it.from > m.until - m.from } }
        val usable = whole.filter { lesson || !it.book.needsContext }
        return usable.firstOrNull { !it.book.yields } ?: usable.firstOrNull()
    }
}
