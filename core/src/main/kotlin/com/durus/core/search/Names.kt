package com.durus.core.search

import com.durus.core.text.TextNorm

/** A scholar as the search knows him: every way his name is written. */
data class ScholarName(val id: String, val names: List<String>)

/**
 * Who is named in a sentence. Naming the wrong person is worse than naming nobody: a scholar is recognised only by a name that no one
 * else of the list bears and that says more than a first name, « صالح الفوزان », « Ibn Baz », or by a short form of [SHORT]. A companion,
 * a prophet or an imam of the past shares a word with many names of today, never a whole name.
 */
internal class ScholarNames(scholars: List<ScholarName>) {
    /** One piece of a name. « abd al-Aziz », « Abou Bakr » and « Âl ach-Cheikh » are one. [son]: said behind « ibn ». */
    private class Part(val key: String, val son: Boolean, val article: Boolean, val latin: Boolean, val glued: Boolean, val from: Int, val to: Int) {
        val generic: Boolean get() = key in GENERIC
    }

    /** [whole]: a name that may be made of first names alone, « Mouhammad Hassân », when it is said in full. */
    private class Form(val parts: List<Part>, val whole: Boolean, val sonOfLast: Boolean, val byHand: Boolean) {
        /** « بن زيد » made from « أبو زيد » by a machine is not a name: the last « ibn » must be in a name that was written by hand. */
        fun son(at: Int) = parts[at].son && (at < parts.lastIndex || sonOfLast)
    }
    private class Known(val scholar: ScholarName, val forms: List<Form>, val short: Set<String>)

    private val known = scholars.map { s ->
        val forms = s.names.flatMap { n -> n.split('(', ')') }.map { n -> parts(TextNorm.tokens(n)) }.filter { it.isNotEmpty() }
        val byHand = forms.any { it.last().latin && it.last().son }
        val longest = forms.filter { !it.last().latin }.maxByOrNull { f -> f.sumOf { it.key.length } }
        Known(
            s, forms.map { Form(it, it.last().latin || it.size > 2, it.last().latin || byHand || it === longest && it.size > 1, it.last().latin || byHand) },
            SHORT.filter { (full, _) -> forms.any { f -> full.size == f.size && full.indices.all { full[it].key == f[it].key } } }.flatMapTo(HashSet()) { it.second },
        )
    }

    /** The scholar and the places of the words that name him; null: nobody, or more than one could be meant. */
    fun find(tokens: List<String>): Pair<ScholarName, IntRange>? {
        val said = parts(tokens)
        class Match(val who: ScholarName, val at: IntRange, val exact: Boolean, val size: Int)
        val all = ArrayList<Match>()
        for (i in said.indices) {
            // « Ahmad, son of Salih al-… », « Abdallah's father », « the prophet … »: somebody else.
            val before = said.getOrNull(i - 1)?.takeIf { it.to + 1 == said[i].from }
            if (before != null && (before.generic || before.key.startsWith("abu") || before.key in NOT_OF_TODAY)) continue
            // « فلان بن باز »: the son of somebody. Only « ابن باز » names him alone.
            if (before != null && tokens[said[i].from] == "بن") continue
            for (k in known) {
                if (!said[i].son && !said[i].glued && short(tokens, said[i]) in k.short) all += Match(k.scholar, said[i].from..said[i].to, true, 1)
                for (f in k.forms) for (first in f.parts.indices) run(said, i, f, first)?.let { (size, exact) -> all += Match(k.scholar, said[i].from..said[i + size - 1].to, exact, size) }
            }
        }
        val best = all.filter { m -> m.exact || all.none { it.exact } }.let { l -> val most = l.maxOfOrNull { it.size }; l.filter { it.size == most } }
        return best.firstOrNull()?.takeIf { b -> best.all { it.who === b.who } }?.let { it.who to it.at }
    }

    /** How many pieces from [i] are the end of [form], from its piece [first], and whether they are written the same. */
    private fun run(said: List<Part>, i: Int, form: Form, first: Int): Pair<Int, Boolean>? {
        val name = form.parts
        // « صالح العثيمين » is not محمد بن صالح العثيمين.
        if (said[i].son != form.son(first) || !same(said[i].key, name[first].key)) return null
        // « صالح الفوزان » is in صالح بن فوزان الفوزان: every way to the last piece.
        fun rest(at: Int, n: Int): Pair<Int, Boolean>? {
            if (n == name.lastIndex) return at to true
            val next = said.getOrNull(at + 1)?.takeIf { it.from == said[at].to + 1 } ?: return null
            for (m in name.lastIndex downTo n + 1) if (same(next.key, name[m].key) && (!next.son || form.son(m))) rest(at + 1, m)?.let { return it.first to (it.second && next.key == name[m].key) }
            return null
        }
        val (at, sameLetters) = rest(i, first) ?: return null
        val exact = sameLetters && said[i].key == name[first].key
        val size = at - i + 1
        val last = said[at]
        if (last.son && last.key in OLD_SONS && size < 3) return null
        if (size == 1) return if (last.son && form.byHand && name.last().son && !last.generic && exact) 1 to true else null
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
        val SHEIKH = setOf("cheikh", "chaykh", "sheikh", "shaykh", "sheik", "الشيخ")

        fun parts(tokens: List<String>): List<Part> {
            val out = ArrayList<Part>()
            var from = -1
            var son = false
            var article = false
            var glued = ""
            for ((i, t) in tokens.withIndex()) {
                if (from < 0) from = i
                val joined = if (glued == "" && t.startsWith("عبدال") && t.length > 6) "abd" to TextNorm.stem(t.substring(3)) else if (glued == "" && t.startsWith("abd") && t !in SERVANT) "abd" to servant(t) else null
                when {
                    joined == null && t in IBN && glued == "" -> { son = true; continue }
                    joined == null && glued == "" && i < tokens.lastIndex && (t in FATHER || t in MOTHER || t in SERVANT && tokens[i + 1] !in IBN) -> { glued = if (t in SERVANT) "abd" else if (t in MOTHER) "um" else "abu"; continue }
                    t in ARTICLES && i < tokens.lastIndex -> { article = true; continue }
                }
                val key = when {
                    joined != null -> joined.first + joined.second
                    t in SHEIKH && article && (t[0] in 'a'..'z' || tokens[i - 1] == "ال") -> "alsheikh"
                    t[0] in 'a'..'z' -> glued + latin(t)
                    else -> glued + TextNorm.stem(t)
                }
                out += Part(key, son, article || t != TextNorm.stem(t), t[0] in 'a'..'z', joined != null || glued != "", from, i)
                from = -1; son = false; article = false; glued = ""
            }
            return out
        }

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

        /** One word is enough for these: the short forms of `data/scholars.json`, without those that are also common words (« العباد », « jami »). */
        val SHORT: List<Pair<List<Part>, Set<String>>> = """
            Muhammad ibn Salih al-Uthaymin: outheymine uthaymeen العثيمين
            Muhammad Nasir al-Din al-Albani: albani الألباني
            Muhammad Aman al-Jami: الجامي
            Salih al-Luhaydan: luhaidan اللحيدان
            Ahmad ibn Yahya al-Najmi: najmi
            Abd al-Karim al-Khudayr: khudair الخضير
            Abd al-Rahman al-Barrak: barrak البراك
            Abd al-Aziz al-Rajhi: rajhi
            Salih al-Usaymi: usaimi العصيمي
            Muhammad Salih al-Munajjid: munajjid المنجد
            Abd al-Rahman al-Sudais: sudais السديس
            Sa'ud al-Shuraym: shuraim الشريم
            Maher al-Mu'ayqli: muaiqli muaiqly المعيقلي
            Abd al-Bari al-Thubayti: الثبيتي
            Muqbil ibn Hadi al-Wadi'i: moqbil muqbil wadii الوادعي
            Yahya al-Hajuri: hajuri الحجوري
            Muhammad Sa'id Raslan: raslan رسلان
            Abu Ishaq al-Huwayni: heweny huwaini الحويني
            Mustafa al-Adawi: adawi
            Muhammad Ali Ferkous: ferkous farkous فركوس
        """.trim().lines().map { line ->
            val (name, short) = line.trim().split(": ")
            parts(TextNorm.tokens(name)) to TextNorm.tokens(short).mapTo(HashSet()) { if (it[0] in 'a'..'z') latin(it) else it }
        }
    }
}
