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
    AJURRUMIYYA("الآجرومية", "Al-Ajurrumiyya", "شرح الآجرومية");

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
