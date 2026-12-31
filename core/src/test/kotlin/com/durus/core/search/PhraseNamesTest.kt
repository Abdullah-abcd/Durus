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

    /** Others, written once the correction was finished; first score 29 of 30, the last one then corrected. */
    @Test fun `sentences written after the correction`() = score("names, after", AFTER)

    private fun ask(text: String) = runBlocking { reader.read(text) { true } }
    private fun Understood.scholar() = topics.filterIsInstance<Topic.Scholar>().singleOrNull()?.scholar

    /** All 216, in the three languages: he alone, no word left over. It is also what the field holds once « Lequel ? » is answered. */
    @Test fun `every whole name`() {
        val bad = PhoneNames.scholars.flatMap { s ->
            (s.names + listOf("fr", "en", "ar").map { Understood(emptyList()).choosing(s, it) }).distinct().flatMap { n -> listOf(n.substringBefore(" ("), "cheikh ${n.substringBefore(" (")}") }.mapNotNull { n ->
                val u = ask(n)
                if (u.scholar()?.id == s.id && u.topics.size == 1 && u.maybe.isEmpty()) null else "$n -> ${u.topics.map { it.label("fr") }} ${u.maybe.map { it.id }} ${u.notFound}"
            }
        }
        println("whole names: wrong ${bad.size}"); bad.forEach { println("  $it") }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** « حاتم الحويني »: with the first name of nobody of the list, every family name is somebody else. */
    @Test fun `another first name is another person`() {
        val bad = PhoneNames.scholars.flatMap { s -> s.names.map { it.substringBefore(" (") } }.filter { ' ' in it }.flatMap { n ->
            val arabic = n.any { it in '\u0600'..'\u06FF' }
            val words = n.split(' ')
            val from = words.indexOfLast { it.lowercase() in setOf("ibn", "abd", "'abd", "âl", "بن", "عبد", "آل") }.takeIf { it == words.lastIndex - 1 } ?: words.lastIndex
            val family = words.drop(from).joinToString(" ")
            (if (arabic) listOf("حاتم", "الشيخ وائل") else listOf("Hatem", "cheikh Wael")).map { "$it $family" }
        }.distinct().mapNotNull { t -> ask(t).let { u -> (u.scholar()?.id ?: u.maybe.firstOrNull()?.id)?.let { "$t -> $it" } } }
        println("another first name: wrong ${bad.size}"); bad.forEach { println("  $it") }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** Every way the file writes them: he, or he among those proposed; never another. Only [NOBODY] is not understood, each for its reason. */
    @Test fun `every usual name`() {
        var he = 0; var among = 0
        val mute = ArrayList<String>(); val other = ArrayList<String>()
        for (s in PhoneNames.scholars) for (n in PhoneNames.usual[s.id]!!) {
            val u = ask(n)
            when { u.scholar()?.id == s.id -> he++; u.scholar() != null -> other += "$n -> ${u.scholar()!!.id}"; u.maybe.any { it.id == s.id } -> among++; u.maybe.isNotEmpty() -> other += "$n -> ${u.maybe.map { it.id }}"; else -> mute += n }
        }
        val told = NOBODY.lines().flatMap { it.substringAfter(':').split('|') }.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        println("usual names: he $he, among others $among, nobody ${mute.size}, another ${other.size}"); (mute - told).forEach { println("  nobody: $it") }; other.forEach { println("  other: $it") }; println("  told but found: ${told - mute.toSet()}")
        assertTrue("$other", other.isEmpty()); assertTrue("${mute - told}", mute.toSet() == told)
    }

    private companion object {
        const val NOBODY = """
            first a word, a month, a book: jami | العباد
            somebody of the past: ابن زيد | ابن مبارك | ابن سلمان | ابن نصر | محمد بن نصر | ابن شاكر | ابن رسلان | ابن حسان | ابن يعقوب | محمد بن يعقوب | حسن البنا | ابن مسعود | عمر بن مسعود | ابن جابر | ابن يوسف | محمد بن يوسف
            made by a machine, « عبد » or « أبو » cut from the name: بكر بن زيد | بكر زيد | عبد السلام الكريم | عبد الله العزيز العقيل | عبد الرزاق المحسن البدر | عبد الله المحسن التركي | عبد الله الرحيم البخاري | صالح العزيز السندي | ناصر الكريم العقل | عبد الرحمن الخالق | محمد اللطيف | سعيد العظيم | حسن الوهاب البنا | محمد الوهاب البنا
            made by a machine, « ibn » put before a family name or a piece lost: ابن طالب | صالح بن طالب | محمد الدين | ابن فريد | ابن بالي | طارق الله | ابن جمعة | ابن ماضي | ابن شريفي | ابن ظهير | عبد الله الله | ابن رحماني | ابن رباني
        """
        const val AFTER = """
            فتاوى الشيخ ابن سعدي رحمه الله تعالى | !?رحمه | As-Sa'dî | -
            ibn saadi et la patience | patience | As-Sa'dî | -
            cheikh otheimine et le voile | voile | Outhaymîn | -
            محمد بن هادي وخطر البدع | innovation | Mouhammad Ibn Hâdî | -
            عبد السلام بن برجس | | Ibn Bourjis | -
            دروس الشيخ العصيمي في التجويد | tajwid | 'Ousaymî | -
            خطبة الشيخ محمد رسلان عن الموت | mort | Raslân | -
            le divorce selon ibn baz | divorce | Ibn Bâz | -
            sheikh al fawzan hafidhahullah and the hijab | voile, !?hafidh | - | Sâlih Al-Fawzân, 'Abd al-'Azîz Al-Fawzân, 'Abdallah Al-Fawzân
            الشيخ الشنقيطي والتفسير | exégèse | - | al-Amîn Ach-Chinqîtî, Al-Moukhtâr Ach-Chinqîtî
            cheikh dawsari | ?dawsari | - | 'Abd ar-Rahmân Ad-Dawsarî, Yâsir Ad-Dawsarî
            الحذيفي سورة البقرة | sourate | - | 'Alî Al-Houdhayfî, Ahmad Al-Houdhayfî
            cheikh bazmoul | ?bazmoul | - | Mouhammad Bâzmoûl, Ahmad Bâzmoûl
            عبد الله العدني | | 'Abdallah Ibn Mar'î | -
            الشيخ البدر وعقوق الوالدين | parents | - | 'Abd al-Mouhsin Al-'Abbâd, ar-Razzâq Al-Badr
            خالد الفوزان | ?الفوزان | - | -
            mourad ferkous | ?ferkous | - | Farkoûs
            nabil al awadi | ?awadi | - | -
            sahih al boukhari | ?boukhari | - | -
            الإمام ابن حجر رحمه الله | ?حجر, !?رحمه | - | -
            الأنصاري | ?الأنصاري | - | -
            salman al farissi radhia allahou anhou | ?salman, !?radhia, !?anhou | - | -
            mariage du prophète sallallahou alayhi wa sallam | mariage, !?sallallahou, !?alayhi | - | -
            Jésus paix sur lui | ?jésus, !?paix | - | -
            موت الرسول عليه الصلاة والسلام | mort, !prière, !?والسلام | - | -
            الصلاة والسلام على رسول الله | prière | - | -
            كيف ننال رحمة الله | ?رحمة | - | -
            la paix dans le foyer | ?paix | - | -
            les nouveaux musulmans | !naissance et ‘aqiqa, ?nouveaux | - | -
            حسن اختيار الأصدقاء | amitié | - | -
        """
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
