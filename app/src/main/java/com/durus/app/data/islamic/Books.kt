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

    /** Its name in the user's language (most cannot read Arabic). */
    val title: com.durus.app.data.hub.T
        get() = when (this) {
            THALATHA -> com.durus.app.data.hub.T("Les trois fondements", "The Three Fundamental Principles", arabic)
            QAWAID -> com.durus.app.data.hub.T("Les quatre règles", "The Four Principles", arabic)
            NAWAQID -> com.durus.app.data.hub.T("Les annulatifs de l’islam", "The Nullifiers of Islam", arabic)
            TAWHID -> com.durus.app.data.hub.T("Le livre du Tawhid", "The Book of Tawhid", arabic)
            KASHF -> com.durus.app.data.hub.T("Dissiper les ambiguïtés", "Removal of the Doubts", arabic)
            WASITIYYA -> com.durus.app.data.hub.T("La croyance al-Wasitiyya", "Al-Aqida al-Wasitiyya", arabic)
            ARBAIN -> com.durus.app.data.hub.T("Les quarante hadiths de an-Nawawi", "An-Nawawi’s Forty Hadith", arabic)
            ADAB -> com.durus.app.data.hub.T("Les règles de la marche vers la prière", "Etiquettes of Walking to the Prayer", arabic)
            UMDAH -> com.durus.app.data.hub.T("’Umdat al-Ahkam (hadiths des jugements)", "’Umdat al-Ahkam (hadith of rulings)", arabic)
            BULUGH -> com.durus.app.data.hub.T("Bulugh al-Maram", "Bulugh al-Maram", arabic)
            RIYAD -> com.durus.app.data.hub.T("Les jardins des vertueux", "Gardens of the Righteous", arabic)
            SUNNA_AHMAD -> com.durus.app.data.hub.T("Les fondements de la Sunna (Ahmad)", "Foundations of the Sunnah (Ahmad)", arabic)
            BARBAHARI -> com.durus.app.data.hub.T("Explication de la Sunna (al-Barbahari)", "Explanation of the Sunnah (al-Barbahari)", arabic)
            AJURRUMIYYA -> com.durus.app.data.hub.T("Al-Ajurrumiyya (grammaire arabe)", "Al-Ajurrumiyya (Arabic grammar)", arabic)
            RAMADAN_MAJALIS -> com.durus.app.data.hub.T("Les séances du mois de Ramadan", "Sittings of the Month of Ramadan", arabic)
            MANASIK -> com.durus.app.data.hub.T("Les rites du Hajj et de la Omra", "The Rites of Hajj and Umrah", arabic)
        }

    /** Other ways titles name it. */
    private val other: List<String>
        get() = when (this) {
            THALATHA -> listOf("ثلاثة الأصول", "الأصول الثلاثة")
            NAWAQID -> listOf("نواقض الاسلام")
            ARBAIN -> listOf("الأربعين النووية", "الاربعين النووية")
            WASITIYYA -> listOf("الواسطية")
            BARBAHARI -> listOf("شرح السنة للبربهاري", "البربهاري")
            AJURRUMIYYA -> listOf("الآجرومية", "الأجرومية", "الاجرومية")
            else -> emptyList()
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
        fun of(title: String): Book? = entries.firstOrNull { b -> b.arabic in title || b.other.any { it in title } }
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
