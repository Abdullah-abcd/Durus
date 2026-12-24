package com.durus.app.ui2.design

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.durus.app.R

/** Free fonts (SIL OFL 1.1, texts in assets/licences), in the app: nothing to download. */
val Figtree = FontFamily(
    Font(R.font.figtree_400, FontWeight.Normal), Font(R.font.figtree_500, FontWeight.Medium),
    Font(R.font.figtree_600, FontWeight.SemiBold), Font(R.font.figtree_700, FontWeight.Bold),
)
/** Arabic to read. */
val Naskh = FontFamily(Font(R.font.noto_naskh_arabic_400, FontWeight.Normal), Font(R.font.noto_naskh_arabic_700, FontWeight.Bold))
/** Names of scholars and the logo, nothing else. */
val Ruqaa = FontFamily(Font(R.font.aref_ruqaa_700, FontWeight.Bold))

object Type {
    private fun latin(size: Int, line: Int, weight: FontWeight, spacing: TextUnit = TextUnit.Unspecified) = TextStyle(
        fontFamily = Figtree, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = spacing,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )

    /** One per screen. */
    val screenTitle = latin(28, 34, FontWeight.Bold, (-0.02).em)
    /** The title of a big card, of a lesson. */
    val title = latin(20, 26, FontWeight.Bold, (-0.01).em)
    /** « Ensuite », « À découvrir »… */
    val section = latin(18, 24, FontWeight.Bold)
    /** The title of a row. */
    val strong = latin(16, 22, FontWeight.SemiBold)
    val body = latin(16, 24, FontWeight.Normal)
    /** Second line, in `text2`. */
    val small = latin(14, 20, FontWeight.Normal)
    /** Small line above a title. */
    val kicker = latin(14, 20, FontWeight.SemiBold)
    val button = latin(17, 22, FontWeight.Bold)
    val chip = latin(15, 20, FontWeight.SemiBold)
    /** The smallest size allowed. */
    val tiny = latin(13, 18, FontWeight.SemiBold)

    /** Arabic beside a Latin text of [latinSize]: a quarter bigger, always right to left. Use [com.durus.app.ui2.component.ArabicText]. */
    fun arabic(latinSize: Int = 14, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = Naskh, fontSize = (latinSize * 1.25f).sp, lineHeight = (latinSize * 1.25f * 1.7f).sp, fontWeight = weight,
        textDirection = TextDirection.Rtl, textAlign = TextAlign.Right, localeList = LocaleList("ar"),
    )

    fun calligraphy(size: Int) = TextStyle(
        fontFamily = Ruqaa, fontSize = size.sp, lineHeight = (size * 1.5f).sp, fontWeight = FontWeight.Bold,
        textDirection = TextDirection.Rtl, textAlign = TextAlign.Center, localeList = LocaleList("ar"),
    )
}
