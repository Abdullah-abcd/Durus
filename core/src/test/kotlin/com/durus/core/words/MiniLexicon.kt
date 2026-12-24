package com.durus.core.words

/** A tiny word list written for the tests. No outside list is copied here. */
object MiniLexicon {
    val lexicon = MemoryLexicon(
        listOf(
            Lemma("عِلْم", 10, "علم", "n", "knowledge"),
            Lemma("كِتاب", 12, "كتب", "n", "book", "livre"),
            Lemma("ذَهَبَ", 40, "ذهب", "v", "to go"),
            Lemma("ذَهَب", 300, "ذهب", "n", "gold"),
            Lemma("الله", 1, null, "n", "God"),
            Lemma("صَلاة", 20, "صلو", "n", "prayer"),
            Lemma("قال", 2, "قول", "v", "to say"),
            Lemma("في", 3, null, "p", "in"),
            Lemma("دِين", 30, "دين", "n", "religion"),
            Lemma("والِد", 90, "ولد", "n", "father"),
            Lemma("شَيْخ", 8, "شيخ", "n", "sheikh"),
            Lemma("فَهِمَ", 80, "فهم", "v", "to understand"),
            Lemma("هُم", 9, null, "p", "they"),
            Lemma("مُسْلِم", 25, "سلم", "n", "Muslim"),
            Lemma("طَلَب", 60, "طلب", "n"),
            Lemma("جَمَعَ", 70, "جمع", "v", "to gather"),
            Lemma("أُمِّيّ", 500, "ءمم", "n", "unlettered"),
            Lemma("سِرّ", 400, "سرر", "n", "secret", sure = false),
        ),
        mapOf("يقول" to listOf("قال"), "الكتب" to listOf("كِتاب"), "كتب" to listOf("كِتاب"), "فيه" to listOf("في", "absent")),
    )
}
