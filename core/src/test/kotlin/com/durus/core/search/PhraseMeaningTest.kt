package com.durus.core.search

import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What is understood of a sentence, and above all what must not be claimed: a companion, a prophet or an imam of the past is never
 * taken for a scholar of today, a word is not linked because it begins like another, and an unread word is told.
 * One line for each: `sentence | themes, "!theme" = must not be understood, "?word" = shown (topic or not found) | scholar, "-" = none`.
 */
class PhraseMeaningTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "data/scholars.json").exists() }
    private val file = Json.parseToJsonElement(File(root, "data/scholars.json").readText()).jsonArray.map { it.jsonObject }
    private fun names(s: JsonObject) = s["names"]!!.jsonArray.map { it.jsonPrimitive.content }
    private val scholars = file.map { s -> ScholarName(s["name"]!!.jsonPrimitive.content, names(s)) }
    /** As the catalogue of the phone gives them: one name for each language. */
    private val onPhone = file.map { s ->
        val fr = s["name"]!!.jsonPrimitive.content
        ScholarName(fr, listOfNotNull(fr, names(s).firstOrNull { n -> n != fr && n.any { it in 'A'..'Z' } }, s["name_ar"]?.jsonPrimitive?.contentOrNull ?: names(s).last()))
    }

    private fun wrong(line: String, reader: PhraseReader): String? {
        val (text, themes, who) = line.split('|').map { it.trim() }
        val u = runBlocking { reader.read(text) { false } }
        val said = u.topics.filterIsInstance<Topic.Theme>().map { it.theme.fr }
        val scholar = u.topics.filterIsInstance<Topic.Scholar>().map { it.scholar.id }
        val shown = (u.topics.flatMap { it.typed } + u.notFound).joinToString(" ").lowercase()
        val bad = themes.split(',').map { it.trim() }.filter { it.isNotEmpty() }.filterNot { t ->
            when (t[0]) { '!' -> t.drop(1) !in said; '?' -> t.drop(1) in shown; else -> t in said }
        } + (if (who == "-") scholar.map { "scholar $it" } else if (scholar.singleOrNull()?.contains(who) == true) emptyList() else listOf("scholar $scholar"))
        return if (bad.isEmpty()) null else "$text -> $said $scholar not found ${u.notFound}: wrong $bad"
    }

    private fun score(name: String, text: String): List<String> {
        val lines = text.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val bad = listOf("data" to scholars, "phone" to onPhone).flatMap { (from, list) ->
            val reader = PhraseReader(LinkedWords.table, list)
            lines.mapNotNull { wrong(it, reader) }.also { println("$name, names of the $from: ${lines.size - it.size} of ${lines.size}"); it.forEach { w -> println("  $w") } }
        }
        return bad
    }

    /** Written before anything was corrected (T-036, 24/12/2026). */
    @Test fun `sentences written before the correction`() { val bad = score("new sentences", NEW); assertTrue(bad.joinToString("\n"), bad.isEmpty()) }

    /** Those of the tester who found the faults. */
    @Test fun `sentences of the tester`() { val bad = score("tester", FOUND); assertTrue(bad.joinToString("\n"), bad.isEmpty()) }

    /** Others, written once the correction was finished: first score 65 of 70; those that failed were then corrected too. */
    @Test fun `sentences written after the correction`() { val bad = score("after", AFTER); assertTrue(bad.joinToString("\n"), bad.isEmpty()) }

    private fun scholarsIn(text: String, list: List<ScholarName>) = runBlocking { PhraseReader(LinkedWords.table, list).read(text) { false } }.topics.filterIsInstance<Topic.Scholar>().map { it.scholar.id }

    @Test fun `nobody of the past is a scholar of today`() {
        val names = PAST.split('|', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        val around = listOf("%s", "l'histoire de %s", "imam %s", "قصة %s رضي الله عنه", "%s jeûne", "قال %s في الصلاة")
        val bad = listOf(scholars, onPhone).flatMap { l -> val r = PhraseReader(LinkedWords.table, l); names.flatMap { n -> around.map { it.format(n) } }.mapNotNull { t -> runBlocking { r.read(t) { false } }.topics.filterIsInstance<Topic.Scholar>().firstOrNull()?.let { "$t -> ${it.scholar.id}" } } }
        println("past: ${names.size} names, wrong ${bad.size}"); assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** Whoever is found by his own name is himself, and one word of it says nobody, unless it is one of the short forms. */
    @Test fun `every scholar by his name`() {
        for ((from, list) in listOf("data" to scholars, "phone" to onPhone)) {
            val r = ScholarNames(list)
            fun find(t: String) = r.find(com.durus.core.text.TextNorm.tokens(t))?.first?.id
            val other = list.flatMap { s -> s.names.mapNotNull { n -> find(n)?.takeIf { it != s.id }?.let { "$n -> $it" } } }
            assertTrue("$other", other.isEmpty())
            val mute = onPhone.filter { s -> s.names.none { find(it) == s.id } }.map { it.id }
            val muteArabic = onPhone.filter { s -> find(s.names.last()) != s.id }.map { it.names.last() }
            println("$from: ${list.size} scholars, by no name $mute, not by the Arabic one $muteArabic")
            assertTrue("$mute", mute.isEmpty())
            val alone = list.flatMap { it.names }.flatMap { com.durus.core.text.TextNorm.tokens(it) }.toSet().mapNotNull(::find).toSet()
            assertTrue("$alone", alone.size == 20)
        }
    }

    /** A page pasted by mistake: its beginning is read, the person is told, and it takes no time. */
    @Test fun `a long text`() {
        val reader = PhraseReader(LinkedWords.table, scholars)
        for (text in listOf(List(6_000) { "motinconnu$it" }.joinToString(" "), "jeûne ".repeat(60_000), "ز".repeat(500_000), "الصيام و".repeat(30_000), List(6_000) { "صلاحك$it" }.joinToString("\n"))) {
            var asked = 0
            val start = System.nanoTime()
            val u = runBlocking { reader.read(text) { asked++; true } }
            val ms = (System.nanoTime() - start) / 1_000_000
            println("long: ${text.length} letters, $asked questions, $ms ms, ${u.topics.size} topics")
            assertTrue("$ms ms", ms < 1_000); assertTrue(u.cut); assertTrue(asked <= 2 * PhraseReader.MOST_WORDS); assertTrue(u.topics.size <= PhraseReader.MOST_TOPICS)
        }
        val sentence = "est-ce que je peux jeûner pendant le voyage du hajj si je suis malade et que je prends des médicaments tous les jours"
        val u = runBlocking { reader.read("  $sentence  ") { false } }
        assertTrue(!u.cut && u.topics.size == 5)
        // Not one word is dropped in silence when there are too many.
        val many = List(20) { "sujet${'a' + it}x" }
        val all = runBlocking { reader.read(many.joinToString(" ")) { true } }
        assertTrue(many.all { it in all.topics.flatMap { t -> t.typed } + all.notFound })
    }

    private companion object {
        const val PAST = """
            أبو بكر الصديق|أبو بكر|عمر بن الخطاب|عمر الفاروق|عثمان بن عفان|علي بن أبي طالب|طلحة بن عبيد الله|الزبير بن العوام|عبد الرحمن بن عوف|سعد بن أبي وقاص|سعيد بن زيد|أبو عبيدة بن الجراح
            خالد بن الوليد|عبد الله بن مسعود|عبد الله بن عباس|عبد الله بن عمر|عبد الله بن الزبير|عبد الله بن زيد|عبد الله بن جعفر|ابن مسعود|ابن عباس|ابن عمر|معاذ بن جبل|زيد بن ثابت|زيد بن حارثة|أنس بن مالك|جابر بن عبد الله
            حسان بن ثابت|حكيم بن حزام|عقبة بن عامر الجهني|عبد الله بن أنيس الجهني|أبو سعيد الخدري|سعد بن معاذ|أسامة بن زيد|الحسن بن علي|الحسين بن علي|محمد بن علي بن أبي طالب|عائشة|خديجة بنت خويلد|فاطمة بنت محمد|أم سلمة
            آدم|نوح|إبراهيم|إسماعيل|إسحاق|يعقوب|يوسف بن يعقوب|موسى|هارون|داود|سليمان|أيوب|يحيى|عيسى|صالح|محمد رسول الله|محمد بن عبد الله|الخضر|لقمان
            الإمام مالك|مالك بن أنس|أحمد بن حنبل|محمد بن إدريس الشافعي|أبو حنيفة|محمد بن إسماعيل البخاري|أبو عبد الله البخاري|الإمام مسلم|أبو داود|الترمذي|النسائي|ابن ماجه|عبد الله بن المبارك|ابن المبارك|سفيان الثوري|سعيد بن جبير
            سعيد بن المسيب|الحسن البصري|محمد بن سيرين|محمد بن نصر المروزي|محمد بن نصر|عبد الرحمن بن القاسم|عبد الرحمن بن مهدي|ابن تيمية|ابن القيم|ابن كثير|ابن رجب|ابن حجر العسقلاني|ابن قدامة|ابن عقيل|ابن حزم|ابن عبد البر|النووي|الذهبي
            محمد بن عبد الوهاب|عبد الرحمن بن حسن|سليمان بن عبد الله|عمر بن عبد العزيز|صلاح الدين الأيوبي|حسن البنا|نور الدين|محمد المهدي|ابن زيد|ابن جابر|ابن يوسف|ابن نصر|ابن حسان
            abou bakr as-siddiq|abu bakr|abu bakr al siddiq|omar ibn al khattab|umar ibn al-khattab|othman ibn affan|ali ibn abi talib|ali ibn abou talib|talha|zubayr ibn al awwam|abd ar rahman ibn awf|abdurrahman ibn awf|saad ibn abi waqqas|said ibn zayd
            khalid ibn al walid|khaled ibn walid|abdullah ibn masud|abdallah ibn mas'oud|abdullah ibn abbas|abdallah ibn omar|ibn umar|ibn zubayr|muadh ibn jabal|zayd ibn thabit|zayd ibn harithah|anas ibn malik|jabir ibn abdullah|hassan ibn thabit|hakim ibn hizam
            aicha|aisha|khadija|fatima|oum salama|hassan et hussein|hussein ibn ali|bilal|salman al farisi|moussa|musa|issa|jesus|ibrahim|ismail|youssouf|yusuf|nouh|adam|soulayman|sulayman|dawud|ayyoub|yahya|zakariya|mohammed|le prophète mohammed|prophet muhammad
            malik|malik ibn anas|ahmad ibn hanbal|ahmed ibn hanbal|shafi'i|abou hanifa|boukhari|al-bukhari|muhammad al bukhari|mohammed ibn ismail al boukhari|abu abdullah al bukhari|muslim|abou dawoud|tirmidhi|ibn majah|abdullah ibn mubarak|ibn mubarak
            said ibn jubayr|said ibn al musayyib|hassan al basri|hasan al-basri|ibn sirin|ibn taymiyyah|ibn al qayyim|ibn kathir|ibn rajab|ibn hajar|ibn hazm|ibn aqil|ibn al qasim|nawawi|muhammad ibn abd al wahhab|mohamed abdelwahab|mohammed ben abdelwahhab
            omar ibn abdelaziz|umar ibn abd al aziz|salah ad-din|saladin|nour eddine|hassan al banna|hasan al-banna|mohammed al mahdi
        """
        const val AFTER = """
            le musulman et sa famille | famille, !mécréance | -
            la mère de moussa | parents, ?moussa | -
            الصبر على البلاء | patience, épreuves | -
            le divorce chez l'imam malik | divorce, ?malik | -
            tafsir ibn kathir | exégèse | -
            fatwas de cheikh al albani | | Al-Albânî
            ibn al uthaymin zakat | zakat | Outhaymîn
            الشيخ ابن باز رحمه الله | | Ibn Bâz
            فتاوى العثيمين | | Outhaymîn
            الشيخ سليمان الرحيلي | | Soulaymân Ar-Rouhaylî
            الشيخ عبد الرزاق البدر الأذكار | évocation | ar-Razzâq Al-Badr
            sheikh saleh al-fawzan on taqwa | taqwa | Sâlih Al-Fawzân
            salih al-luhaydan | | Al-Louhaydân
            uthman al khamis chiites | chiites | Al-Khamîs
            le jour du vendredi quand on voyage | vendredi, voyage | -
            wash on friday | vendredi, ?wash | -
            صلاة الجمعة للمسافر | vendredi, voyage | -
            se marier avec une non musulmane | mariage, mécréance | -
            travailler dans une banque | travail, ?banque | -
            les voix des femmes | femme, !foi, ?voix | -
            soigner la jalousie | soigner, mauvais œil | -
            manger avec la main gauche | nourriture, ?gauche | -
            dormir après fajr | sommeil, ?fajr | -
            sleeping before isha | sommeil | -
            tuer une fourmi | ?tuer, ?fourmi | -
            avoir un chien à la maison | animaux | -
            les anges de la mort | anges, mort | -
            marriage without wali | mariage, ?wali | -
            married women working | mariage, femme, travail | -
            payed zakat late | zakat, ?late | -
            how to stop lying | mensonge | -
            zakat on gold | zakat, ?gold | -
            la prière du fajr en retard | prière, ?fajr, ?retard | -
            voile au travail | voile, travail | -
            voyage en bateau à voiles | voyage, ?bateau | -
            est-ce un péché de dessiner | péché, ?dessiner | -
            pecher en mer | ?mer | -
            mon patient refuse les soins | !patience, ?patient | -
            soyez patients | patience | -
            la grave maladie de mon père | maladie, parents, !tombe | -
            visiting graves | tombe | -
            fast food | !jeûne, ?fast | -
            speak fast | !jeûne, ?fast | -
            I fast on mondays | jeûne | -
            الصحة | ?الصحة, !compagnons | -
            لجنة الفتوى | !paradis, ?لجنة | -
            مكان بعيد | !fête, ?بعيد | -
            السفر الى الخارج | voyage, !khawarij | -
            صوت المرأة | femme, ?صوت | -
            أبي مريض | maladie | -
            الأسواق المالية | !argent, ?المالية | -
            الزوجان | mariage | -
            صلاتي وصيامي | prière, jeûne | -
            زكاتهم | zakat | -
            الدولة الحديثة | !hadith, ?الحديثة | -
            الأحاديث الضعيفة | hadith | -
            istikhra | istikhâra | -
            abblutions | ablutions | -
            mariaje | mariage | -
            الصلااة | prière | -
            innovatoin | innovation | -
            invitation à manger | nourriture, !invocation, ?invitation | -
            lire un livre | ?lire | -
            les droits des voisins | droits, voisin | -
            is music a sin | musique, péché | -
            single mother | parents, !péché, ?single | -
            the mercy of Allah | ?mercy | -
            hopeless | !crainte d’Allah, ?hopeless | -
            pain au chocolat | ?pain | -
            la paix | ?paix | -
            les pères | parents | -
        """
        const val NEW = """
            abou hourayra | ?hourayra | -
            أبو هريرة رضي الله عنه | ?هريرة | -
            عثمان بن عفان | ?عفان | -
            la vie de othman ibn affan | ?affan | -
            علي بن أبي طالب | ?طالب | -
            ali ibn abi talib | ?talib | -
            خالد بن الوليد | ?خالد | -
            khalid ibn al walid | ?khalid | -
            عبد الله بن مسعود | ?مسعود | -
            ibn mas'oud | ?mas'oud | -
            عبد الله بن عباس | ?عباس | -
            سعد بن أبي وقاص | ?سعد | -
            جابر بن عبد الله | ?جابر | -
            bilal ibn rabah | ?bilal | -
            fatima fille du prophète | ?fatima | -
            khadija | ?khadija | -
            قصة يوسف عليه السلام | ?يوسف | -
            the story of prophet yusuf | ?yusuf | -
            l'histoire de ibrahim et ismail | ?ismail | -
            قصة الخضر | ?الخضر | -
            sourate maryam | sourate, !mariage | -
            عيسى ابن مريم | ?عيسى | -
            imam ahmad ibn hanbal | ?hanbal | -
            الإمام الشافعي | ?الشافعي | -
            abou hanifa | ?hanifa | -
            ibn taymiyya | ?taymiyya | -
            ابن القيم | ?القيم | -
            محمد بن عبد الوهاب | ?الوهاب | -
            mohammed ibn abdelwahhab tawhid | tawhid | -
            أبو عبد الله البخاري | ?البخاري | -
            hassan al banna | ?banna | -
            شرح ابن عقيل | ?عقيل | -
            عمر بن عبد العزيز | ?عمر | -
            abdullah ibn mubarak | ?mubarak | -
            الفوزان | ?الفوزان | -
            al fawzan divorce | divorce, ?fawzan | -
            cheikh mohammed | | -
            ibn humayd | ?humayd | -
            حقوق العباد | ?العباد | -
            الشيخ صالح الفوزان | | Al-Fawzân
            salih al fawzan mariage | mariage | Sâlih Al-Fawzân
            عبد العزيز بن باز | | Ibn Bâz
            cheikh ibn baz jeûne | jeûne | Ibn Bâz
            fatwa ibn otheimine voyage | voyage | Outhaymîn
            الألباني | | Al-Albânî
            sheikh albani hadith | hadith | Al-Albânî
            عبد الرزاق البدر | | ar-Razzâq Al-Badr
            abderrazzaq al badr | | ar-Razzâq Al-Badr
            souleymane rouhayli | | Soulaymân Ar-Rouhaylî
            سليمان الرحيلي الصلاة | prière | Soulaymân Ar-Rouhaylî
            cheikh ferkous | | Farkoûs
            muqbil ibn hadi | | Mouqbil
            عبد العزيز آل الشيخ | | Âl ach-Cheikh
            abdelaziz al sheikh | | 'Abd al-'Azîz Âl ach-Cheikh
            la pêche en mer | !péché, ?pêche | -
            aller pêcher le week-end | !péché, ?pêcher | -
            les grands péchés | péché | -
            un patient en chirurgie | !patience, ?patient | -
            how to be patient | patience | -
            j'ai deux fois raté fajr | !foi | -
            mal au foie | !foi, ?foie | -
            la foi augmente et diminue | foi | -
            les pays du golfe | !argent, ?pays | -
            vierge marie | !mariage, ?marie | -
            mon cousin s'est marié | mariage | -
            il est marin | !mariage, ?marin | -
            c'est grave de mentir | !tombe, mensonge | -
            the questions of the grave | tombe | -
            je tombe souvent | !tombe, ?tombe | -
            memorize quran fast | Coran, !jeûne, ?fast | -
            can I fast while travelling | jeûne, voyage | -
            العلاج الحديث | !hadith, ?الحديث | -
            علم الحديث | hadith | -
            hell | enfer | -
            hello brother | !enfer, ?hello | -
            hellfire | enfer | -
            singing quran | Coran, !péché | -
            un seul singe | !péché, ?singe | -
            the wind | !alcool, ?wind | -
            grace à dieu | !tombe, ?grace | -
            السوريا | !sourate, ?السوريا | -
            شركة التأمين | !polythéisme, ?شركة | -
            شركات | !polythéisme, ?شركات | -
            zakat des sociétés | zakat, ?sociétés | -
            avoir ses règles et lire le coran | règles des femmes, Coran | -
            mes règles sont en retard | règles des femmes | -
            les règles du mariage | mariage, !règles des femmes | -
            jeûne pendant les règles de la femme | jeûne, règles des femmes | -
            droits du mari | mariage, ?droits | -
            la fornication | zina | -
            الزنا | zina | -
            pensées de suicide | suicide | -
            suicidal thoughts | suicide | -
            الانتحار | suicide | -
            avoir la taqwa | taqwa | -
            التقوى | taqwa | -
            le dajjal | Dajjal | -
            المسيح الدجال | Dajjal | -
            le mahdi arrive | Mahdi | -
            fêter noël | Noël | -
            christmas | Noël | -
            manger du porc | nourriture, porc | -
            لحم الخنزير | porc | -
            friday sermon | vendredi | -
            يوم الجمعة وفضله | vendredi | -
            la colère | colère | -
            controlling anger | colère, !anges | -
            الغضب | colère | -
            divroce et heritage | divorce, héritage | -
            tarawhi | tarâwîh | -
            الصيآم في السفر | jeûne, voyage | -
            my wages | salaire | -
            children crying | enfants, pleurer | -
            surate al kahf | sourate, ?kahf | -
            le tabacs | tabac | -
            financial aid | !fête, ?aid | -
            aid moubarak | fête | -
        """
        const val FOUND = """
            يوم الجمعة | vendredi | -
            فضل يوم الجمعة | vendredi | -
            سنن الجمعة | vendredi | -
            صحيح البخاري | hadith | -
            شرح البخاري | ?البخاري | -
            imam boukhari | ?boukhari | -
            la vie de l'imam malik | ?malik | -
            موطأ مالك | ?مالك | -
            abou bakr | ?bakr | -
            عمر بن الخطاب | ?عمر, ?الخطاب | -
            le conseil d'omar | ?omar | -
            عائشة أم المؤمنين | ?عائشة | -
            قصة موسى | ?موسى | -
            l'histoire de moussa | ?moussa | -
            combien de fois prier par jour | prière, !foi | -
            plusieurs fois | !foi | -
            voyager dans un pays non musulman | voyage, !argent, ?pays | -
            la voie des salaf | salafiyya, !prière, !voile, ?voie | -
            control anger | colère, !anges | -
            the anger of parents | colère, parents, !anges | -
            hello | !enfer, ?hello | -
            prier vendredi | prière, vendredi | -
            le vendredi | vendredi | -
            horaires de la prière du vendredi | vendredi, ?horaires | -
            divorce pendant les règles | divorce, règles des femmes | -
            prier pendant les règles | prière, règles des femmes | -
            jeûner avec ses règles | jeûne, règles des femmes | -
            tomber amoureux | !tombe, ?tomber | -
            learn arabic fast | langue arabe, !jeûne, ?fast | -
            patient à l'hôpital | !patience, ?patient | -
            الطب الحديث | !hadith, ?الحديث | -
            الموسيقى الحديثة | musique, !hadith, ?الحديثة | -
            la pêche | !péché, ?pêche | -
            zina | zina | -
            suicide | suicide | -
            taqwa | taqwa | -
            dajjal | Dajjal | -
            mahdi | Mahdi | -
            Noël | Noël | -
            porc | porc | -
        """
    }
}
