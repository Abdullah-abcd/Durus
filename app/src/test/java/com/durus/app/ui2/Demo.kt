package com.durus.app.ui2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.durus.app.ui2.component.ActionRow
import com.durus.app.ui2.component.ActionUi
import com.durus.app.ui2.component.DayPath
import com.durus.app.ui2.component.DayUi
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.NameBlock
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.QuietButton
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.StepState
import com.durus.app.ui2.component.StepUi
import com.durus.app.ui2.component.SubjectBar
import com.durus.app.ui2.component.SubjectUi
import com.durus.app.ui2.component.VideoCard
import com.durus.app.ui2.component.VideoRow
import com.durus.app.ui2.component.VideoUi
import com.durus.app.ui2.component.WeekLine
import com.durus.app.ui2.component.subjectIcon
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.part

/** The screens of the mockup, made of the shared parts only: they show whether the parts are enough and right. Not in the app. */
object Demo {
    fun lesson(picture: String?) = VideoUi(
        "t2", "Leçon 2 · Explication de « Kitâb at-Tawhîd »", "Ibn ’Outheymine", 5580, "الدرس الثاني ــ شرح كتاب التوحيد", "ابن عثيمين",
        images = listOfNotNull(picture), progress = 0.32f,
    )
    fun other(picture: String?, id: String = "v6") = VideoUi(id, "La prière pour demander la pluie : définition, statut et lieu", "’Abdallâh al-Moutlaq", 552, "صلاة الاستسقاء", "عبد الله المطلق", listOfNotNull(picture), scholarSeen = true)
    val week = "LMMJVSD".mapIndexed { i, l -> DayUi(l.toString(), "jour ${i + 1}", i < 3, i == 3) }
    val subjects = listOf(
        "aqida" to "Croyance", "priere" to "Prière", "fiqh" to "Fiqh", "hadith" to "Hadith", "tafsir" to "Tafsir", "comportement" to "Comportement",
        "arabe" to "Langue arabe", "sira" to "Sira et biographies", "famille" to "Famille", "audela" to "Au-delà", "jahiliyya" to "Quitter la Jahiliyya",
    ).mapIndexed { i, (id, name) -> SubjectUi(id, name, subjectIcon(id), isNew = i == 1) }

    @Composable
    fun Today(picture: String?) = ScreenFrame("Aujourd’hui", tab = Tab.TODAY, above = {
        androidx.compose.foundation.layout.Column { Text("Jeudi 24 décembre", style = Type.kicker); Text(com.durus.app.ui2.component.sameOrder("15 Rajab 1448"), color = Durus.colors.text2, style = Type.small) }
    }, trailing = { InkIconButton(DurusIcons.Settings, "Réglages", {}, badge = true) }) {
        part("week") { WeekLine(week, Modifier.padding(top = 12.dp, bottom = 14.dp)) }
        part("card") {
            Text("On reprend ici", Modifier.padding(bottom = 4.dp), color = Durus.colors.text2, style = Type.kicker)
            VideoCard(lesson(picture), {}, onScholar = {}) {
                PrimaryButton("Reprendre · il reste 63 min", {}, icon = DurusIcons.PlayFilled)
                if (Durus.textSize.isHuge) { QuietButton("Autre chose", {}, icon = DurusIcons.Explore); QuietButton("Prévoir", {}, icon = DurusIcons.Calendar) }
                else Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuietButton("Autre chose", {}, Modifier.weight(1f), DurusIcons.Explore); QuietButton("Prévoir", {}, Modifier.weight(1f), DurusIcons.Calendar)
                }
            }
        }
        part("path") { DayPath(listOf(StepUi("Regarder", StepState.CURRENT, {}), StepUi("Les cartes à revoir", StepState.LATER, {}), StepUi("C’est fait", StepState.LATER)), Modifier.padding(top = 16.dp)) }
        part("next") { SectionTitle("Ensuite", link = "Mon fil") }
        part("r1") { VideoRow(other(picture), {}) { InkIconButton(DurusIcons.Keep, "Garder", {}) } }
        part("r2") { VideoRow(other(null, "n").copy(done = true), {}) { InkIconButton(DurusIcons.KeepFilled, "Gardé", {}, tint = Durus.colors.amber) } }
        part("r3") { VideoRow(other(picture, "o").copy(needsNetwork = true), {}) { InkIconButton(DurusIcons.Keep, "Garder", {}) } }
        part("acts") { ActionRow(listOf(ActionUi(DurusIcons.Keep, "Garder", {}), ActionUi(DurusIcons.Calendar, "Prévoir", {}), ActionUi(DurusIcons.Check, "Téléchargé", {}, on = true), ActionUi(DurusIcons.Share, "Partager", {}))) }
    }

    @Composable
    fun Explore(picture: String?, selected: String? = null, empty: Boolean = false, onSelect: (String?) -> Unit = {}) =
        ScreenFrame("Explorer", tab = Tab.EXPLORE, fixed = { SubjectBar(subjects, selected, onSelect, {}) }) {
            if (empty) part("empty") { EmptyState(DurusIcons.Search, "Rien avec ces filtres.", text = "Matière choisie : Sira et biographies.", action = "Tout effacer") }
            else { part("t") { SectionTitle("À découvrir") }; for (i in 0..9) part("v$i", "video") { VideoCard(other(picture, "v$i"), {}, Modifier.padding(bottom = 24.dp)) } }
        }

    @Composable
    fun Scholar() = ScreenFrame(null) {
        part("name") { NameBlock("صالح الفوزان", Modifier.padding(top = 4.dp)); Text("Sâlih al-Fawzân", Modifier.padding(top = 16.dp), style = Type.screenTitle) }
    }
}
