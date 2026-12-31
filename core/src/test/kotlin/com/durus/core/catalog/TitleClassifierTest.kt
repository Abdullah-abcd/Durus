package com.durus.core.catalog

import com.durus.core.catalog.VideoKind.KHUTBA
import com.durus.core.catalog.VideoKind.LESSON
import com.durus.core.catalog.VideoKind.RECITATION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TitleClassifierTest {
    private fun of(title: String, channel: String? = null) = TitleClassifier.classify(title, channel)
    private fun assertBook(id: String?, lesson: Int?, title: String) = of(title).let { assertEquals(title, id to lesson, it.book?.id to it.lesson) }

    @Test fun recitationOrLesson() {
        assertEquals(RECITATION, of("سورة القيامة بصوت ماهر المعيقلي").kind)
        assertEquals(LESSON, of("تفسير سورة القيامة لفضيلة الشيخ محمد بن صالح العثيمين").kind)
        assertEquals(LESSON, of("بماذا ختم الله سورة الزخرف؟").kind)
        assertEquals(LESSON, of("موعظة من سورة العنكبوت").kind)
        assertEquals(RECITATION, of("صلاة الفجر | ١ شوال ١٤٤٤ لفضيلة الشيخ د. صالح بن حميد من سورتي النور و الأحزاب").kind)
        assertEquals(LESSON, of("صلاة الاستسقاء تعريفها وحكمها ومكانها").kind)
        assertEquals(LESSON, of("هل يشرع صلاة العشاء خلف إمام يصلي التراويح؟").kind)
        assertEquals(LESSON, of("كلمة توجيهية عن الليلة – ليلة 27 من رجب ؟").kind)
        assertEquals(KHUTBA, of("خطبة الجمعة 23/6/1434").kind)
    }

    @Test fun surahSharhIsNotAnExplanation() = assertEquals(RECITATION, of("سورتي الضحى والشرح | صلاة الجمعة 1 شوال 1447هـ").kind)

    @Test fun aVerseAloneIsARecitationWhateverItsWords() = assertEquals(RECITATION, of("﴿وَهُدًى وَمَوْعِظَةٌ لِّلْمُتَّقِينَ﴾").kind)

    @Test fun theChannelSettlesOnlyWhatTheTitleDoesNotSay() {
        assertFalse(of("عبد الرحمن السديس").sure)
        assertEquals(RECITATION, of("عبد الرحمن السديس", "تلاوات الشيخ عبد الرحمن السديس").kind)
        assertEquals(LESSON, of("شرح كتاب التوحيد 3", "تلاوات الشيخ").kind)
    }

    @Test fun aRecitationHasNoOtherSubject() {
        assertEquals(listOf("recitation"), of("سورة الحج بصوت الشيخ ياسر الدوسري رمضان 1446").subjects)
        assertFalse("hereafter" in of("تفسير سورة القيامة").subjects)
    }

    @Test fun booksWhateverTheSpelling() {
        assertBook("tawhid", 12, "شرح كتاب التوحيد 12")
        assertBook("nayl", 61, "شرح نيل الاوطار / كتاب الصلاة/  الشيخ صالح بن حميد/  61")
        assertBook("muwatta", 132, "موطأ الإمام مالك {{132}} سماحة الشيخ العلامة عبد المحسن بن حمد العباد البدر")
        assertBook("riyad", 114, "114 | The Book of Forbidden Actions | Riyadh as-Salihin | Sheikh Dr. Sami Al-Suqair | 6 Rajab 144...")
        assertBook("qurra", 5, "5 of 27 | Explanation of Qurrat 'Uyun al-Muwahhidin | Sheikh Muhammad Aman al-Jami")
    }

    @Test fun theRightBookAmongSeveral() {
        assertBook("rawd", 17, "17- التعليق على الروض المربع شرح زاد المستقنع للبهوتي | الشيخ أ.د. خالد المشيقح")
        assertBook("bukhari", 2, "شرح كتاب التوحيد من صحيح البخاري (الدرس 2)")
        assertBook("tawhid_khuzayma", 5, "الدرس الخامس من شرح كتاب التوحيد لابن خزيمة || المحدث عبدالله السعد")
        assertBook("fath_majid", 7, "شرح كتاب فتح المجيد | الحلقة السابعة |  الشيخ  صالح الفوزان")
        assertBook("durra_sira", 6, "شرح كتاب الدرة المُضية في سيرة النبي صلى الله عليه وسلم للإمام عبد الغني المقدسي الدرس السادس")
    }

    @Test fun ordinaryWordsAreNotBooks() {
        assertBook(null, null, "برنامج | الجواب الكافي | رمضان ( 1447 ) | لمعالي الشيخ أ.د. سعد بن ناصر الشثري")
        assertNull(of("16 من 57- تفسير سورة فاطر / إليه يصعد الكلم الطيب والعمل الصالح يرفعه").book)
        assertNull(of("075 - [خطبة في سبل السلام] من كتاب مجموع متفرق للشيخ السعدي - كبار العلماء").book)
    }

    @Test fun lessonNumbers() {
        assertBook("tawhid", 35, "الدرس الخامس والثلاثون ــ شرح كتاب التوحيد لفضيلة الشيخ محمد بن صالح العثيمين")
        assertBook("muharrar", 16, "التعليق على كتاب المحرر لابن عبد الهادي (الجزء السادس عشر) - الشيخ المحدث عبد الله السعد")
        assertBook("rawd", 43, "شرح الروض المربع | الشيخ سامي الصقير | كتاب الطهارة |باب نواقض الوضوء|043")
        assertBook("mulakhkhas", 93, "الملخص الفقهي  - كتاب البيوع (الحلقة رقم 93 من 220) لفضيلة الشيخ صالح الفوزان")
        assertBook("shamail", 23, "دروس في الشمائل المحمدية 23-25 - الشيخ عرفات بن حسن المحمدي")
        assertBook("zad_maad", 36, "تعليقات على شرح مختصر زاد المعاد_36_هديه ﷺ في صلاة الضحى_الشيخ د. علي بن يحيى الحدادي")
        assertBook("muwatta", 6, "شرح الموطأ للإمام مالك 6  كتاب الصلاة   الجزء الثاني  الشيخ عبد الكريم الخضير")
    }

    @Test fun datesVersesAndYearsAreNotLessons() {
        assertBook("ibn_majah", null, "شرح سنن ابن ماجه 24-4-1448هـ | 5-10-2026م")
        assertBook("ibn_majah", 71, "شرح سنن ابن ماجه  الدرس 71 لفضيلة أ د الشيخ محمد بازمول حفظه الله ( 1442 09 20)")
        assertBook("ibn_kathir", null, "تفسير ابن كثير- سورة المائدة - للشيخ عبدالعزيزبن باز - آية 48")
        assertBook("khiraqi", 15, "١٥. شرح مختصر الخرقي (كتاب المناسك) من دروس مكة (درس ١٥) ٤ - ٣ - ١٤٤١  الشيخ محمد المختار الشنقيطي")
    }

    @Test fun subjects() {
        assertEquals(listOf("fasting", "fiqh"), of("حكم استخدام الإبر المسكنة والمضاد الحيوي في الوريد للصائم").subjects)
        assertEquals(listOf("hadith", "prayer"), of("شرح نيل الاوطار / كتاب الصلاة/ 61").subjects)
        assertEquals("أم is also the word for \"or\"", emptyList<String>(), of("هل مكة أفضل أم المدينة؟").subjects)
        assertEquals("the date is not the subject", emptyList<String>(), of("لقاء مفتوح 12 رمضان 1440هـ").subjects)
    }

    @Test fun everyBookPointsToAKnownSubjectAndFindsItself() {
        val books = BookDictionary.books
        assertEquals(books.size, books.map { it.id }.toSet().size)
        books.forEach { b ->
            assertTrue(b.id, b.subject in Subjects.ids)
            assertTrue(b.id, Regex("[a-z0-9][a-z0-9_-]{0,63}").matches(b.id))
            b.keys.forEach { assertEquals(b.id, BookDictionary.find(it, lesson = true)?.book?.id) }
        }
    }

    @Test fun oddTitlesAreHarmless() {
        listOf("", " ", "﴿", "99999999999999", "الدرس", "1/2", "الدرس الثاني الثالث", "\uD83D", "(((((", "x".repeat(20_000), "1 ".repeat(5_000), "الدرس ".repeat(3_000))
            .forEach { of(it) }
    }

    /** The sample of docs/refonte. Its column `type_titre` came from a first script, not from a person: its errors are corrected here. */
    @Test fun sampleOf300() {
        val rows = File("../docs/refonte/echantillon.csv").readLines().drop(1).map(::csv)
        assertEquals(300, rows.size)
        val recited = setOf(110, 111, 112, 113, 114, 118, 119, 163, 165, 211, 214)
        val taught = setOf(126, 128, 265, 267, 268)
        val undecidable = setOf(23, 86, 88, 227, 287) // the title does not tell, even to a person
        val wrong = rows.indices.filter { it !in undecidable }.filter { i ->
            val truth = if (i in recited) true else if (i in taught) false else rows[i][6] == "recitation"
            (of(rows[i][4]).kind == RECITATION) != truth
        }
        assertEquals("a bare verse, without its brackets", listOf(165), wrong)
        rows.filter { it[15].isNotEmpty() }.forEach { assertTrue(it[4], of(it[4]).book != null) }
    }

    /** Titles that a person sorted before the rules saw them: a change of the rules may not do worse. */
    @Test fun controlOf200() {
        val rows = javaClass.getResource("/titles-control.tsv")!!.readText().lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split('\t') }
        assertEquals(200, rows.size)
        var kind = 0; var book = 0; var lesson = 0; var subject = 0; var labels = 0; var rightLabels = 0
        val named = rows.count { it[1] !in setOf("-", "?") }
        for ((k, b, n, s, title) in rows) {
            val i = of(title)
            if (i.kind.code == k) kind++
            if (b != "?" && b != "-" && i.book?.id == b) { book++; if ((i.lesson?.toString() ?: "-") == n) lesson++ }
            if (b == "-" ) assertNull(title, i.book)
            if (k != "r" && s != "-") {
                val good = s.split(',')
                if (i.subjects.any { it in good }) subject++
                labels += i.subjects.size; rightLabels += i.subjects.count { it in good }
            }
        }
        println("control: kind $kind/200, book $book/$named, lesson $lesson/$book, subject found $subject, labels right $rightLabels/$labels")
        assertTrue("kind $kind", kind >= 198)
        assertTrue("book $book of $named", book == named)
        assertTrue("lesson $lesson of $book", lesson == book)
        assertTrue("subject $subject", subject >= 95)
        assertTrue("labels $rightLabels of $labels", rightLabels >= labels * 0.95)
    }

    private fun csv(line: String): List<String> {
        val out = ArrayList<String>(); val cell = StringBuilder(); var quoted = false
        for (c in line) when {
            c == '"' -> { quoted = !quoted }
            c == ',' && !quoted -> { out += cell.toString(); cell.clear() }
            else -> cell.append(c)
        }
        return out + cell.toString()
    }
}
