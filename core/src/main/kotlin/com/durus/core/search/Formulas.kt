package com.durus.core.search

/**
 * What is said after a name out of respect, « صلى الله عليه وسلم », « qu'Allah l'agrée », « rahimahullah »: it is in thousands of
 * titles and is never what is looked for. Whole formulas only: « الصلاة على النبي » and « رحمة الله » are subjects.
 */
internal object Formulas {
    private const val HIM = "(?:ه|ها|هم|هما|هن)"
    private const val LLAH = "[a-z]*l+ah?[a-z]*"
    private const val ALAYHI = "al[ae]?[yi]+h[a-z]*"
    private const val THEM = "(?:him|her|them)"
    private const val PEACE = "(?:paix|prieres?|salut|benedictions?)"
    private const val BLESSING = "(?:peace|blessings?|prayers?)"

    /** On words made alike by `TextNorm`, one space between them. */
    private val said = Regex(
        listOf(
            "و?صلي الله(?: تعالي)?(?: و ?سلم)?(?: و ?بارك)? علي$HIM(?: و? ?علي)?(?: و? ?اله)?(?: و? ?(?:صحبه|اصحابه))?(?: اجمعين)?(?: و ?سلم)?(?: تسليما(?: كثيرا)?)?",
            "علي$HIM(?: افضل)?(?: الصلاه و ?السلام| السلام)", "سلام الله علي$HIM",
            "رضي الله(?: تعالي)? عن$HIM(?: و ?ارضا$HIM)?", "رضوان الله(?: تعالي)? علي$HIM(?: اجمعين)?",
            "رحم$HIM الله(?: تعالي)?(?: علي$HIM)?(?: رحمه واسعه)?", "غفر الله(?: تعالي)? ل$HIM",
            "(?:حفظ|وفق|سدد|رعا)$HIM الله(?: تعالي)?(?: و ?رعا$HIM)?",
            "عز و ?جل", "سبحانه(?: و ?تعالي)?", "تبارك و ?تعالي", "جل (?:جلاله|و ?علا)", "صلعم",
            "(?:que )?(?:(?:la|les|le) )?$PEACE(?: et (?:(?:la|les|le) )?$PEACE)?(?: d allah| de dieu)?(?: soit| soient)? sur (?:lui|elle|eux)", "sur lui (?:la |le )?$PEACE(?: et (?:(?:la|les|le) )?$PEACE)?",
            "qu (?:allah|dieu) (?:(?:le|la|les|l|lui|leur) (?:agree|preserve|protege|garde|benisse|(?:fasse|accorde)(?: sa)? misericorde)|soit satisfait (?:de |d )(?:lui|elle|eux))",
            "(?:may )?(?:(?:the|allah s|god s) )?$BLESSING(?: and (?:the )?$BLESSING)?(?: of (?:allah|god))?(?: be)? upon $THEM",
            "may (?:allah|god) (?:be pleased with|have mercy (?:on|upon)|preserve|protect|bless)(?: $THEM)?(?: and (?:preserve|protect|bless|grant))? (?:$THEM(?: peace)?|peace)",
            "s[ao]l+a?$LLAH(?: $LLAH)? ?$ALAYHI(?: (?:wa|oua|we|w) ?(?:ala )?a?lihi)?(?: (?:(?:wa|oua|we|w) )?(?:wa|oua)?s+[ae]l+[aei]*m[a-z]*)?",
            "$ALAYHI (?:(?:as|es|wa|oua) )?(?:s+al[a-z]*t (?:wa|oua) )?(?:(?:as|es) )?a?s+al+[aei]*m[a-z]*",
            "ra(?:dh?|z)[iy]+[a-z]*(?: $LLAH)? (?:ta ?ala )?an+(?:h|hou|hu|ha|hum|houm|huma|houma)", "ra[dz]h?[iy]+[a-z]*llah[a-z]*",
            "rahim[a-z]*llah[a-z]*", "rahimah[a-z]* $LLAH", "rahmat[a-z]*(?: $LLAH)? $ALAYHI", "h[ae]f[iy](?:dh?|z|dz)[a-z]*llah[a-z]*", "h[ae]f[iy](?:dh?|z|dz)ah[a-z]* $LLAH",
            "pbuh", "swt", "sws", "saws", "saaws", "psl", "(?<=\\b(?:prophete|prophet|messager|messenger|muhammad|mohammed|mohamed|mouhammad) )saw",
        ).joinToString("|", "(?<![^ ])(?:", ")(?![^ ])"),
    )

    /** The places of the words of a formula. [raws]: the same words as they were written, where « رحمة » is not « رحمه ». */
    fun places(tokens: List<String>, raws: List<String>): Set<Int> {
        val text = tokens.joinToString(" ")
        val starts = tokens.runningFold(0) { at, t -> at + t.length + 1 }
        val out = HashSet<Int>()
        for (m in said.findAll(text)) {
            val at = tokens.indices.filter { starts[it] in m.range }
            val mercy = tokens[at.first()] == "رحمه" && raws[at.first()].contains('ة') && at.none { tokens[it].startsWith("علي") }
            if (!mercy) out += at
        }
        return out
    }
}
