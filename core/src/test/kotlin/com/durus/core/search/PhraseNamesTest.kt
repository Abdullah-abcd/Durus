package com.durus.core.search

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Names as people type them, with only the names that the phone has, and what must be left out of the search (T-036, second round).
 * One line for each: `sentence | themes, "!theme" = must not be understood, "?word" = shown, "!?word" = shown nowhere | scholar, "-" = none | who is proposed, "-" = nobody`.
 */
class PhraseNamesTest {
    private val reader = PhraseReader(LinkedWords.table, PhoneNames.scholars)

    private fun wrong(line: String, inTitles: Boolean): String? {
        val (text, themes, who, maybe) = line.split('|').map { it.trim() }
        val u = runBlocking { reader.read(text) { inTitles } }
        val said = u.topics.filterIsInstance<Topic.Theme>().map { it.theme.fr }
        val scholar = u.topics.filterIsInstance<Topic.Scholar>().map { it.scholar.id }
        val shown = (u.topics.flatMap { it.typed } + u.notFound).joinToString(" ").lowercase()
        fun list(s: String) = s.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val bad = list(themes).filterNot { t ->
            when { t.startsWith("!?") -> t.drop(2) !in shown; t[0] == '!' -> t.drop(1) !in said; t[0] == '?' -> t.drop(1) in shown; else -> t in said }
        } + (if (who == "-") scholar.map { "scholar $it" } else if (scholar.singleOrNull()?.contains(who) == true) emptyList() else listOf("scholar $scholar"))
        val proposed = u.maybe.map { it.id }
        val wanted = if (maybe == "-") emptyList() else list(maybe)
        val badMaybe = wanted.size != proposed.size || wanted.any { w -> proposed.none { w in it } }
        return if (bad.isEmpty() && !badMaybe) null else "$text -> $said $scholar shown « $shown » maybe $proposed: wrong $bad${if (badMaybe) " maybe" else ""}"
    }

    private fun score(name: String, text: String) {
        val lines = text.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val bad = lines.mapNotNull { l -> wrong(l, false) ?: wrong(l, true) }
        println("$name: ${lines.size - bad.size} of ${lines.size}"); bad.forEach { println("  $it") }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** Written before anything was corrected. */
    @Test fun `sentences written before the correction`() = score("names, before", BEFORE)

    private companion object {
        const val BEFORE = """
            ابن عثيمين | | Outhaymîn | -
            فتاوى ابن عثيمين في الصيام | jeûne | Outhaymîn | -
            الشيخ محمد بن عثيمين رحمه الله | !?رحمه | Outhaymîn | -
            عبد المحسن العباد | | 'Abd al-Mouhsin Al-'Abbâd | -
            الشيخ عبد المحسن العباد شرح سنن أبي داود | hadith | 'Abd al-Mouhsin Al-'Abbâd | -
            صالح بن فوزان | | Sâlih Al-Fawzân | -
            الشيخ صالح بن فوزان حفظه الله والموسيقى | musique, !?حفظه | Sâlih Al-Fawzân | -
            ربيع بن هادي | | Rabî' | -
            محمد الإمام | | Mouhammad Al-Imâm | -
            الإمام الألباني | | Al-Albânî | -
            الشيخ بن باز والزكاة | zakat | Ibn Bâz | -
            عبد الله الجار الله | | Al-Jârallah | -
            Muhammad ibn Hizam | | Ibn Hizâm | -
            عبد الرازق البدر | | ar-Razzâq Al-Badr | -
            cheikh fawzan | ?fawzan | - | Sâlih Al-Fawzân, 'Abd al-'Azîz Al-Fawzân, 'Abdallah Al-Fawzân
            الشيخ الفوزان | ?الفوزان | - | Sâlih Al-Fawzân, 'Abd al-'Azîz Al-Fawzân, 'Abdallah Al-Fawzân
            fawzan et la musique | musique | - | Sâlih Al-Fawzân, 'Abd al-'Azîz Al-Fawzân, 'Abdallah Al-Fawzân
            فتوى الفوزان في التصوير | images | - | Sâlih Al-Fawzân, 'Abd al-'Azîz Al-Fawzân, 'Abdallah Al-Fawzân
            sheikh ruhayli on patience | patience | - | Soulaymân Ar-Rouhaylî, Ibrâhîm Ar-Rouhaylî
            الشيخ المدخلي | ?المدخلي | - | Zayd Al-Madkhalî, Rabî' Ibn Hâdî, Mouhammad Ibn Hâdî
            cheikh souhaymi | ?souhaymi | - | As-Souhaymî
            tafsir as-sa'di | exégèse | - | As-Sa'dî
            عبد الله الجبرين | | - | 'Abdallah Ibn Jibrîn, 'Abd al-'Azîz Al-Jibrîn
            cheikh ibn houmayd | ?houmayd | - | 'Abdallah Ibn Houmayd, Sâlih Ibn Houmayd, Ahmad Ibn Tâlib
            cheikh rabi | ?rabi | - | Rabî'
            الشيخ العباد | ?العباد | - | Al-'Abbâd
            cheikh al chinqiti | ?chinqiti | - | al-Amîn Ach-Chinqîtî, Al-Moukhtâr Ach-Chinqîtî
            boukhari | ?boukhari | - | -
            cheikh al boukhari | ?boukhari | - | -
            imam malik | ?malik | - | -
            abou bakr | ?bakr | - | -
            cheikh abdallah | ?abdallah | - | -
            الخميس | ?الخميس | - | -
            la bataille de badr | ?badr | - | -
            الحمد لله | ?الحمد | - | -
            حقوق الإنسان والعقل | ?العقل | - | -
            ابن رجب | | - | -
            aid moubarak | fête | - | -
            سيرة النبي صلى الله عليه وسلم | sira, !?صلى, !?وسلم | - | -
            زوجات الرسول صلى الله عليه وعلى آله وسلم | ?زوجات, !?عليه | - | -
            قصة موسى عليه السلام | ?موسى, !?السلام, !?عليه | - | -
            عمر بن الخطاب رضي الله عنه | ?الخطاب, !?رضي, !?عنه | - | -
            عائشة رضي الله عنها | ?عائشة, !?رضي | - | -
            الصلاة على النبي | prière | - | -
            فضل الصلاة على النبي صلى الله عليه وسلم | prière, !?صلى | - | -
            رحمة الله بعباده | ?رحمة | - | -
            le prophète que la paix soit sur lui et la patience | patience, !?paix | - | -
            omar qu'Allah l'agrée | ?omar, !?agr | - | -
            the prophet peace be upon him fasting | jeûne, !?peace | - | -
            abu bakr radiallahu anhu | ?bakr, !?radi | - | -
            cheikh al albani rahimahullah | !?rahim | Al-Albânî | -
            nouveau | !naissance et ‘aqiqa, ?nouveau | - | -
            un nouveau converti | !naissance et ‘aqiqa, ?converti | - | -
            prénom du nouveau-né | naissance et ‘aqiqa | - | -
            أبو بكر الصديق | !amitié, ?الصديق | - | -
            اختيار الصديق الصالح | amitié | - | -
            حاتم الحويني | ?حاتم, ?الحويني | - | -
            al rajhi bank | ?rajhi, ?bank | - | -
            طلعت رسلان | ?رسلان | - | -
            مسجد الراجحي | mosquée, ?الراجحي | - | -
        """
    }
}
