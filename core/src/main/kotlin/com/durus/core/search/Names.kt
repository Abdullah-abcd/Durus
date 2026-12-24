package com.durus.core.search

import com.durus.core.text.TextNorm

/** A scholar as the search knows him: every way his name is written. */
data class ScholarName(val id: String, val names: List<String>)

/**
 * Who is named in a sentence. Naming the wrong person is worse than naming nobody: a scholar is recognised only by a name that no one
 * else of the list bears and that says more than a first name, « صالح الفوزان », « Ibn Baz », or by a short form of [USUAL]. A companion,
 * a prophet or an imam of the past shares a word with many names of today, never a whole name. « cheikh Fawzan » could be three
 * persons: they are proposed, nobody is chosen.
 */
internal class ScholarNames(scholars: List<ScholarName>) {
    /** One piece of a name. « abd al-Aziz », « Abou Bakr » and « Âl ach-Cheikh » are one. [son]: said behind « ibn ». */
    private class Part(val key: String, val son: Boolean, val article: Boolean, val latin: Boolean, val glued: Boolean, val from: Int, val to: Int) {
        val generic: Boolean get() = key in GENERIC
    }

    /** [whole]: a name that may be made of first names alone, « Mouhammad Hassân », when it is said in full. [ask]: also the name of somebody else. */
    private class Form(val parts: List<Part>, val whole: Boolean, val sonOfLast: Boolean, val byHand: Boolean, val ask: Boolean = false) {
        /** « بن زيد » made from « أبو زيد » by a machine is not a name: the last « ibn » must be in a name that was written by hand. */
        fun son(at: Int) = parts[at].son && (at < parts.lastIndex || sonOfLast)
    }
    private class Known(val scholar: ScholarName, val forms: List<Form>, val short: Set<String>) { val sure = forms.filter { !it.ask } }
    private class Match(val who: ScholarName, val at: IntRange, val exact: Boolean, val size: Int, val few: Boolean = false)

    /** [scholar], or those of [maybe] when only a question can tell; [at]: the words of the name. */
    class Found(val scholar: ScholarName?, val maybe: List<ScholarName>, val at: IntRange)

    private val known = scholars.map { s ->
        val forms = s.names.flatMap { n -> n.split('(', ')') }.map { n -> parts(TextNorm.tokens(n)) }.filter { it.isNotEmpty() }
        val byHand = forms.any { it.last().latin && it.last().son }
        val longest = forms.filter { !it.last().latin }.maxByOrNull { f -> f.sumOf { it.key.length } }
        val usual = USUAL.filter { (full, _) -> forms.any { f -> full.size == f.size && full.indices.all { full[it].key == f[it].key } } }.map { it.second }
        Known(
            // A title may say one of these.
            s.copy(names = s.names + usual.flatMap { it.names }), forms.map { Form(it, it.last().latin || it.size > 2, it.last().latin || byHand || it === longest && it.size > 1, it.last().latin || byHand) } + usual.flatMap { it.forms },
            usual.flatMapTo(HashSet()) { it.short },
        )
    }

    /** What stands beside a name: nothing that could be a part of it, an unknown word, or the sign of somebody else. */
    private enum class Beside { FREE, UNKNOWN, OTHER }

    /** Null: nobody. [theme]: is this word a theme? [plain]: does it say nothing? */
    fun find(tokens: List<String>, theme: (Int) -> Boolean = { false }, plain: (Int) -> Boolean = { EmptyWords.has(tokens[it]) }): Found? {
        val said = parts(tokens)
        fun free(p: Part) = (p.from..p.to).all { theme(it) || plain(it) || tokens[it] in WORKS }
        /** The word just before the piece [i]. */
        fun left(i: Int) = said.getOrNull(i - 1)?.takeIf { it.to + 1 == said[i].from }
        fun right(i: Int) = said.getOrNull(i + 1)?.takeIf { it.from == said[i].to + 1 }
        // « Ahmad, son of Salih al-… », « Abdallah's father », « the prophet … », « طلعت … »: somebody else.
        fun other(p: Part) = p.key.startsWith("abu") || p.key.startsWith("abd") && p.glued || p.key in NOT_OF_TODAY || (p.key in FIRST_NAMES || p.key in firsts) && p.key !in WEAK || p.key == "دين"
        fun before(i: Int): Beside { val p = left(i); return if (p == null || p.key in TITLES) Beside.FREE else if (other(p) || p.son) Beside.OTHER else if (free(p)) Beside.FREE else Beside.UNKNOWN }
        fun after(i: Int): Beside { val p = right(i); return if (p == null || free(p) && p.key !in PLACES) Beside.FREE else Beside.UNKNOWN }
        fun titled(i: Int) = left(i)?.key in TITLES
        /** « Al Rajhi Bank », « مسجد الراجحي »: a place. */
        fun place(i: Int) = left(i)?.key in PLACES || said[i].key in BANKS && (left(i)?.key in BANK || right(i)?.key in BANK)

        val sure = ArrayList<Match>()
        val ask = ArrayList<Match>()
        for (i in said.indices) {
            val p = said[i]
            if (left(i)?.let(::other) == true) continue
            // « فلان بن باز »: the son of somebody. Only « ابن باز » names him alone, or « الشيخ بن باز ».
            if (left(i) != null && tokens[p.from] == "بن" && before(i) != Beside.FREE) continue
            for (k in known) {
                if (!p.son && !p.glued && short(tokens, p) in k.short && before(i) != Beside.OTHER && !place(i)) {
                    val alone = after(i) == Beside.FREE
                    // « muqbil … »: another man of this first name.
                    val firstName = k.forms.any { it.parts.size > 1 && it.parts[0].key == p.key }
                    val m = Match(k.scholar, p.from..p.to, true, 1)
                    if (titled(i) && (alone || !firstName) || before(i) == Beside.FREE && alone) sure += m else if (alone || !firstName) ask += m
                }
                for (f in k.sure) for (first in f.parts.indices) run(said, i, f, first)?.let { (size, exact) ->
                    // « صالح بن فوزان » without the rest of his name, but not « صالح بن فوزان الفلاني ».
                    val short = f.parts.lastIndex > first && !same(said[i + size - 1].key, f.parts.last().key)
                    val next = right(i + size - 1)
                    val unknown = short && next != null && !free(next)
                    if (unknown && (next!!.article || next.son || other(next))) return@let
                    if (size == 1 && (place(i) || before(i) == Beside.OTHER && left(i)?.son != true)) return@let
                    (if (size == 1 && next?.key in PLACES || unknown && next!!.latin) ask else sure) += Match(k.scholar, p.from..said[i + size - 1].to, exact, size)
                }
                for (f in k.forms) if (f.ask) run(said, i, f, 0)?.let { (size, exact) -> if (size == f.parts.size) ask += Match(k.scholar, p.from..said[i + size - 1].to, exact, size) }
                for (f in k.sure) pair(said, i, f)?.let { size -> ask += Match(k.scholar, p.from..said[i + size - 1].to, true, size) }
                if (theme(p.to) || place(i) || before(i) == Beside.OTHER) continue
                if (k.sure.any { family(tokens, p, it, titled(i)) }) ask += Match(k.scholar, p.from..p.to, true, 1)
                // « cheikh Rabî' ». « cheikh Talaat … »: of another family.
                else if (titled(i) && !p.son && p.key !in GENERIC && k.sure.any { it.parts.size > 1 && it.parts[0].key == p.key } && after(i) == Beside.FREE) ask += Match(k.scholar, p.from..p.to, true, 1, few = true)
            }
        }
        val best = best(sure)
        if (best.isNotEmpty()) {
            if (best.all { it.who === best[0].who }) return Found(best[0].who, emptyList(), best[0].at)
            return if (best.all { it.at == best[0].at }) maybe(best) else null
        }
        val asked = best(ask).let { l -> val at = l.minOfOrNull { it.at.first }; l.filter { it.at.first == at } }
        return if (asked.isEmpty()) null else maybe(asked)
    }

    /** Written exactly, then the longest. */
    private fun best(all: List<Match>) = all.filter { m -> m.exact || all.none { it.exact } }.let { l -> val most = l.maxOfOrNull { it.size }; l.filter { it.size == most } }

    private fun maybe(all: List<Match>): Found? {
        val who = all.map { it.who }.distinct()
        // A first name that many bear says nobody.
        return if (all.any { it.few } && who.size > PhraseReader.MOST_MAYBE) null else Found(null, who.take(PhraseReader.MOST_MAYBE), all[0].at)
    }

    private val firsts = known.flatMapTo(HashSet()) { k -> k.sure.filter { it.parts.size > 1 }.map { it.parts[0].key }.filter { it !in TITLES } }

    /** « الفوزان », « fawzan », « ابن فوزان »: the end of the name alone, unless it is first a word or somebody of the past. */
    private fun family(tokens: List<String>, p: Part, f: Form, titled: Boolean): Boolean {
        val last = f.parts.last()
        if (f.parts.size < 2 || p.glued != last.glued || !(p.key == last.key || titled && same(p.key, last.key)) || p.key in PAST) return false
        // « آل الشيخ », but « al sheikh » is only « the sheikh ».
        if (last.key == "alsheikh") return !p.latin || titled
        if (p.key in GENERIC) return titled && !p.son && p.article && last.article && p.key !in WEAK || titled && p.key == "عباد" && p.article
        if (p.son) return if (last.son) f.byHand && p.article == last.article && p.key !in PAST_SONS else !p.article && p.key !in WORDS && p.key !in PAST_SONS
        if (titled) return true
        return p.key !in WORDS && p.key.length > 3 && !last.son && (p.latin || p.article || !last.article && !tokens[p.to].startsWith("ال"))
    }

    /** « محمد بن بازمول » for « محمد بن عمر بازمول »: his first name and his family, whatever is said of the fathers. How many pieces. */
    private fun pair(said: List<Part>, i: Int, f: Form): Int? {
        val name = f.parts
        if (name.size < 2 || said[i].son || !same(said[i].key, name[0].key)) return null
        var at = i
        var n = 0
        var son = false
        while (n < name.lastIndex) {
            val next = said.getOrNull(at + 1)?.takeIf { it.from == said[at].to + 1 } ?: return null
            n = (name.lastIndex downTo n + 1).firstOrNull { same(next.key, name[it].key) } ?: return null
            son = son || next.son
            at++
        }
        val last = said[at]
        if (last.key in WEAK || last.key in PAST && last.son || last.son && last.key in GENERIC || last.son && last.article && !name.last().article || !last.latin && last.article && !name.last().article) return null
        return (at - i + 1).takeIf { size -> said.subList(i, i + size).map { it.key } !in HOMONYMS }
    }

    /** How many pieces from [i] are the end of [form], from its piece [first], and whether they are written the same. */
    private fun run(said: List<Part>, i: Int, form: Form, first: Int): Pair<Int, Boolean>? {
        val name = form.parts
        // « صالح العثيمين » is not محمد بن صالح العثيمين.
        if (said[i].son != form.son(first) || !same(said[i].key, name[first].key)) return null
        // « صالح الفوزان » is in صالح بن فوزان الفوزان: every way to the last piece.
        fun rest(at: Int, n: Int): Pair<Int, Boolean>? {
            if (n == name.lastIndex) return at to true
            val next = said.getOrNull(at + 1)?.takeIf { it.from == said[at].to + 1 }
            if (next != null) for (m in name.lastIndex downTo n + 1) if (same(next.key, name[m].key) && (!next.son || form.son(m))) rest(at + 1, m)?.let { return it.first to (it.second && next.key == name[m].key) }
            // « صالح بن فوزان », « ربيع بن هادي ».
            return if (first == 0 && n > 0 && said[at].son && form.son(n) && !said[at].generic) at to true else null
        }
        val (at, sameLetters) = rest(i, first) ?: return null
        val exact = sameLetters && said[i].key == name[first].key
        val size = at - i + 1
        val last = said[at]
        // « ابن عقيل » the grammarian, « ابن القاسم » the companion of Malik: only the whole name is of today.
        if (last.son && last.key in OLD_SONS && (size == 1 || last.article && !name.last().article || last.key in PAST_SONS && size < name.size)) return null
        if (size == 1) return if (last.son && form.byHand && name.last().son && (!last.generic || form.ask) && exact) 1 to true else null
        if (last.key in WEAK && (!last.article && last.key != "الله" || size < name.size)) return null
        if (said.subList(i, at + 1).map { it.key } in HOMONYMS) return null
        // « السعد » is a family, « سعد » a first name.
        val family = last.article && name.last().article && last.key !in WEAK
        if (!family && said.subList(i, at + 1).all { it.generic } && !(form.whole && size == name.size)) return null
        return size to exact
    }

    /** One wrong letter in a long piece. */
    private fun same(a: String, b: String) = a == b || (a.length > 5 && b.length > 5 && a[0] == b[0] && !a.startsWith("abd") && PhraseReader.distance(a, b, 1) <= 1)

    /** In Arabic with its article, as it is written: « رسلان », « الألباني », but « عباد » is only « servants ». */
    private fun short(tokens: List<String>, p: Part): String {
        val t = tokens[p.to]
        return if (p.latin) p.key else if (p.article && !t.startsWith("ال")) "ال" + p.key else t
    }

    private companion object {
        val IBN = setOf("ibn", "bin", "ben", "ibnou", "bint", "بن", "ابن", "بنت", "ابنه")
        val FATHER = setOf("abou", "abu", "aboul", "abul", "abi", "aba", "ابو", "ابي", "ابا")
        val MOTHER = setOf("oum", "oumm", "um", "umm", "ام")
        val SERVANT = setOf("abd", "abdel", "abdul", "abdoul", "abdal", "abder", "abdur", "abdour", "abdou", "abdu", "عبد")
        val ARTICLES = setOf("al", "el", "as", "ash", "ach", "an", "ar", "at", "ad", "az", "adh", "ath", "ed", "es", "er", "ul", "ال")
        /** « جار الله »: one piece. */
        val OF_ALLAH = setOf("جار", "الجار", "عوض", "jar", "awad")
        val SHEIKH = setOf("cheikh", "chaykh", "sheikh", "shaykh", "sheik", "الشيخ")

        fun parts(tokens: List<String>): List<Part> {
            val out = ArrayList<Part>()
            var from = -1
            var son = false
            var article = false
            var glued = ""
            for ((i, t) in tokens.withIndex()) {
                if (from < 0 && (t == "الله" || t == "allah") && i > 0 && tokens[i - 1] in OF_ALLAH) {
                    out += out.removeLast().let { Part(it.key + (if (it.latin) "alah" else t), it.son, it.article, it.latin, it.glued, it.from, i) }
                    continue
                }
                if (from < 0) from = i
                val joined = if (glued == "" && t.startsWith("عبدال") && t.length > 6) "abd" to divine(TextNorm.stem(t.substring(3))) else if (glued == "" && t.startsWith("abd") && t !in SERVANT) "abd" to servant(t) else null
                when {
                    joined == null && t in IBN && glued == "" -> { son = true; continue }
                    joined == null && glued == "" && i < tokens.lastIndex && (t in FATHER || t in MOTHER || t in SERVANT && tokens[i + 1] !in IBN) -> { glued = if (t in SERVANT) "abd" else if (t in MOTHER) "um" else "abu"; continue }
                    t in ARTICLES && i < tokens.lastIndex -> { article = true; continue }
                }
                val key = when {
                    joined != null -> joined.first + joined.second
                    t in SHEIKH && article && (t[0] in 'a'..'z' || tokens[i - 1] == "ال") -> "alsheikh"
                    t[0] in 'a'..'z' -> glued + latin(t)
                    else -> glued + TextNorm.stem(t).let { if (glued == "abd") divine(it) else it }
                }
                out += Part(key, son, article || t != TextNorm.stem(t), t[0] in 'a'..'z', joined != null || glued != "", from, i)
                from = -1; son = false; article = false; glued = ""
            }
            return out
        }

        /** « عبد الرازق » is written for « عبد الرزاق ». */
        private fun divine(name: String) = if (name == "رازق") "رزاق" else name

        /** « abdelaziz », « abdulaziz », « abderrahman »: what follows « servant of ». */
        private fun servant(token: String): String {
            val rest = token.substring(3)
            if (Regex("[aou]*l+ah?").matches(rest)) return latin("allah")
            val name = rest.trimStart('a', 'e', 'o', 'u')
            return latin(if (name.length > 3 && name.length < rest.length && (name[0] == 'l' || name[0] == name[1])) name.substring(1) else name)
        }

        private val doubled = Regex("(.)\\1+")
        private val same = mapOf("saleh" to "salih", "khaled" to "khalid", "youssef" to "yusuf", "yousef" to "yusuf", "yusef" to "yusuf", "omar" to "umar", "othman" to "uthman", "osman" to "uthman")

        /** One spelling for French, English and usual ones: « Outheymine », « Uthaymin », « Otheimeen ». */
        fun latin(token: String): String {
            var s = same[token] ?: token
            if (s.length > 5) s = s.replace(Regex("(in|an|un)e$"), "$1")
            s = s.replace("dj", "j").replace("ch", "x").replace("sh", "x").replace("gh", "g").replace("dh", "d").replace("th", "t").replace('q', 'k')
                .replace(Regex("ou|oo"), "u").replace(Regex("aw|au|ow|ew"), "u").replace(Regex("ee|ei|ey|ay|ai|ie"), "i").replace('y', 'i').replace('o', 'u').replace('w', 'u').replace('e', 'a')
            s = doubled.replace(s, "$1")
            return if (s.length > 3 && s.endsWith("ah")) s.dropLast(1) else s
        }

        private fun keys(text: String) = parts(TextNorm.tokens(text)).mapTo(HashSet()) { it.key }

        /** Words and divine names that a name may end with. */
        val WEAK = keys("imam الإمام العيد السلفي salafi الدين din الله العزيز الكريم الرحيم الخالق اللطيف العظيم الوهاب الرزاق المالك العباد")

        /** Alone or together, they do not say who. */
        val GENERIC = WEAK + ("محمد|عبد الله|أحمد|صالح|عبد الرحمن|علي|إبراهيم|سليمان|خالد|سعد|ناصر|عبد العزيز|عبد الكريم|عبد السلام|عبد المحسن|عبد الرزاق|عبد الوهاب|عبد المالك|عبد الملك|عبد اللطيف|عبد الرحيم|حسن|حسين|" +
            "عمر|عثمان|بكر|أبو بكر|يوسف|يعقوب|موسى|عيسى|إسماعيل|إسحاق|نوح|آدم|داود|يحيى|أيوب|نصر|محمود|مسعود|سعيد|زيد|طارق|حمد|فهد|طالب|أنس|معاذ|بلال|حمزة|عباس|حكيم|سعود|" +
            "mohammed|muhammad|mouhammad|mohamed|abdallah|ahmad|ahmed|salih|abdurrahman|ali|ibrahim|sulayman|khalid|saad|nasir|abdulaziz|rahman|aziz|abdulkarim|abdussalam|abdulmuhsin|abdurrazzaq|abdulwahhab|abdulmalik|abdullatif|abdurrahim|" +
            "hasan|hassan|hussein|husayn|housayn|omar|uthman|bakr|abu bakr|yusuf|yaqub|musa|moussa|issa|isa|ismail|ishaq|nuh|adam|dawud|yahya|ayyub|nasr|mahmoud|masud|zayd|tariq|hamad|fahd|talib|anas|muadh|bilal|hamza|abbas|hakim|saud")
            .split('|').flatMap(::keys)

        /** « The prophet … »: whoever is named next is not a scholar of today. */
        val NOT_OF_TODAY = keys("prophete prophet messager messenger compagnon companion sahabi النبي نبي الرسول رسول الصحابي سيدنا")

        /** « ابن عقيل » (the grammarian), « ابن القاسم » (the companion of Malik), « حكيم بن حزام »: men of the past. */
        val OLD_SONS = keys("aqil عقيل qasim القاسم hizam حزام")

        /** Also the name of somebody else, who is better known: only the full name says who. */
        val HOMONYMS = listOf("حسن البنا", "hasan al banna", "hassan al banna").map { n -> parts(TextNorm.tokens(n)).map { it.key } }.toSet()

        /** Before a name: « le cheikh … ». Without « imam », said first of those of the past. */
        val TITLES = keys("cheikh شيخنا العلامة allama docteur doctor dr الدكتور دكتور الأستاذ ustadh oustadh oustaz fadilat فضيلة") + "شيخ" + "alsheikh"

        /** First names that no scholar of the list bears: « حاتم الحويني » is another man. */
        val FIRST_NAMES = GENERIC - WEAK + keys(
            "حاتم هاني وائل رامي مازن بسام غسان نبيل كريم شريف أشرف أيمن إيهاب عماد علاء حازم حسام هيثم معتز مجدي سمير منير مروان نزار زياد إياد رائد راشد رشيد فؤاد عصام أكرم أنور فاروق ممدوح مدحت رفعت عمرو عمار ياسين طه زكريا " +
                "مالك منصور ماجد نايف نواف بدر تركي فارس سيف هادي مهدي عاصم أمجد نعيم سفيان مصعب أسعد لؤي وسيم شعبان رجب جابر حامد مبارك سلمان فيصل عبدالله فاطمة عائشة خديجة مريم زينب نوال أسماء سارة نورة هند سعاد ليلى " +
                "hatim hatem hani wael rami mazen bassam ghassan nabil karim sharif cherif ashraf achraf ayman imad alaa hazem houssam haytham samir mounir marwan nizar ziyad ziad rashid rachid fouad issam akram anwar farouk farouq amr ammar yassine yasin taha zakaria zakariya " +
                "malik mansour majid nayef badr turki faris saif hadi mahdi asim amjad naim soufiane mousab mubarak salman fatima aicha aisha khadija maryam zaynab nawal asma sarah hind layla jamal amin amine reda walid suhaib sohaib nouman yasir youcef brahim mehdi",
        )

        /** Beside a name, these are not a part of it: « فتاوى الألباني », « livre de … ». */
        val WORKS = TextNorm.tokens(
            "فتاوى فتوى فتاوي كلام قول قال أقوال سلسلة كتب مؤلفات محاضرة محاضرات خطبة خطب موعظة رد ردود رأي موقف منهج نصيحة نصائح تلاوة قراءة سورة تفسير تصحيح تحقيق تعليق تعليقات شريط أشرطة سؤال جواب لقاء ترجمة سيرة حياة وفاة تلاميذ طلاب ولد " +
                "fatwa fatwas fatawa livres audio audios khutba khoutba sermon sermons rappel rappels assise assises question questions reponse reponses avis parole paroles biographie biography vie life refutation recitation recitations tafsir charh sharh dourous series serie selon according opinion view advice eleve eleves student students and et",
        ).toHashSet()

        /** « مسجد الراجحي », « fondation Ibn Baz »: said before the name, a place and not the man. */
        val PLACES = keys("مسجد جامع جامعة معهد مدرسة مؤسسة شارع حي mosquee masjid mosque institut institute universite university ecole school fondation foundation rue street")
        val BANK = keys("bank banque banks مصرف بنك أسهم سهم carte card compte")
        val BANKS = keys("rajhi الراجحي")

        /** Alone, first a word or somebody else: proposed only behind « cheikh ». */
        val WORDS = OLD_SONS + keys(
            "الأخضر الأزهري الأنصاري البدر البدير البسام التركي الجهني الحربي الحمد الحميد الخالق الخلفي الخليل الخميس الدرويش الدين الذماري الراشدي الريس الزامل السالمي السبت السبيل السعد السندي الشايع الشيخ الصقير الطويل الطيار العباسي العدني العقل العقيل " +
                "الفقيهي القاسم القاضي القحطاني القصير الماجد المحمدي المحمود المصباح المسباح المصري المصلح المطلق المقدم المنيع المهنا النجدي النقيب الهلالي بالي جابر جمعة حسان خياط رباني رحماني رمضاني سلمان شاكر شريفي طالب ظهير فريد قاسم ماضي مبارك مختار بدوي أمين " +
                "akhdar azhari ansari badr budayr bassam turki juhani harbi hamad humayyid khaliq khalafi khalil khamis darwish rashidi rayyis zamil salimi sabt subayyil saad sindi tawil tayyar abbasi adani aql aqil faqihi qasim qadi qahtani qusayyir majid muhammadi mahmud misbah masri misri " +
                "muslih mutlaq muqaddim mani muhanna najdi naqib hilali bali jaber jabir jumua jouma djoumaa khayyat rabbani rahmani ramadani salman shakir cherifi sharifi talib zaheer dhahir farid madi mubarak mukhtar badawi amin zai jami جامي imam eid salafi latif azim rida",
        )

        /** Never one of today, even behind « cheikh ». */
        val PAST = keys("bukhari boukhari البخاري qarafi القرافي banna البنا")

        /** « ابن رسلان », « ابن شاكر », « ابن المبارك »: others than those of the list. */
        val PAST_SONS = keys("aqil عقيل jabir jaber جابر حسان mubarak مبارك رسلان raslan شاكر shakir سلمان salman خياط khayyat")

        /** [short]: one word is enough. [forms]: other names, that the three of the catalogue do not hold. */
        class Usual(val short: Set<String>, val names: List<String>, val forms: List<Form>)

        /**
         * How people say a name, by hand: the catalogue of the phone gives only one name for each language. The short forms of
         * `data/scholars.json` without those that are also common words (« العباد », « jami »), then whole names; « ? »: also said of somebody else, so asked.
         */
        val USUAL: List<Pair<List<Part>, Usual>> = """
            Muhammad ibn Salih al-Uthaymin: outheymine uthaymeen العثيمين | ابن عثيمين | محمد بن عثيمين | Muhammad ibn Uthaymin
            Abd al-Muhsin al-Abbad: | عبد المحسن العباد
            Abd al-Rahman al-Sa'di: | ابن سعدي | Ibn Sa'di
            Muhammad al-Imam: | محمد الإمام
            Sultan al-Eid: | سلطان العيد
            Abdullah ibn Zayd Al Mahmud: | ?ابن محمود | ?عبد الله بن محمود
            Muhammad Isma'il al-Salafi: | ?محمد السلفي
            Muhammad Nasir al-Din al-Albani: albani الألباني
            Muhammad Aman al-Jami: الجامي
            Salih al-Luhaydan: luhaidan اللحيدان
            Ahmad ibn Yahya al-Najmi: najmi
            Abd al-Karim al-Khudayr: khudair الخضير
            Abd al-Rahman al-Barrak: barrak البراك
            Abd al-Aziz al-Rajhi: rajhi
            Salih al-Usaymi: usaimi العصيمي
            Muhammad Salih al-Munajjid: munajjid المنجد
            Abd al-Rahman al-Sudais: sudais السديس السيدس
            Sa'ud al-Shuraym: shuraim الشريم
            Maher al-Mu'ayqli: muaiqli muaiqly maiqli المعيقلي | Maher Maiqli
            Abd al-Bari al-Thubayti: الثبيتي
            Muqbil ibn Hadi al-Wadi'i: moqbil muqbil wadii الوادعي
            Yahya al-Hajuri: hajuri الحجوري
            Muhammad Sa'id Raslan: raslan rslan رسلان
            Abu Ishaq al-Huwayni: heweny huwaini الحويني
            Mustafa al-Adawi: adawi
            Muhammad Ali Ferkous: ferkous farkous فركوس
        """.trim().lines().map { line ->
            val (name, said) = line.trim().split(":", limit = 2)
            val each = said.split('|').map { it.trim() }
            parts(TextNorm.tokens(name)) to Usual(
                TextNorm.tokens(each[0]).mapTo(HashSet()) { if (it[0] in 'a'..'z') latin(it) else it },
                each.drop(1).filter { !it.startsWith("?") },
                each.drop(1).map { f -> Form(parts(TextNorm.tokens(f)), whole = true, sonOfLast = true, byHand = true, ask = f.startsWith("?")) },
            )
        }
    }
}
