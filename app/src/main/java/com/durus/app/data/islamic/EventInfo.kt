package com.durus.app.data.islamic

import com.durus.app.data.hub.T

/**
 * One sentence about each important day, and an authentic text about it (Qur'an or hadith, in Arabic,
 * with its reference). The meaning lines are a plain rendering, not an official translation.
 */
class EventInfo(val about: T, val arabic: String, val source: String, val meaning: T) {
    /** The reference in Latin letters, for readers who do not read Arabic. */
    val sourceLatin: String get() = LATIN[source] ?: source

    private companion object {
        val LATIN = mapOf(
            "البقرة ٢: ١٨٣" to "Al-Baqara 2:183", "القدر ٩٧: ٣" to "Al-Qadr 97:3", "البخاري ١٥٠٣" to "Al-Bukhari 1503",
            "مسلم ١١٦٤" to "Muslim 1164", "أبو داود ٢٤٣٨" to "Abu Dawud 2438", "مسلم ١١٦٢" to "Muslim 1162",
            "الكوثر ١٠٨: ٢" to "Al-Kawthar 108:2", "مسلم ١١٤١" to "Muslim 1141", "الترمذي ٧٦١" to "At-Tirmidhi 761",
        )
    }
}

fun HijriCalendar.Event.info(): EventInfo = when (this) {
    HijriCalendar.Event.RAMADAN -> EventInfo(
        T("Le mois du jeûne obligatoire, durant lequel le Coran a été révélé.",
            "The month of the obligatory fast, in which the Qur'an was revealed.",
            "شهر الصيام المفروض الذي أنزل فيه القرآن."),
        "يَا أَيُّهَا الَّذِينَ آمَنُوا كُتِبَ عَلَيْكُمُ الصِّيَامُ كَمَا كُتِبَ عَلَى الَّذِينَ مِن قَبْلِكُمْ لَعَلَّكُمْ تَتَّقُونَ",
        "البقرة ٢: ١٨٣",
        T("Ô vous qui croyez, le jeûne vous est prescrit comme il l'a été à ceux d'avant vous, afin que vous soyez pieux.",
            "O you who believe, fasting is prescribed for you as it was for those before you, so that you may be mindful of Allah.", ""))
    HijriCalendar.Event.LAST_TEN -> EventInfo(
        T("Les dix dernières nuits de Ramadan : on y cherche Laylat al-Qadr et on y fait la retraite (i'tikaf).",
            "The last ten nights of Ramadan: Laylat al-Qadr is sought in them, and i'tikaf is done.",
            "العشر الأواخر من رمضان: تُتحرّى فيها ليلة القدر ويُشرع فيها الاعتكاف."),
        "لَيْلَةُ الْقَدْرِ خَيْرٌ مِّنْ أَلْفِ شَهْرٍ", "القدر ٩٧: ٣",
        T("La Nuit du Destin vaut mieux que mille mois.", "The Night of Decree is better than a thousand months.", ""))
    HijriCalendar.Event.EID_FITR -> EventInfo(
        T("La fête de la fin du jeûne. La zakat al-fitr se donne avant la prière de l'Aïd.",
            "The feast at the end of the fast. Zakat al-Fitr is given before the Eid prayer.",
            "عيد الفطر، وتُخرج زكاة الفطر قبل صلاة العيد."),
        "فرض رسول الله ﷺ زكاة الفطر صاعًا من تمر أو صاعًا من شعير … وأمر بها أن تؤدى قبل خروج الناس إلى الصلاة",
        "البخاري ١٥٠٣",
        T("Le Prophète ﷺ a prescrit la zakat al-fitr, un sâ' de dattes ou d'orge, et a ordonné de la donner avant que les gens sortent pour la prière.",
            "The Prophet ﷺ made Zakat al-Fitr obligatory, a sa' of dates or barley, and ordered it to be given before people go out to the prayer.", ""))
    HijriCalendar.Event.SHAWWAL_SIX -> EventInfo(
        T("Jeûner six jours de Chawwal après Ramadan.", "Fasting six days of Shawwal after Ramadan.", "صيام ستة أيام من شوال بعد رمضان."),
        "من صام رمضان ثم أتبعه ستًّا من شوال كان كصيام الدهر", "مسلم ١١٦٤",
        T("Celui qui jeûne Ramadan puis le fait suivre de six jours de Chawwal, c'est comme s'il avait jeûné toute l'année.",
            "Whoever fasts Ramadan then follows it with six days of Shawwal, it is as if he fasted the whole year.", ""))
    HijriCalendar.Event.DHUL_HIJJAH_TEN -> EventInfo(
        T("Les dix premiers jours de Dhou al-Hijja : les meilleurs jours de l'année pour les bonnes œuvres.",
            "The first ten days of Dhu al-Hijja: the best days of the year for good deeds.",
            "عشر ذي الحجة: أفضل أيام السنة للعمل الصالح."),
        "ما من أيامٍ العملُ الصالحُ فيها أحبُّ إلى الله من هذه الأيام", "أبو داود ٢٤٣٨",
        T("Il n'y a pas de jours où les bonnes œuvres sont plus aimées d'Allah que ces jours-ci (les dix jours).",
            "There are no days in which good deeds are more beloved to Allah than these days (the ten days).", ""))
    HijriCalendar.Event.ARAFAH -> EventInfo(
        T("Le 9 Dhou al-Hijja. Pour ceux qui ne font pas le Hajj, jeûner ce jour est une grande Sunna.",
            "The 9th of Dhu al-Hijja. For those not on Hajj, fasting this day is a great Sunnah.",
            "التاسع من ذي الحجة، وصيامه سنة مؤكدة لغير الحاج."),
        "صيام يوم عرفة أحتسب على الله أن يكفر السنة التي قبله والسنة التي بعده", "مسلم ١١٦٢",
        T("J'espère d'Allah que le jeûne du jour de Arafa efface les péchés de l'année d'avant et de l'année d'après.",
            "I hope from Allah that fasting the day of Arafah expiates the year before it and the year after it.", ""))
    HijriCalendar.Event.EID_ADHA -> EventInfo(
        T("La fête du sacrifice, le 10 Dhou al-Hijja : prière de l'Aïd puis sacrifice.",
            "The feast of sacrifice, the 10th of Dhu al-Hijja: the Eid prayer, then the sacrifice.",
            "عيد الأضحى، العاشر من ذي الحجة: صلاة العيد ثم الأضحية."),
        "فَصَلِّ لِرَبِّكَ وَانْحَرْ", "الكوثر ١٠٨: ٢",
        T("Prie donc pour ton Seigneur et sacrifie.", "So pray to your Lord and sacrifice.", ""))
    HijriCalendar.Event.TASHRIQ -> EventInfo(
        T("Les 11, 12 et 13 Dhou al-Hijja, jours de rappel d'Allah ; on n'y jeûne pas.",
            "The 11th, 12th and 13th of Dhu al-Hijja, days of remembering Allah; no fasting on them.",
            "أيام التشريق: الحادي عشر والثاني عشر والثالث عشر من ذي الحجة، لا يُصام فيها."),
        "أيام التشريق أيام أكل وشرب وذكر لله", "مسلم ١١٤١",
        T("Les jours de Tachriq sont des jours où l'on mange, boit et invoque Allah.",
            "The days of Tashriq are days of eating, drinking and remembering Allah.", ""))
    HijriCalendar.Event.ASHURA -> EventInfo(
        T("Le 10 Mouharram (avec le 9) : jour de jeûne recommandé.", "The 10th of Muharram (with the 9th): a recommended fast.",
            "العاشر من المحرم مع التاسع: يُستحب صيامه."),
        "وصيام يوم عاشوراء أحتسب على الله أن يكفر السنة التي قبله", "مسلم ١١٦٢",
        T("J'espère d'Allah que le jeûne de Achoura efface les péchés de l'année d'avant.",
            "I hope from Allah that fasting Ashura expiates the year before it.", ""))
    HijriCalendar.Event.WHITE_DAYS -> EventInfo(
        T("Jeûner les 13, 14 et 15 de chaque mois hégirien.", "Fasting the 13th, 14th and 15th of each Hijri month.",
            "صيام الثالث عشر والرابع عشر والخامس عشر من كل شهر هجري."),
        "إذا صمت من الشهر ثلاثة أيام فصم ثلاث عشرة وأربع عشرة وخمس عشرة", "الترمذي ٧٦١",
        T("Si tu jeûnes trois jours du mois, jeûne le 13, le 14 et le 15.", "If you fast three days of the month, fast the 13th, 14th and 15th.", ""))
}
