package com.durus.core.catalog

import com.durus.core.text.TextNorm

/**
 * Subjects of a lesson, from the words of its title. Ids are those of the app's topics, in lower case.
 * A single word may carry several subjects; [detect] puts the precise ones first.
 */
object Subjects {
    val ids = listOf(
        "aqida", "fiqh", "tafsir", "hadith", "sira", "manhaj", "reminders", "arabic", "tajwid", "hifz", "recitation",
        "biographies", "history", "prayer", "fasting", "family", "money", "hajj", "hereafter", "women", "youth",
    )

    const val RECITATION = "recitation"
    private const val MAX = 3

    /** Most precise first: this order breaks ties. */
    private val words: List<Pair<String, List<String>>> = listOf(
        "tajwid" to listOf("تجويد", "مخارج الحروف", "tajwid", "tajweed"),
        "hifz" to listOf("حفظ القرآن", "تحفيظ", "تثبيت الحفظ", "حافظ القرآن", "hifz", "memorization", "memorizing"),
        "arabic" to listOf("النحو", "الصرف", "اللغة العربية", "الإعراب", "البلاغة", "arabic grammar", "arabic language"),
        "fasting" to listOf("الصيام", "الصوم", "صيام", "صوم", "الصائم", "للصائم", "صائم", "المفطرات", "الاعتكاف", "ليلة القدر", "العشر الأواخر", "رمضان", "الإفطار", "السحور", "عاشوراء", "ramadan", "fasting", "fast", "itikaf"),
        "hajj" to listOf("الحج", "الحاج", "الحجاج", "العمرة", "المعتمر", "المناسك", "الطواف", "السعي بين", "الإحرام", "للإحرام", "عرفة", "الأضحية", "يضحي", "المتمتع", "عشر ذي الحجة", "hajj", "umrah", "tawaf", "ihram"),
        "prayer" to listOf("الصلاة", "صلاة", "الصلوات", "الصلاتين", "أصلي", "يصلي", "المصلي", "المصلين", "الوضوء", "المسح على", "التيمم", "الأذان", "المؤذن", "الإمام في الصلاة", "المأموم", "السجود", "سجود السهو", "الركوع", "التشهد", "الوتر", "قيام الليل", "التراويح", "المساجد", "الاستخارة", "prayer", "prayers", "salah", "salat", "adhan", "wudu", "ablution"),
        "money" to listOf("الزكاة", "زكاة", "البيع", "بيع", "البيوع", "الشراء", "التجارة", "الربا", "الدين على", "المال", "أموال", "البنوك", "البنك", "القرض", "القروض", "الراتب", "الشركاء", "الشريك", "الإجارة", "صندوق", "التأمين", "zakat", "riba", "selling", "business", "usury"),
        "family" to listOf("الزواج", "زواج", "النكاح", "الزوج", "الزوجة", "زوجها", "زوجته", "لزوجته", "الزوجين", "الطلاق", "الخلع", "العدة", "الأسرة", "الأولاد", "الأبناء", "أبنائنا", "الوالدين", "الآباء", "للآباء", "الحمل", "الرضاع", "الأرحام", "صلة الرحم", "marriage", "divorce", "wife", "husband", "children", "parents"),
        "women" to listOf("المرأة", "النساء", "الحجاب", "النقاب", "الحيض", "الحائض", "النفاس", "المحرم للمرأة", "women", "woman", "hijab", "menstrual", "niqab"),
        "youth" to listOf("الشباب", "للشباب", "الشاب", "youth"),
        "hereafter" to listOf("الموت", "ستموت", "القبر", "القبور", "البرزخ", "الآخرة", "الجنة", "النار", "يوم القيامة", "القيامة", "الساعة", "الدجال", "الحساب والجزاء", "death", "grave", "paradise", "hellfire", "hereafter", "day of judgment", "day of resurrection"),
        "biographies" to listOf("قصص الأنبياء", "الصحابة", "الصحابي", "التابعين", "سير أعلام", "من حياة", "ترجمة الإمام", "ترجمة الشيخ", "مناقب", "أبو بكر الصديق", "عمر بن الخطاب", "عثمان بن عفان", "علي بن أبي طالب", "قصة موسى", "قصة يوسف", "قصة إبراهيم", "prophets", "companions", "story of"),
        "history" to listOf("التاريخ الإسلامي", "تاريخ الإسلام", "الخلفاء الراشدين", "الفتوحات", "الدولة الأموية", "الدولة العباسية", "islamic history"),
        "sira" to listOf("السيرة النبوية", "سيرة النبي", "سيرة الرسول", "السيرة", "غزوة", "غزوات", "الهجرة النبوية", "sira", "seerah"),
        "tafsir" to listOf("تفسير", "tafsir", "tafseer", "interpretation of surah", "قوله تعالى", "بقوله تعالى", "قول الله تعالى"),
        "hadith" to listOf("حديث", "الحديث", "الأحاديث", "أحاديث", "مصطلح الحديث", "مصطلح أهل", "hadith"),
        "manhaj" to listOf("المنهج", "منهج السلف", "السلف", "السلفية", "سلفي", "البدعة", "بدعة", "البدع", "بدعية", "مبتدعا", "المبتدع", "المبتدعة", "الخوارج", "الإخوان المسلمين", "جماعة التبليغ", "الجماعات", "التفجيرات", "الخروج على", "ولي الأمر", "المخالفين", "السبئي", "السرورية", "الجرح والتعديل", "manhaj", "salafiyyah", "innovator", "innovation"),
        "aqida" to listOf("العقيدة", "عقيدة", "التوحيد", "توحيد", "الأسماء والصفات", "أسماء الله", "صفات الله", "الشرك", "شرك", "الكفر", "التكفير", "الإيمان", "إيمان", "القدر خيره", "القضاء والقدر", "الإرجاء", "المرجئة", "الأشاعرة", "الشيعة", "الرافضة", "rafida", "monotheism", "الصوفية", "الإلحاد", "الولاء والبراء", "السحر", "الكهان", "الكاهن", "الرقية", "التمائم", "الملائكة", "رؤية الله", "رؤية المؤمنين لله", "النذر", "نذر", "بالنذر", "الغيبيات", "التوسل", "tawhid", "aqida", "aqeedah", "creed", "shirk", "magic", "soothsayer", "faith"),
        "reminders" to listOf("موعظة", "مواعظ", "الرقائق", "تذكير", "كلمة مؤثرة", "نصيحة", "وصية", "وصايا", "التوبة", "الذنوب", "المعاصي", "معصية", "معصيتي", "الأخلاق", "الآداب", "أدب", "الغيبة", "الصبر", "الشكر", "الإخلاص", "التقوى", "الخشوع", "خشية الله", "الخوف والرجاء", "الدعاء", "دعاء", "الأدعية", "الأذكار", "أذكار", "الذكر", "ذكر الله", "ذكر يمنع", "الصدقة", "طلب العلم", "طالب العلم", "العلم وأهله", "القلب", "القلوب", "الدنيا", "الظلم", "محبة الخير", "reminder", "remembrance", "remembrances", "supplication", "repentance", "patience", "heart"),
        "fiqh" to listOf("الفقه", "فقه", "الفقهية", "أحكام", "حكم", "فتوى", "فتاوى", "نور على الدرب", "الطهارة", "النجاسة", "الغسل", "الاستنجاء", "المواريث", "الميراث", "الفرائض", "المناسخة", "الجنائز", "الذبيحة", "الأطعمة", "الحدود", "القصاص", "الجهاد", "المذاهب", "الإجماع", "القياس", "يجوز", "يشرع", "المشروع", "يصح", "يجب", "يستحب", "تستحب", "يحرم", "الواجب على", "fiqh", "ruling", "rulings", "permissible", "obligatory", "allowed to"),
    )

    /** Weak signs of the law: they count only when nothing more precise was found, or next to an act of worship. */
    private val lawFor = setOf("prayer", "fasting", "hajj", "money", "family", "women")

    private val index: Map<String, List<Triple<List<String>, String, Int>>> = words
        .flatMapIndexed { rank, (id, list) -> list.map { Triple(TextNorm.keys(it), id, rank) } }
        .groupBy { it.first.first() }

    /** [keys] of a lesson title from which dates, honorifics and names of surahs were removed. */
    internal fun detect(keys: List<String>, book: KnownBook?): List<String> {
        val found = keys.indices.flatMap { i ->
            index[keys[i]].orEmpty().filter { (w, _, _) -> i + w.size <= keys.size && keys.subList(i, i + w.size) == w }
        }.sortedBy { it.third }.map { it.second }.distinct()
        val precise = found.filter { it != "fiqh" }
        val law = if ("fiqh" in found && (precise.isEmpty() || precise.any { it in lawFor })) listOf("fiqh") else emptyList()
        return (listOfNotNull(book?.subject) + precise.take(MAX - 1) + law).distinct().take(MAX)
    }
}
