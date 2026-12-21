package com.durus.app.data.model

import com.durus.app.R

/**
 * Sciences and subjects shown on the home screen. A video belongs to a topic when its title
 * contains one of the keywords (Arabic first: most titles are in Arabic).
 */
enum class Topic(val label: Int, val isScience: Boolean, val keywords: List<String>) {
    AQIDA(R.string.topic_aqida, true, listOf("عقيدة", "العقيدة", "التوحيد", "توحيد", "الأسماء والصفات", "الشرك", "Tawhid", "Aqida", "creed")),
    FIQH(R.string.topic_fiqh, true, listOf("فقه", "الفقه", "أحكام", "حكم ", "فتوى", "فتاوى", "Fiqh", "ruling")),
    TAFSIR(R.string.topic_tafsir, true, listOf("تفسير", "Tafsir", "Tafseer")),
    HADITH(R.string.topic_hadith, true, listOf("حديث", "الأربعين", "صحيح البخاري", "صحيح مسلم", "بلوغ المرام", "Hadith")),
    SIRA(R.string.topic_sira, true, listOf("السيرة", "سيرة", "غزوة", "Sira", "Seerah")),
    MANHAJ(R.string.topic_manhaj, true, listOf("منهج", "المنهج", "السلف", "البدعة", "البدع", "Manhaj")),
    REMINDERS(R.string.topic_reminders, true, listOf("موعظة", "رقائق", "تذكير", "كلمة مؤثرة", "Reminder", "Rappel")),
    ARABIC(R.string.topic_arabic, true, listOf("النحو", "نحو", "الآجرومية", "الصرف", "اللغة العربية", "Arabic grammar")),
    TAJWID(R.string.topic_tajwid, true, listOf("تجويد", "التجويد", "أحكام التجويد", "مخارج الحروف", "Tajwid", "Tajweed")),
    HIFZ(R.string.topic_hifz, true, listOf("حفظ القرآن", "تحفيظ", "تثبيت الحفظ", "Memorization", "Hifz")),
    RECITATION(R.string.topic_recitation, true, listOf("تلاوة", "تلاوات", "Recitation", "Quran recitation")),
    BIOGRAPHIES(R.string.topic_biographies, false, listOf("قصص الأنبياء", "سيرة الصحابي", "الصحابة", "التابعين", "ترجمة", "سير أعلام", "Prophets", "Companions")),
    HISTORY(R.string.topic_history, false, listOf("التاريخ الإسلامي", "تاريخ الإسلام", "الخلفاء الراشدين", "الفتوحات", "الدولة الأموية", "الدولة العباسية", "Islamic history")),
    PRAYER(R.string.topic_prayer, false, listOf("الصلاة", "صلاة", "الوضوء", "Prayer", "Salah")),
    FASTING(R.string.topic_fasting, false, listOf("رمضان", "الصيام", "صيام", "Ramadan", "Fasting")),
    FAMILY(R.string.topic_family, false, listOf("الزواج", "زواج", "الزوجة", "الزوج", "الأسرة", "تربية الأولاد", "Marriage", "Mariage")),
    MONEY(R.string.topic_money, false, listOf("البيع", "التجارة", "الربا", "المال", "البنوك", "Business", "Riba")),
    HAJJ(R.string.topic_hajj, false, listOf("الحج", "العمرة", "Hajj", "Umrah")),
    HEREAFTER(R.string.topic_hereafter, false, listOf("الموت", "القبر", "الآخرة", "الجنة", "النار", "القيامة", "Death", "Grave")),
    WOMEN(R.string.topic_women, false, listOf("المرأة", "النساء", "الحجاب", "Women")),
    YOUTH(R.string.topic_youth, false, listOf("الشباب", "Youth")),
}

/** Subjects about the Qur'an and its language: shown together next to the Quran row. */
val QURAN_TOPICS = listOf(Topic.RECITATION, Topic.TAJWID, Topic.HIFZ, Topic.TAFSIR, Topic.ARABIC)
