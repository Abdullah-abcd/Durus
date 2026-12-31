package com.durus.core.search

import com.durus.core.text.TextNorm
import java.text.Normalizer

/** One theme of the table: its name in three languages and every way to say it. */
class LinkedTheme(
    val fr: String, val en: String, val ar: String,
    /** The subject of the catalogue that is wholly about it; null when a subject is wider than the theme. */
    val subject: String?,
    /** Single words, bare. Those typed only (« safar » is also a month in the titles) are in [typedOnly]. */
    val words: Set<String>, val typedOnly: Set<String>,
    /** Several words that must follow one another, without the empty ones. */
    val phrases: Set<List<String>>,
) {
    /** [words] and the endings of the French verbs in « er »: a word says the theme when it is one of these, never because it begins like one. */
    val forms: Set<String> = words + words.filter { it.length > 4 && it.endsWith("er") }.flatMap { w -> ENDINGS.map { w.dropLast(2) + it } }.filter { it != "jeunes" }

    fun label(language: String) = when (language) { "fr" -> fr; "ar" -> ar; else -> en }

    private companion object { val ENDINGS = "e es ent ez ons ais ait aient ant a ee ees era erai eront".split(' ') }
}

/**
 * The words linked by hand in French, English and Arabic (EXPERIENCE-3 §7, FAITS-3 D). It only links words of the same theme:
 * it says nothing about religion. One line for each theme:
 * `fr | en | ar | subject | words, separated by commas`; « ? » before a word: understood when typed, never looked for in a title.
 */
class LinkedWords(val themes: List<LinkedTheme>) {
    companion object {
        fun parse(text: String): LinkedWords = LinkedWords(text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map { line ->
            val (fr, en, ar, subject, words) = line.split('|').map { it.trim() }
            val said = words.split(',', '،').map { it.trim() }.filter { it.isNotEmpty() }
            val parts = said.associateWith { w -> TextNorm.tokens(w).filterNot(EmptyWords::has) }
            LinkedTheme(
                fr, en, ar, subject.ifEmpty { null },
                parts.filter { it.value.size == 1 && !it.key.startsWith("?") }.values.flatMapTo(LinkedHashSet()) { listOf(it.single(), WordRoot.of(it.single())) },
                parts.filter { it.value.size == 1 && it.key.startsWith("?") }.values.flatMapTo(LinkedHashSet()) { listOf(it.single(), WordRoot.of(it.single())) },
                parts.values.filter { it.size > 1 }.mapTo(LinkedHashSet()) { it.map(WordRoot::of) },
            )
        })

        val table: LinkedWords by lazy { parse(TABLE) }

        private const val TABLE = """
jeûne | fasting | الصيام | fasting | jeûne, jeûner, jeûneur, jeûneuse, jeûnent, jeûnant, fast, fasting, fasts, siyam, siyem, sawm, saoum, iftar, صيام, صوم, صائم, صائمين, مفطر, مفطرات, يصوم, إفطار, jeun, fasted
Ramadan | Ramadan | رمضان | | ramadan, ramadhan, ramazan, ramadane, رمضان
Hajj | Hajj | الحج | hajj | hajj, hadj, haj, hadjj, hadji, hajji, pèlerinage, pèlerin, pilgrimage, pilgrim, arafat, arafa, arafah, muzdalifa, mouzdalifa, manasik, manassik, حج, حاج, حجاج, عرفة, مزدلفة, مناسك, المناسك, متمتع, قارن
ihram | ihram | الإحرام | | ihram, ihrâm, إحرام, ميقات, miqat
tawaf | tawaf | الطواف | | tawaf, tawâf, tawwaf, طواف, circumambulation
’Oumra | Umrah | العمرة | | oumra, omra, umrah, umra, عمرة
prière | prayer | الصلاة | prayer | prière, prier, prie, prières, prions, priez, salat, salah, salate, salaat, salaah, salât, namaz, prayer, prayers, pray, praying, rakat, rakaa, rak'ah, صلاة, صلوات, يصلي, أصلي, مصلي, ركعة, ركعتين, prayed, praying
prière de nuit | night prayer | قيام الليل | | prière de nuit, prier la nuit, night prayer, qiyam al layl, qiyam layl, qiyam, tahajjud, tahajoud, قيام الليل, تهجد
tarâwîh | tarawih | التراويح | | tarawih, taraweeh, tarawih, tarawîh, تراويح
witr et qounout | witr and qunut | الوتر والقنوت | | witr, qunut, qounout, qunoot, وتر, قنوت
vendredi | Friday | الجمعة | | vendredi, vendredis, friday, fridays, joumoua, joumou'a, jumua, jumuah, jumu'ah, joumouah, جمعة, prière du vendredi, friday prayer, صلاة الجمعة, يوم الجمعة
appel à la prière | call to prayer | الأذان | | adhan, adhân, azan, athan, muezzin, appel à la prière, call to prayer, أذان, مؤذن, مؤذنين
mosquée | mosque | المسجد | | mosquée, mosquées, mosque, mosques, masjid, masdjid, مساجد, مسجد
regrouper les prières | joining prayers | الجمع بين الصلاتين | | regrouper les prières, regrouper prières, regrouper deux prières, joindre les prières, joining prayers, combining prayers, combine prayers, الجمع بين الصلاتين, جمع الصلاتين
prosternation | prostration | السجود | | prosternation, prosterner, prostration, sujud, sujood, soujoud, sajda, سجود, سجدة
ablutions | ablution | الوضوء | | ablution, ablutions, woudou, wudu, wudhu, wodou, oudou, وضوء, نواقض الوضوء
grandes ablutions | ghusl | الغسل | | ghusl, ghousl, grandes ablutions, غسل, اغتسال, جنابة, janaba
purification | purification | الطهارة | | purification, purifier, tahara, taharah, طهارة
toilettes | toilet manners | الاستنجاء | | toilettes, toilette, toilet, istinja, istinjâ, استنجاء, قضاء الحاجة
règles des femmes | menstruation | الحيض | | menstruation, menstruations, menstrual, menses, menstrues, haid, hayd, bleeding, حيض, حائض, نفاس, استحاضة
femme | woman | المرأة | women | femme, femmes, woman, women, نساء, مرأة, المراءة
aumône | charity | الصدقة | | aumône, aumônes, sadaqa, sadaka, sadaqah, charity, charité, صدقة, صدقات
zakat | zakat | الزكاة | | zakat, zakah, zakaat, zaket, زكاة
argent | money | المال | money | argent, money, finance, payer, paie, payé, payée, paiement, pay, paid, payment,  dette, dettes, debt, crédit, credit, riba, intérêt bancaire, usure, commerce, trade, business, تجارة, بيع, بيوع, ربا, مال, مالا, أموال
travail | work | العمل | | travail, travailler, travaille, métier, work, working, job, jobs, وظيفة, وظائف, موظف
salaire | salary | الراتب | | salaire, salaires, salary, wage, wages, راتب, رواتب, أجرة, salaries
Coran | Qur’an | القرآن | | coran, quran, koran, qoran, qur'an, قرآن
sourate | surah | السورة | | sourate, sourates, surah, sura, surat, سورة, سور
invocation | supplication | الدعاء | | invocation, invocations, invoquer, dou'a, doua, dua, douaa, duaa, du'a, supplication, supplications, دعاء, أدعية, أدعو, الأدعيه
évocation | remembrance | الذكر | | dhikr, zikr, dikr, évocations, remembrance, remembrances, ذكر, أذكار
tawhid | tawhid | التوحيد | | tawhid, tawheed, tauhid, tawhîd, monothéisme, monotheism, unicité, توحيد
foi | faith | الإيمان | | foi, iman, imane, eemaan, faith, belief, إيمان
croyance | creed | العقيدة | aqida | croyance, croyances, aqida, akida, aqeeda, aqeedah, aqidah, creed, credo, عقيدة
polythéisme | shirk | الشرك | | shirk, chirk, polythéisme, polytheism, شرك, مشرك, مشركين
innovation | innovation | البدعة | | innovation, innovations, bid'a, bidah, bidaa, bid'ah, بدعة, بدعية, بدع
anniversaire du Prophète | mawlid | المولد | | mawlid, mawlid an nabawi, mouled, mouloud, anniversaire du prophète, prophet's birthday, مولد, المولد النبوي
salafiyya | salafiyyah | السلفية | | salafiyya, salafiyyah, salafi, salafisme, salafism, سلفية, سلفي, سلف, salaf, salafs, salafis, سلفيين
chiites | Shia | الشيعة | | chiite, chiites, shia, shi'a, shiite, شيعة, رافضة, chiisme, rafida, rafidites
athéisme | atheism | الإلحاد | | athée, athées, athéisme, atheism, atheist, إلحاد, ملحد, ملحدين
divorce | divorce | الطلاق | | divorce, divorcer, divorcé, divorcée, talaq, طلاق, يطلق, خلع, divorced, divorcing
mariage | marriage | الزواج | | mariage, marier, mari, marié, épouse, époux, épouser, nikah, marriage, married, wife, husband, spouse, زواج, نكاح, زوج, زوجة, زوجته, زوجها, زوجان, زوجين, mariés, wives, husbands, marry, marrying, spouses
famille | family | الأسرة | family | famille, familles, family, أسرة, عائلة, families
parents | parents | الوالدان | | parent, parents, mère, père, mother, father, والدين, آباء, أبوين, والدة, والد, بر الوالدين, mothers, fathers, mères, pères, والدي, والده, والدته
enfants | children | الأولاد | | enfant, enfants, fils, fille, filles, bébé, children, child, kids, daughter, أولاد, أبناء, أطفال, ولد, طفل, تربية الأولاد
contraception | contraception | تنظيم الحمل | | contraception, contraceptif, contraceptifs, pilule, birth control, family planning, limiter les naissances, تنظيم الحمل, منع الحمل, تنظيم النسل, تحديد النسل
grossesse | pregnancy | الحمل | | enceinte, grossesse, pregnant, pregnancy, حامل, تنظيم الحمل, enceintes
jeunes | youth | الشباب | youth | jeunesse, jeune homme, jeune fille, jeune couple, jeunes gens, jeunes, adolescent, adolescents, ados, youth, young, teenager, teenagers, شباب
examens | exams | الاختبارات | | examen, examens, exam, exams, اختبار, اختبارات, امتحان, امتحانات
mort | death | الموت | hereafter | mort, morts, mourir, mourrai, mourra, décès, death, die, dying, dead, موت, وفاة, ميت, أموات, ستموت, died, dies
funérailles | funeral | الجنائز | | funérailles, enterrement, enterré, enterrer, funeral, burial, buried, janaza, janazah, جنازة, جنائز, دفن, دفنه, الصلاة على الميت, prière sur le mort, prier sur un mort, prier pour un mort, prier sur le mort
tombe | grave | القبر | | tombe, tombes, tombeau, grave, graves, barzakh, قبر, قبور, برزخ
Jour dernier | Last Day | يوم القيامة | | résurrection, resurrection, qiyama, qiyamah, jour dernier, jour du jugement, jugement dernier, jugement, judgement day, day of judgement, day of judgment, last day, last hour, fin du monde, قيامة, يوم القيامة
au-delà | hereafter | الآخرة | | au-delà, akhira, akhirah, hereafter, آخرة
paradis | Paradise | الجنة | | paradis, paradise, jannah, janna, jenna, جنة
enfer | Hell | النار | | enfer, hell, hellfire, jahannam, جهنم
péché | sin | المعصية | | péché, péchés, pécher, pécheur, pécheurs, sin, sins, معصية, معاصي, معصيتي, ذنب, ذنوب, sinner, sinners, sinful
repentir | repentance | التوبة | | repentir, tawba, tawbah, repent, repentance, pardon, forgiveness, توبة, استغفار, يتوب, repenting, repented
crainte d’Allah | fear of Allah | الخوف من الله | | crainte, craindre, peur d'allah, fear, espoir, hope, خوف, خشية, رجاء, يخاف, fearing, hoping
pleurer | weeping | البكاء | | pleurer, pleure, pleurs, larmes, cry, crying, weep, weeping, tears, بكاء, دموع, يبكي, cries, wept
héritage | inheritance | الميراث | | héritage, hériter, héritier, héritiers, inheritance, inherit, heir, mirath, farâid, ميراث, مواريث, مناسخة, المناسخة, ورثة
pluie | rain | المطر | | pluie, pluies, rain, مطر, أمطار, غيث, استسقاء
prière pour la pluie | prayer for rain | الاستسقاء | | istisqa, istisqâ, istisqaa, prière pour la pluie, prière de la pluie, prier pour la pluie, prayer for rain, rain prayer, sécheresse, drought, استسقاء
istikhâra | istikhara | الاستخارة | | istikhara, istikharah, istikhâra, prière de consultation, demander à allah de choisir, استخارة
éclipse | eclipse | الكسوف | | éclipse, eclipse, kusuf, kousouf, كسوف, خسوف
voyage | travel | السفر | | voyage, voyages, voyager, voyageur, voyageuse, voyageurs, travel, traveler, traveller, travellers, travelling, traveling, trip, journey, avion, ?safar, musafir, سفر, مسافر, مسافرين, يسافر, سافر, traveled, travelled, trips
raccourcir la prière | shortening prayer | قصر الصلاة | | raccourcir, raccourcit, raccourci, raccourcie, shorten, shortening, shortened, ?qasr, يقصر, قصر الصلاة
maladie | illness | المرض | | malade, malades, maladie, maladies, sick, sickness, ill, illness, disease, مرض, مريض, مرضى, أمراض
soigner | treatment | العلاج | | soigner, soigne, guérir, guérison, traitement, traitements, remède, cure, heal, healing, healed, treatment, treatments, علاج, شفاء, تداوي
médicaments | medicine | الدواء | | piqûre, piqûres, injection, injections, vaccin, vaccins, vaccine, médicament, médicaments, medicine, medication, antibiotique, antibiotiques, antibiotic, perfusion, إبر, إبرة, حقنة, دواء, لقاح, مضاد
roqya | ruqyah | الرقية | | roqya, rouqya, ruqya, ruqyah, رقية
magie | magic | السحر | | magie, sorcellerie, sorcier, magic, sorcery, witchcraft, sihr, سحر, ساحر, سحرة
voyants | fortune tellers | الكهان | | voyant, voyante, voyants, voyance, horoscope, astrologie, astrology, soothsayer, diviner, fortune teller, كاهن, كهان, عراف, تنجيم
mauvais œil | evil eye | العين | | mauvais œil, mauvais oeil, evil eye, hassad, hasad, envy, jalousie, العين حق, حسد, حاسد
amulettes | amulets | التمائم | | amulette, amulettes, amulet, amulets, talisman, porte-bonheur, تمائم, تميمة, الودع
superstition | superstition | التشاؤم | | superstition, superstitions, superstitieux, mauvais présage, mauvais augure, porter malheur, porte malheur, bad omen, omen, omens, pessimisme, تشاؤم, تطير, طيرة
mauvaises pensées | whispers | الوسواس | | waswas, waswâs, wasawis, mauvaises pensées, whispers, whispering, doutes, obsession, obsessions, toc, وسواس, وساوس
Satan | Satan | الشيطان | | satan, diable, shaytan, shaitan, chaytan, chaytane, cheytan, devil, شيطان, شياطين, إبليس
djinns | jinn | الجن | | djinn, djinns, jinn, jinns, جن, جان
anges | angels | الملائكة | | ange, anges, angel, angels, ملائكة, ملك الموت
médisance | backbiting | الغيبة | | médisance, médire, ghiba, ghibah, backbiting, backbite, gossip, commérage, غيبة, نميمة
mensonge | lying | الكذب | | mensonge, mensonges, mentir, menteur, lying, liar, lies, كذب, كاذب, mensongers, lied, liars
rumeurs | rumours | الإشاعات | | rumeur, rumeurs, rumor, rumors, rumour, rumours, fake news, إشاعة, إشاعات, شائعات
réseaux sociaux | social media | وسائل التواصل | | réseaux sociaux, social media, facebook, tiktok, whatsapp, وسائل التواصل
télévision | television | التلفاز | | télévision, télé, tv, television, films, film, cinéma, تلفاز, تلفزيون
injustice | injustice | الظلم | | injustice, injuste, oppression, oppressor, ظلم, ظالم
vœu | vow | النذر | | vœu, vœux, voeu, voeux, vow, vows, nadhr, نذر, نذور
serment | oath | اليمين | | serment, jurer, oath, swear, كفارة اليمين, حلف, swearing, sworn, oaths
retraite à la mosquée | i’tikaf | الاعتكاف | | i'tikaf, itikaf, i'tikâf, retraite spirituelle, retraite à la mosquée, اعتكاف, معتكف
nuit du destin | Night of Decree | ليلة القدر | | nuit du destin, nuit du décret, laylat al qadr, laylatul qadr, laylatoul qadr, laylat ul qadr, laylat qadr, night of decree, night of power, ليلة القدر
Achoura | Ashura | عاشوراء | | achoura, ashura, ashoura, achura, عاشوراء, عاشر محرم, تاسوعاء
voyage nocturne | Night Journey | الإسراء والمعراج | | isra, miraj, mi'raj, voyage nocturne, night journey, rajab, 27 رجب, شهر رجب, إسراء ومعراج
fête | Eid | العيد | | aïd, aid, eid, عيد الأضحى, عيد الفطر, صلاة العيد, تكبيرات
sacrifice | sacrifice | الأضحية | | sacrifice, sacrifier, mouton, udhiya, oudhiya, qurbani, أضحية, أضاحي
viande et abattage | meat and slaughter | الذبائح | | viande, viandes, abattage, abattu, halal, meat, slaughter, slaughtered, ذبيحة, ذبائح, تذبح, ذبح, لحوم
nourriture | food | الطعام | | nourriture, manger, repas, food, eat, eating, meal, طعام, أكل, الأكل, أطعمة
grève de la faim | hunger strike | الإضراب عن الطعام | | grève de la faim, hunger strike, إضراب
chirurgie esthétique | cosmetic surgery | عمليات التجميل | | chirurgie esthétique, cosmetic surgery, plastic surgery, botox, تجميل
science | knowledge | العلم | | science, apprendre la religion, apprendre la science, étudiant en science, knowledge, student of knowledge, طلب العلم, أهل العلم, العلم, طالب العلم, talab al ilm
langue arabe | Arabic language | اللغة العربية | arabic | arabe, arabic, arabiya, langue arabe, لغة عربية, عربية
grammaire | grammar | النحو | | grammaire, nahw, nahou, grammar, i'rab, irab, نحو, إعراب
tajwid | tajwid | التجويد | tajwid | tajwid, tajweed, tadjwid, تجويد, مخارج
hadith | hadith | الحديث | hadith | hadith, hadiths, ahadith, hadeeth, hadis, حديث, أحاديث, سنن, صحيح البخاري, صحيح مسلم
exégèse | tafsir | التفسير | tafsir | tafsir, tafseer, exégèse, exegesis, تفسير
sira | sira | السيرة | sira | sira, sirah, seerah, seera, vie du prophète, life of the prophet, سيرة, غزوات, غزوة
prophètes | prophets | الأنبياء | | prophètes, prophets, histoires des prophètes, stories of the prophets, أنبياء, قصص الأنبياء
compagnons | Companions | الصحابة | biographies | compagnons, companions, sahaba, sahabah, صحابة, صحابي
patience | patience | الصبر | | patience, patient, patients, patiente, patienter, sabr, صبر, صابرين
épreuves | hardship | البلاء | | épreuve, épreuves, détresse, tristesse, triste, angoisse, soucis, dépression, hardship, sadness, sad, distress, depression, anxiety, worry, ابتلاء, بلاء, كربة, كرب, هموم, حزن
sincérité | sincerity | الإخلاص | | sincérité, sincère, sincerity, ikhlas, ikhlâs, إخلاص, رياء
bon comportement | good character | الأخلاق | | comportement, akhlaq, akhlak, bonnes manières, manners, character, أخلاق, آداب
voisin | neighbour | الجار | | voisin, voisins, neighbour, neighbor, neighbours, neighbors, جار, جيران
musique | music | الموسيقى | | musique, chanson, chansons, chanter, music, song, songs, singing, موسيقى, غناء, أغاني, معازف
voile | hijab | الحجاب | | voile, hijab, hidjab, jilbab, niqab, veil, headscarf, حجاب, نقاب, جلباب, voilée, voilées, voiler, hijabs, veiled
barbe | beard | اللحية | | barbe, beard, لحية
tabac | smoking | التدخين | | tabac, cigarette, cigarettes, fumer, smoking, smoke, vape, تدخين, دخان, smoker, smokers, fumeur, fumeurs
alcool | alcohol | الخمر | | alcool, alcohol, vin, wine, drogue, drugs, خمر, خمور, مخدرات, drogues, wines
djihad | jihad | الجهاد | | jihad, djihad, جهاد
attentats | bombings | التفجيرات | | attentat, attentats, terrorisme, terrorism, terrorist, bombings, bombing, تفجيرات, تفجير, إرهاب
appel à Allah | calling to Allah | الدعوة | | da'wa, dawa, daawa, dawah, da'wah, دعوة, داعية
ordonner le bien | enjoining good | الأمر بالمعروف | | ordonner le bien, interdire le mal, enjoining good, forbidding evil, الأمر بالمعروف, النهي عن المنكر
consensus | consensus | الإجماع | | consensus, ijma, ijmâ', إجماع, مجمعين
La Mecque et Médine | Mecca and Medina | مكة والمدينة | | mecque, mecca, makkah, makka, médine, medina, madinah, مكة, المدينة المنورة, المدينة
al-Aqsa | al-Aqsa | الأقصى | | aqsa, jérusalem, jerusalem, al aqsa, أقصى, المسجد الأقصى
zina | fornication | الزنا | | zina, fornication, fornicateur, adultère, adultery, زنا, زاني, زانية
suicide | suicide | الانتحار | | suicide, suicides, suicider, suicidaire, suicidaires, suicidal, انتحار, منتحر, ينتحر
taqwa | taqwa | التقوى | | taqwa, takwa, piété, pieux, pieuse, piety, pious, godfearing, تقوى, متقين, متقي
Dajjal | Dajjal | الدجال | | dajjal, dadjal, dajal, antéchrist, antichrist, faux messie, دجال, المسيح الدجال
Mahdi | Mahdi | المهدي | | mahdi, mehdi, مهدي
Noël | Christmas | عيد الميلاد | | noël, christmas, xmas, réveillon, new year, كريسماس, عيد الميلاد, رأس السنة
porc | pork | الخنزير | | porc, porcs, cochon, cochons, pork, pig, pigs, خنزير, خنازير
colère | anger | الغضب | | colère, colères, coléreux, coléreuse, énervé, énerver, anger, angry, غضب, غضبان, غاضب
orgueil | pride | الكبر | | orgueil, orgueilleux, vantardise, arrogance, arrogant, pride, متكبر, متكبرين, تكبر, غرور
hypocrisie | hypocrisy | النفاق | | hypocrisie, hypocrite, hypocrites, hypocrisy, nifaq, نفاق, منافق, منافقين
mécréance | disbelief | الكفر | | mécréance, mécréant, mécréants, mécréante, disbelief, disbeliever, disbelievers, kufr, koufr, kufar, kouffar, kafir, takfir, كفر, كافر, كفار, تكفير
khawarij | Khawarij | الخوارج | | khawarij, khawaridj, kharijites, خوارج
soufis | Sufis | الصوفية | | soufi, soufis, soufisme, sufi, sufis, sufism, صوفية, صوفي
sommeil | sleep | النوم | | sommeil, dormir, dors, dort, sleep, sleeping, نوم, نائم
rêves | dreams | الرؤى | | rêve, rêves, rêver, cauchemar, cauchemars, dream, dreams, nightmare, nightmares, رؤيا, أحلام, منام
droits | rights | الحقوق | | droits, rights, حقوق
relations avec la famille | family ties | صلة الرحم | | liens de parenté, liens familiaux, family ties, صلة الرحم, صلة الأرحام
amitié | friendship | الصحبة | | ami, amis, amitié, friend, friends, friendship, صديق, أصدقاء, صحبة
images | pictures | التصوير | | photo, photos, photographie, photography, picture, pictures, selfie, تصوير, صور
animaux | animals | الحيوانات | | animal, animaux, animals, chien, chiens, dog, dogs, ?chat, chats, cat, cats, حيوان, حيوانات, كلب, كلاب, قطط
jeux de hasard | gambling | القمار | | jeux de hasard, jeux d'argent, loterie, loto, gambling, lottery, قمار, يانصيب
meurtre | murder | القتل | | meurtre, meurtrier, assassinat, murder, killing, قتل, قاتل
vol | theft | السرقة | | voleur, voleurs, theft, thief, thieves, stealing, سرقة, سارق
naissance et ‘aqiqa | birth and aqiqah | العقيقة | | aqiqa, aqiqah, akika, naissance, newborn, birth, عقيقة, مولود, تسمية المولود
circoncision | circumcision | الختان | | circoncision, circumcision, ختان
veuvage | widowhood | عدة الوفاة | | veuve, veuves, widow, widows, أرملة, أرامل
hijra | hijrah | الهجرة | | hijra, hijrah, hidjra, émigrer, emigrating, هجرة
insultes | insults | السب | | insulte, insultes, insulter, insult, insults, insulting, سب, شتم
vacances | holidays | الإجازة | | vacances, holidays, holiday, إجازة, عطلة
"""
    }
}

/** Two spellings of one word meet here: « prières » and « prière », "الزواج" and "زواج". For comparing only. */
internal object WordRoot {
    private val plural = Regex("^(.{3,})[sx]$")
    private val lastH = Regex("^(.{3,}a)h$")

    /** Without their last letter, other words: « les jeunes » is not « jeûne », « fois » is not « foi », nor « pays » « to pay ». */
    private val whole = setOf("jeunes", "fois", "pays", "fils", "hadis", "droits", "mois", "paix")

    fun of(token: String): String = if (token in whole) token else if (token.isNotEmpty() && token[0] in 'a'..'z') lastH.replace(plural.replace(token, "$1"), "$1") else TextNorm.stem(token)

    /** The family of many people, not « my Ramadan ». */
    private val names = setOf("رمضاني")
    /** Whole words that begin with a letter that could be glued: « لجنة » (committee) is not ل + جنة. */
    private val notGlued = setOf("لجنه", "لجان", "بعيد", "كمال", "كسور")

    /** A word of a title, and what it is without a glued و ف ب ك ل. */
    fun all(token: String): List<String> {
        val root = of(token)
        return if (root == token && root.length >= 4 && root[0] in "وفبكل" && root !in notGlued) listOf(root, of(root.substring(1))) else listOf(root)
    }

    private val ENDINGS = listOf("ها", "هم", "هن", "كم", "نا", "ين", "ون", "ان", "ات", "يه", "يات", "ك", "ي", "ا")
    private val POSSESSED = listOf("ها", "هم", "هن", "هما", "كم", "نا", "ه", "ك", "ي")

    /**
     * The words that [token] can be: itself, without what is glued before, and in Arabic without a known ending ("صيامهم" is "صيام",
     * "صلاتي" is "صلاة"). [raw]: as it was written, where ة is not ه: "الحديثة" (modern) is not "حديثه" (his hadith).
     */
    fun forms(token: String, raw: String = token): List<String> {
        val roots = all(token)
        if (token.isEmpty() || token[0] !in '\u0600'..'\u06FF') return roots
        val feminine = raw.trimEnd { !it.isLetter() }.endsWith('ة')
        val out = LinkedHashSet(roots)
        for (r in roots) {
            for (e in ENDINGS) if (r !in names && r.endsWith(e) && r.length - e.length >= 4) out += r.dropLast(e.length)
            if (!feminine) {
                if (r.endsWith('ه') && r.length > 4) out += r.dropLast(1)
                for (e in POSSESSED) if (r.endsWith("ت$e") && r.length - e.length >= 4) out += r.dropLast(e.length + 1) + "ه"
            }
        }
        return out.toList()
    }
}

/**
 * Words written the same that are not the same word. For each word of a sentence or of a title, the word to look for in the table:
 * itself, another one, or null when it does not mean what the table would say.
 */
internal object Homographs {
    private val FRENCH = "le la les des du de un une est et je il elle nous que qui pas dans sur pour avec mon ma mes son sa ses au aux".split(' ').toSet()
    private val SELF = setOf("me", "te", "se", "m", "t", "s", "nous", "vous")
    private val HERS = setOf("ses", "mes", "tes", "leurs")
    private val OF = setOf("du", "de", "des", "d")
    private val WOMAN = setOf("femme", "femmes", "fille", "filles", "menstruelles", "douloureuses", "abondantes")
    private val WHEN = setOf("pendant", "durant", "avoir", "a", "ai", "ont", "avant", "apres", "sans", "avec", "lors", "hors")
    private val THE_ILL = setOf("un", "une", "le", "la", "les", "l", "mon", "ma", "mes", "son", "ses", "des", "ces", "the", "my", "his", "her")
    private val CARE = setOf("hopital", "hospital", "medecin", "doctor", "docteur", "chirurgie", "surgery", "infirmier", "infirmiere", "nurse", "operation")
    private val FASTS = ("to i we you they he she who can could should must may not of and or for a the my your his her their our break breaks breaking broke missed make voluntary obligatory sunnah " +
        "day days ramadan shawwal shawal shaban ashura arafah arafat monday thursday did do does if when while").split(' ').toSet()
    private val QUICK = setOf("food", "way", "track", "car", "learning", "learner", "enough", "forward")
    private val HELP = setOf("first", "financial", "legal", "foreign", "humanitarian", "medical", "visual", "hearing", "state", "student")
    private val MUSLIM = listOf("musulman", "muslim", "المسلم", "مسلم")
    private const val MENSES = "menstruation"
    /** « règles » alone: rules or menses, nobody can say. */
    const val UNSURE = "?"

    /** A word as it was written, accents kept, in one form. */
    fun raw(chunk: String): String = Normalizer.normalize(chunk, Normalizer.Form.NFC).lowercase()

    fun of(tokens: List<String>, raws: List<String>): List<String?> {
        val french by lazy { tokens.any { it in FRENCH } || raws.any { r -> r.any { it in "éèêàçùûîôœ" } } }
        return tokens.mapIndexed { i, t ->
            val raw = raws[i]
            val before = tokens.getOrNull(i - 1)
            val next = tokens.getOrNull(i + 1)
            when (t) {
                "peche", "peches", "pecher", "pecheur", "pecheurs" -> t.takeIf { 'ê' !in raw }
                "marie", "maries" -> t.takeIf { 'é' in raw || before in SELF }
                // Without its accent, « les jeûnes » would be the young.
                "jeunes" -> if ('û' in raw) "jeuner" else t
                "tombe" -> t.takeIf { 'é' !in raw && before !in setOf("je", "il", "elle", "on", "qui", "tu", "me") }
                // « non musulman », « غير المسلمين »: without its first word, the contrary.
                "non", "غير" -> if (next != null && MUSLIM.any(next::startsWith)) "mecreant" else t
                "lies" -> t.takeIf { 'é' !in raw }
                "grave", "graves" -> t.takeIf { !french }
                "patient", "patients", "patiente" -> t.takeIf { before !in THE_ILL && tokens.none { it in CARE } }
                "fast" -> t.takeIf { (before == null || before in FASTS) && next !in QUICK && !french }
                "aid" -> t.takeIf { before !in HELP }
                "period", "periods" -> if (before in setOf("her", "my", "your", "their", "during", "on") && next != "of") MENSES else null
                "regles" -> when {
                    next in WOMAN || next in OF && tokens.drop(i + 2).take(2).any { it in WOMAN } -> MENSES
                    next in OF -> null
                    before in HERS || before == "les" && tokens.getOrNull(i - 2) in WHEN || tokens.any { it in WOMAN } -> MENSES
                    else -> UNSURE
                }
                // « الطب الحديث » is modern medicine; « أهل الحديث », « هذا الحديث » speak of hadiths.
                "الحديث" -> t.takeIf { before == null || !before.startsWith("ال") || before.length < 4 || before in NOT_AN_ARTICLE }
                "حديثا" -> null
                // « nouveau cours » is not « nouveau-né », whose second word is an empty one.
                "nouveau", "nouveaux" -> if (next == "ne" || next == "nes") "newborn" else null
                // « الصديق », the friend, is written like « الصدّيق », the name of Abou Bakr.
                "الصديق" -> t.takeIf { before !in TRUTHFUL && '\u0651' !in raw }
                "جمعه" -> t.takeIf { raw.trimEnd { !it.isLetter() }.endsWith('ة') }
                // « ordonner le bien », not « ordonner » alone.
                else -> t.takeIf { !t.startsWith("ordonn") || tokens.drop(i + 1).take(4).any { it == "bien" || it == "convenable" } }
            }
        }
    }
    /** Abou Bakr and Yousouf, « الصديق ». */
    val TRUTHFUL = setOf("بكر", "يوسف")
    private val NOT_AN_ARTICLE = setOf("الذي", "التي", "الذين", "الله")
}

/** Words that say nothing of what is looked for. */
object EmptyWords {
    fun has(token: String): Boolean = token in words || token.length == 1

    private val words: Set<String> = com.durus.core.text.TextNorm.tokens(
        """
        la le les de des du d un une et en sur au aux ce cet cette ces ca cela al as at ar an ad ach ash comment que quoi quel quelle quels quelles qu est c l s n t j m se
        video videos lecon lecons cours extrait extraits conseil conseils quand tu es je suis il elle on nous vous ils elles mon ma mes ton ta tes son sa ses notre votre leur leurs moi toi lui
        veux voudrais veut aimerais cherche chercher trouver trouve peut peux puis pouvoir faut faire fait fais font dois doit doivent devoir si ou ne pas plus pendant avec sans dans pour par qui dont savoir connaitre sujet
        sujets propos parle parler parlent explique expliquer explication regle regles statut avoir a ai as ont sont etre y meme aussi apres avant lors entre chez comme tout tous toute toutes tres bien
        fois permis autorise interdit droit quelqu quelque chose choses besoin aide svp stp merci bonjour salam pourquoi combien ete soit etait va vais aller oui non rien
        dire dit signifie sens difference different differences
        the a an of in on to for and or is are be do does did can could should would when while during what how why who which whom that this these those i my me your you we our they their he she it its his her
        about video videos lesson lessons lecture lectures talk with without if ruling rulings at by from as not no so want need looking find show please explain explanation explained tell say said says between difference get got have has had was were
        allowed permissible must may there any some more after before
        في من على عن ما ماذا هل كيف متى او أم هو هي هم الى إلى مع عند اثناء أثناء خلال بين بعد قبل فيديو مقطع مقاطع درس دروس الدرس حكم احكام أحكام ماحكم اذا إذا ان أن إن كان كنت يكون انت انا نحن هذا هذه ذلك تلك التي الذي الذين و يا لا لم لن قد كل بعض غير
        اريد أريد ابحث أبحث شيء يجوز يصح يجب معنى الفرق فرق بماذا لماذا كلمة حول
        livre livres book books kitab كتاب باب شرح
        """,
    ).toHashSet()
}

/** They are in every title or almost: they never make a theme beside another word, they only decide between equals. */
internal object WideWords {
    fun has(root: String) = root in words
    private val words = com.durus.core.text.TextNorm.tokens(
        "jour jours day days يوم imam imams islam islamique islamic musulman musulmane musulmans muslim muslims allah dieu god prophete prophet messager messenger religion cheikh chaykh sheikh shaykh savant savants scholar scholars " +
            "إسلام الإسلام الإسلامي مسلم المسلم المسلمين مسلمين الله النبي نبي الرسول رسول الشيخ شيخ العلامة الإمام",
    ).flatMap { listOf(it, WordRoot.of(it)) }.toHashSet()
}
