package com.durus.app.ui2.data

import com.durus.app.data.model.Topic

/**
 * The subjects as catalog/durus_catalog/subjects.json publishes them, for the time when no catalogue is here yet: the bar of the
 * subjects is never empty. Recitation is the shelf « Coran », not a subject.
 */
object KnownSubjects {
    val all: List<Subject> = listOf(
        subject("aqida", "Croyance", "Creed", "العقيدة", "manhaj hereafter tafsir"),
        subject("fiqh", "Fiqh", "Fiqh", "الفقه", "prayer fasting hajj money"),
        subject("tafsir", "Tafsir", "Tafsir", "التفسير", "tajwid hifz arabic"),
        subject("hadith", "Hadith", "Hadith", "الحديث", "sira fiqh aqida"),
        subject("sira", "Sira", "Sira", "السيرة", "biographies history hadith"),
        subject("manhaj", "Manhaj", "Manhaj", "المنهج", "aqida reminders"),
        subject("reminders", "Rappels", "Reminders", "المواعظ", "hereafter aqida"),
        subject("arabic", "Langue arabe", "Arabic language", "اللغة العربية", "tafsir tajwid hifz"),
        subject("tajwid", "Tajwid", "Tajwid", "التجويد", "hifz tafsir arabic"),
        subject("hifz", "Mémoriser le Coran", "Memorising the Qur’an", "حفظ القرآن", "tajwid tafsir arabic"),
        subject("biographies", "Biographies (prophètes, compagnons…)", "Biographies (prophets, Companions…)", "السير (الأنبياء والصحابة…)", "sira history reminders"),
        subject("history", "Histoire de l’islam", "History of Islam", "التاريخ الإسلامي", "sira biographies manhaj"),
        subject("prayer", "Prière", "Prayer", "الصلاة", "fiqh fasting hajj"),
        subject("fasting", "Jeûne et Ramadan", "Fasting & Ramadan", "الصيام ورمضان", "prayer fiqh reminders"),
        subject("family", "Mariage et famille", "Marriage & family", "الزواج والأسرة", "women youth reminders"),
        subject("money", "Argent et commerce", "Money & trade", "المال والتجارة", "fiqh reminders family"),
        subject("hajj", "Hajj et Omra", "Hajj & Umrah", "الحج والعمرة", "fiqh prayer fasting"),
        subject("hereafter", "Mort et au-delà", "Death & hereafter", "الموت والآخرة", "reminders aqida tafsir"),
        subject("women", "Femmes", "Women", "المرأة", "family fiqh reminders"),
        subject("youth", "Jeunes", "Youth", "الشباب", "reminders family"),
    )

    /** Words of the titles, and words people type. */
    fun words(id: String): List<String> = Topic.entries.firstOrNull { it.name.equals(id, ignoreCase = true) }?.keywords.orEmpty()

    private fun subject(id: String, fr: String, en: String, ar: String, near: String) = Subject(id, fr, en, ar, near.split(' ').filter { it.isNotEmpty() }, words(id))
}
