package com.durus.app.data.islamic

/**
 * Fundamental books every Muslim studies, in the usual order of learning. Each one opens the
 * explanations (playlists) given by the scholars of the whitelist, found by the Arabic title.
 */
enum class Book(val arabic: String, val latin: String, val query: String) {
    THALATHA("الأصول الثلاثة", "Al-Usul ath-Thalatha", "شرح الأصول الثلاثة"),
    QAWAID("القواعد الأربع", "Al-Qawa'id al-Arba'", "شرح القواعد الأربع"),
    NAWAQID("نواقض الإسلام", "Nawaqid al-Islam", "شرح نواقض الإسلام"),
    TAWHID("كتاب التوحيد", "Kitab at-Tawhid", "شرح كتاب التوحيد"),
    KASHF("كشف الشبهات", "Kashf ash-Shubuhat", "شرح كشف الشبهات"),
    WASITIYYA("العقيدة الواسطية", "Al-'Aqida al-Wasitiyya", "شرح العقيدة الواسطية"),
    ARBAIN("الأربعون النووية", "Al-Arba'un an-Nawawiyya", "شرح الأربعين النووية"),
    ADAB("آداب المشي إلى الصلاة", "Adab al-Mashy ila as-Salah", "شرح آداب المشي إلى الصلاة"),
    UMDAH("عمدة الأحكام", "'Umdat al-Ahkam", "شرح عمدة الأحكام"),
    BULUGH("بلوغ المرام", "Bulugh al-Maram", "شرح بلوغ المرام"),
    RIYAD("رياض الصالحين", "Riyad as-Salihin", "شرح رياض الصالحين"),
    SUNNA_AHMAD("أصول السنة", "Usul as-Sunna", "شرح أصول السنة للإمام أحمد"),
    BARBAHARI("شرح السنة", "Sharh as-Sunna (al-Barbahari)", "شرح السنة للبربهاري"),
    AJURRUMIYYA("الآجرومية", "Al-Ajurrumiyya", "شرح الآجرومية"),
    RAMADAN_MAJALIS("مجالس شهر رمضان", "Majalis Shahr Ramadan", "مجالس شهر رمضان"),
    MANASIK("مناسك الحج والعمرة", "Manasik al-Hajj wa al-'Umra", "شرح مناسك الحج والعمرة");

    /** Where it stands in the path: what a beginner reads first. */
    val level: com.durus.app.data.hub.Level
        get() = when (this) {
            THALATHA, QAWAID, NAWAQID, ARBAIN, ADAB, AJURRUMIYYA, RAMADAN_MAJALIS, MANASIK -> com.durus.app.data.hub.Level.BEGINNER
            TAWHID, KASHF, WASITIYYA, UMDAH, RIYAD, SUNNA_AHMAD -> com.durus.app.data.hub.Level.INTERMEDIATE
            BULUGH, BARBAHARI -> com.durus.app.data.hub.Level.ADVANCED
        }

    /** A book for the season (Ramadan, Hajj), put forward when it comes. */
    val season: Set<com.durus.app.data.islamic.HijriCalendar.Event>
        get() = when (this) {
            RAMADAN_MAJALIS -> setOf(HijriCalendar.Event.RAMADAN, HijriCalendar.Event.LAST_TEN)
            MANASIK -> setOf(HijriCalendar.Event.DHUL_HIJJAH_TEN, HijriCalendar.Event.ARAFAH)
            else -> emptySet()
        }

    companion object {
        /** The book a list (a playlist title) explains, if any. */
        fun of(title: String): Book? = entries.firstOrNull { it.arabic in title }
    }

    /** Usually studied after this book (a suggestion, nothing is locked). */
    val after: Book?
        get() = when (this) {
            QAWAID, TAWHID -> THALATHA
            NAWAQID -> QAWAID
            KASHF, WASITIYYA -> TAWHID
            SUNNA_AHMAD -> WASITIYYA
            BARBAHARI -> SUNNA_AHMAD
            UMDAH -> ARBAIN
            BULUGH -> UMDAH
            else -> null
        }
}
