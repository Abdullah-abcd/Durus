package com.durus.app.data.hub

import com.durus.app.data.islamic.HijriCalendar
import com.durus.app.data.model.Topic

/** A short text in the three languages of the app. */
class T(val fr: String, val en: String, val ar: String) {
    fun get(): String = when (java.util.Locale.getDefault().language) { "fr" -> fr; "ar" -> ar; else -> en }
}

/** One row of a hub: a precise theme, found by YouTube search ([query]) and in saved titles ([keywords]). */
class Section(val title: T, val query: String, val keywords: List<String>)

/**
 * A "universe" (like Netflix's genre pages): a subject or an Islamic season split into a few clear rows,
 * so one is never lost in a long list.
 */
enum class Hub(val title: T, val sections: List<Section>) {
    RAMADAN(T("Ramadan", "Ramadan", "رمضان"), listOf(
        Section(T("Le mérite de Ramadan", "The merit of Ramadan", "فضل رمضان"), "فضل شهر رمضان", listOf("فضل رمضان", "فضل الصيام", "شهر رمضان")),
        Section(T("Règles du jeûne", "Rulings of fasting", "أحكام الصيام"), "أحكام الصيام", listOf("أحكام الصيام", "المفطرات", "مفطرات", "الصائم")),
        Section(T("Prière de la nuit", "Night prayer", "قيام رمضان"), "صلاة التراويح", listOf("التراويح", "قيام رمضان", "قيام الليل")),
        Section(T("Laylat al-Qadr et les dix dernières nuits", "Laylat al-Qadr and the last ten nights", "ليلة القدر والعشر الأواخر"), "ليلة القدر العشر الأواخر", listOf("ليلة القدر", "العشر الأواخر", "الاعتكاف")),
        Section(T("Zakat al-Fitr et l'Aïd", "Zakat al-Fitr and Eid", "زكاة الفطر والعيد"), "زكاة الفطر", listOf("زكاة الفطر", "عيد الفطر")),
    )),
    DHUL_HIJJAH(T("Dhou al-Hijja et le Hajj", "Dhu al-Hijja and Hajj", "ذو الحجة والحج"), listOf(
        Section(T("Les dix premiers jours", "The first ten days", "عشر ذي الحجة"), "فضل عشر ذي الحجة", listOf("عشر ذي الحجة", "العشر من ذي الحجة")),
        Section(T("Le jour de Arafa", "The day of Arafah", "يوم عرفة"), "يوم عرفة", listOf("يوم عرفة", "صيام عرفة")),
        Section(T("Le Hajj et la Omra", "Hajj and Umrah", "الحج والعمرة"), "صفة الحج", listOf("الحج", "العمرة", "المناسك")),
        Section(T("Le sacrifice", "The sacrifice", "الأضحية"), "أحكام الأضحية", listOf("الأضحية", "الأضاحي")),
        Section(T("L'Aïd al-Adha", "Eid al-Adha", "عيد الأضحى"), "عيد الأضحى", listOf("عيد الأضحى", "أيام التشريق", "التكبير")),
    )),
    MUHARRAM(T("Mouharram et Achoura", "Muharram and Ashura", "محرم وعاشوراء"), listOf(
        Section(T("Achoura", "Ashura", "عاشوراء"), "صيام عاشوراء", listOf("عاشوراء")),
        Section(T("Le mois de Allah, Mouharram", "Allah's month, Muharram", "شهر الله المحرم"), "شهر الله المحرم", listOf("المحرم", "شهر الله")),
        Section(T("Les jeûnes surérogatoires", "Voluntary fasts", "صيام التطوع"), "صيام التطوع", listOf("صيام التطوع", "صوم التطوع")),
    )),
    VOLUNTARY_FASTING(T("Les jeûnes de la Sunna", "Sunnah fasts", "صيام السنة"), listOf(
        Section(T("Les jours blancs", "The white days", "الأيام البيض"), "صيام الأيام البيض", listOf("الأيام البيض", "ثلاثة أيام من كل شهر")),
        Section(T("Six jours de Chawwal", "Six days of Shawwal", "ست من شوال"), "صيام ست من شوال", listOf("ست من شوال", "الست من شوال")),
        Section(T("Lundi et jeudi", "Monday and Thursday", "الاثنين والخميس"), "صيام الاثنين والخميس", listOf("الاثنين والخميس")),
        Section(T("Règles du jeûne", "Rulings of fasting", "أحكام الصيام"), "أحكام صيام التطوع", listOf("صيام التطوع", "أحكام الصيام")),
    )),
    FIQH(T("Fiqh", "Fiqh", "الفقه"), listOf(
        Section(T("La purification", "Purification", "الطهارة"), "أحكام الطهارة", listOf("الطهارة", "الوضوء", "الغسل", "التيمم", "النجاسة")),
        Section(T("La prière", "Prayer", "الصلاة"), "أحكام الصلاة", listOf("الصلاة", "صلاة", "سجود السهو", "الجمعة")),
        Section(T("La zakat", "Zakat", "الزكاة"), "أحكام الزكاة", listOf("الزكاة", "زكاة")),
        Section(T("Le jeûne", "Fasting", "الصيام"), "أحكام الصيام", listOf("الصيام", "صيام")),
        Section(T("Le Hajj", "Hajj", "الحج"), "أحكام الحج", listOf("الحج", "العمرة")),
        Section(T("Les transactions", "Transactions", "المعاملات"), "أحكام البيوع", listOf("البيع", "البيوع", "الربا", "المعاملات")),
        Section(T("Le mariage et le divorce", "Marriage and divorce", "النكاح والطلاق"), "أحكام النكاح", listOf("النكاح", "الطلاق", "العدة")),
        Section(T("Fatwas", "Fatwas", "فتاوى"), "فتاوى", listOf("فتاوى", "فتوى", "سؤال")),
    )),
    AQIDA(T("Croyance", "Creed", "العقيدة"), listOf(
        Section(T("Le Tawhid", "Tawhid", "التوحيد"), "شرح التوحيد", listOf("التوحيد", "توحيد")),
        Section(T("Les noms et attributs", "Names and attributes", "الأسماء والصفات"), "الأسماء والصفات", listOf("الأسماء والصفات", "صفات الله")),
        Section(T("Le shirk et ses formes", "Shirk", "الشرك"), "الشرك وأنواعه", listOf("الشرك")),
        Section(T("La foi et le destin", "Faith and destiny", "الإيمان والقدر"), "الإيمان بالقدر", listOf("الإيمان", "القدر")),
        Section(T("Le Jour dernier", "The Last Day", "اليوم الآخر"), "اليوم الآخر", listOf("اليوم الآخر", "القيامة", "القبر")),
        Section(T("Les compagnons", "The Companions", "الصحابة"), "فضل الصحابة", listOf("الصحابة")),
    )),
    FAMILY(T("Mariage et famille", "Marriage and family", "الزواج والأسرة"), listOf(
        Section(T("Règles du mariage", "Rulings of marriage", "أحكام النكاح"), "أحكام الزواج", listOf("أحكام النكاح", "أحكام الزواج", "المهر", "الولي")),
        Section(T("Conseils aux époux", "Advice to spouses", "نصائح للزوجين"), "نصيحة للزوجين", listOf("نصيحة للزوج", "نصيحة للزوجة", "حقوق الزوج", "حقوق الزوجة")),
        Section(T("Exhortations", "Exhortations", "مواعظ"), "موعظة في الزواج", listOf("الحياة الزوجية", "السعادة الزوجية")),
        Section(T("Éduquer les enfants", "Raising children", "تربية الأولاد"), "تربية الأولاد", listOf("تربية الأولاد", "تربية الأبناء", "الأطفال")),
        Section(T("Les parents", "Parents", "بر الوالدين"), "بر الوالدين", listOf("بر الوالدين", "الوالدين")),
    )),
    MONEY(T("Argent et commerce", "Money and business", "المال والتجارة"), listOf(
        Section(T("Le riba (intérêt)", "Riba (interest)", "الربا"), "أحكام الربا", listOf("الربا", "البنوك", "القروض")),
        Section(T("Le commerce", "Trade", "التجارة"), "أحكام التجارة", listOf("التجارة", "البيع", "الشراء")),
        Section(T("Gagner sa vie", "Earning a living", "الكسب والرزق"), "الكسب الحلال", listOf("الكسب", "الرزق", "العمل")),
        Section(T("La zakat de l'argent", "Zakat on money", "زكاة المال"), "زكاة المال", listOf("زكاة المال", "زكاة")),
    )),
    PRAYER(T("La prière", "Prayer", "الصلاة"), listOf(
        Section(T("Les ablutions", "Ablution", "الوضوء"), "صفة الوضوء", listOf("الوضوء", "الطهارة")),
        Section(T("Comment prier", "How to pray", "صفة الصلاة"), "صفة صلاة النبي", listOf("صفة الصلاة")),
        Section(T("Erreurs dans la prière", "Mistakes in prayer", "أخطاء في الصلاة"), "أخطاء المصلين", listOf("أخطاء في الصلاة", "سجود السهو")),
        Section(T("Le vendredi", "Friday", "الجمعة"), "أحكام الجمعة", listOf("الجمعة")),
        Section(T("La prière de la nuit", "Night prayer", "قيام الليل"), "قيام الليل", listOf("قيام الليل", "الوتر", "التهجد")),
    )),
    BIOGRAPHIES(T("Biographies", "Biographies", "السير والتراجم"), listOf(
        Section(T("Les prophètes", "The prophets", "قصص الأنبياء"), "قصص الأنبياء", listOf("قصص الأنبياء", "قصة نبي", "عليه السلام")),
        Section(T("Le Prophète ﷺ", "The Prophet ﷺ", "السيرة النبوية"), "السيرة النبوية", listOf("السيرة النبوية", "سيرة النبي")),
        Section(T("Les compagnons", "The Companions", "الصحابة"), "سيرة الصحابة", listOf("الصحابة", "سيرة الصحابي", "رضي الله عنه")),
        Section(T("Les mères des croyants et les compagnes", "Mothers of the believers and female Companions", "أمهات المؤمنين والصحابيات"),
            "أمهات المؤمنين", listOf("أمهات المؤمنين", "الصحابيات", "رضي الله عنها")),
        Section(T("Les Tabi'in", "The Tabi'in", "التابعون"), "سير التابعين", listOf("التابعين", "التابعي")),
        Section(T("Les savants et les pieux", "Scholars and the pious", "تراجم العلماء"), "تراجم العلماء", listOf("ترجمة", "سير أعلام النبلاء", "الأئمة الأربعة")),
    )),
    HISTORY(T("Histoire de l'islam", "History of Islam", "التاريخ الإسلامي"), listOf(
        Section(T("Les califes bien guidés", "The rightly guided caliphs", "الخلفاء الراشدون"), "الخلفاء الراشدين", listOf("الخلفاء الراشدين", "أبو بكر الصديق", "عمر بن الخطاب")),
        Section(T("Les batailles du Prophète ﷺ", "The battles of the Prophet ﷺ", "الغزوات"), "غزوات النبي", listOf("غزوة", "الغزوات")),
        Section(T("Les conquêtes", "The conquests", "الفتوحات"), "الفتوحات الإسلامية", listOf("الفتوحات", "فتح")),
        Section(T("Les grandes dynasties", "The great dynasties", "الدول الإسلامية"), "الدولة الأموية والعباسية", listOf("الدولة الأموية", "الدولة العباسية", "العثمانية")),
        Section(T("Lieux saints et terres de l'islam", "Holy places and lands of Islam", "البلدان المقدسة"), "فضل مكة والمدينة وبيت المقدس",
            listOf("مكة", "المدينة النبوية", "بيت المقدس", "الأندلس", "الشام")),
        Section(T("Leçons de l'histoire", "Lessons from history", "دروس من التاريخ"), "دروس من التاريخ الإسلامي", listOf("التاريخ الإسلامي", "تاريخ الإسلام")),
    )),
    HEREAFTER(T("L'au-delà", "The Hereafter", "الآخرة"), listOf(
        Section(T("La mort", "Death", "الموت"), "الموت وسكراته", listOf("الموت", "الاحتضار")),
        Section(T("La tombe", "The grave", "القبر"), "عذاب القبر ونعيمه", listOf("القبر")),
        Section(T("Le Jour de la Résurrection", "The Day of Resurrection", "يوم القيامة"), "أهوال يوم القيامة", listOf("القيامة", "الحشر", "الحساب", "الميزان", "الصراط")),
        Section(T("Le Paradis", "Paradise", "الجنة"), "صفة الجنة", listOf("الجنة")),
        Section(T("L'Enfer", "Hell", "النار"), "صفة النار", listOf("النار", "جهنم")),
    ));

    companion object {
        fun of(topic: Topic): Hub? = when (topic) {
            Topic.FIQH -> FIQH; Topic.AQIDA -> AQIDA; Topic.FAMILY -> FAMILY; Topic.MONEY -> MONEY
            Topic.PRAYER -> PRAYER; Topic.FASTING -> RAMADAN; Topic.HAJJ -> DHUL_HIJJAH; Topic.HEREAFTER -> HEREAFTER
            Topic.BIOGRAPHIES -> BIOGRAPHIES; Topic.HISTORY -> HISTORY
            else -> null
        }

        fun of(event: HijriCalendar.Event): Hub = when (event) {
            HijriCalendar.Event.RAMADAN, HijriCalendar.Event.LAST_TEN, HijriCalendar.Event.EID_FITR -> RAMADAN
            HijriCalendar.Event.SHAWWAL_SIX, HijriCalendar.Event.WHITE_DAYS -> VOLUNTARY_FASTING
            HijriCalendar.Event.DHUL_HIJJAH_TEN, HijriCalendar.Event.ARAFAH, HijriCalendar.Event.EID_ADHA,
            HijriCalendar.Event.TASHRIQ -> DHUL_HIJJAH
            HijriCalendar.Event.ASHURA -> MUHARRAM
        }
    }
}
