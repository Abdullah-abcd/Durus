package com.durus.app.ui2.screen

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.ui2.component.InkChip
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.Segments
import com.durus.app.ui2.component.appLocale
import com.durus.app.ui2.component.subjectIcon
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.appLanguages
import com.durus.app.ui2.data.changeLanguage
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalShell

@Immutable
data class WelcomeUi(
    val language: String = "fr",
    /** Empty: the lessons have not arrived yet, nothing is asked about them. */
    val subjects: List<SubjectChoice> = emptyList(), val chosen: Set<String> = emptySet(), val level: Int? = null,
    /** False: opened again from Settings, without the greeting. */
    val first: Boolean = true,
)

fun welcomeUi(l: Learning?, c: Choices, language: String) = WelcomeUi(
    language, l?.shelf?.subjects.orEmpty().map { SubjectChoice(it.id, subjectName(it, language)) }, c.subjects, c.level, !c.welcomed,
)

class WelcomeActions(val language: (String) -> Unit = {}, val subject: (String) -> Unit = {}, val level: (Int) -> Unit = {}, val done: () -> Unit = {})

@Composable
fun WelcomeScreen() {
    val learner = LocalLearner.current ?: return WelcomeContent(WelcomeUi())
    val shell = LocalShell.current
    val activity = LocalActivity.current
    val now by learner.now.collectAsStateWithLifecycle()
    val choices by learner.store.choices.collectAsStateWithLifecycle(null)
    val language = appLocale().language
    val state = remember(now?.shelf, choices, language) { choices?.let { welcomeUi(now, it, language) } } ?: return
    // Leaving, by the button or by « retour », is an answer: it is never shown again by itself.
    val done = { learner.change { it.copy(welcomed = true, subjectsAsked = it.subjectsAsked || it.subjects.isNotEmpty()) }; shell.back(); Unit }
    BackHandler(onBack = done)
    WelcomeContent(
        state, WelcomeActions(
            language = { if (it != language) changeLanguage(activity, it) },
            subject = { id -> learner.change { it.copy(subjects = if (id in it.subjects) it.subjects - id else it.subjects + id) } },
            level = { n -> learner.change { it.copy(level = n) } }, done = done,
        ),
    )
}

/** One page, one button that always works: every choice may be left aside. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeContent(state: WelcomeUi, actions: WelcomeActions = WelcomeActions()) = Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.screen, vertical = Space.l)) {
        if (state.first) {
            Logo()
            Text(stringResource(R.string.ui2_welcome_title), Modifier.padding(top = Space.l).semantics { heading() }, style = Type.screenTitle.let { if (state.language == "ar") it.copy(letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified) else it })
            Segments(appLanguages, state.language, actions.language, Modifier.padding(top = Space.l))
        } else {
            InkIconButton(DurusIcons.Back, stringResource(R.string.ui2_back), actions.done)
            Text(stringResource(R.string.ui2_welcome_again), Modifier.padding(top = Space.xs).semantics { heading() }, style = Type.screenTitle)
        }
        if (state.subjects.isNotEmpty()) {
            Question(R.string.ui2_day_ask)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                state.subjects.forEach { s -> InkChip(s.name, s.id in state.chosen, { actions.subject(s.id) }, icon = subjectIcon(s.id), maxLines = 3) }
            }
        }
        Question(R.string.ui2_welcome_level)
        Segments(
            listOf(1 to stringResource(R.string.ui2_welcome_level_1), 2 to stringResource(R.string.ui2_welcome_level_2), 3 to stringResource(R.string.ui2_welcome_level_3)), state.level ?: 0, actions.level,
        )
    }
    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().background(Durus.colors.background).padding(horizontal = Space.screen, vertical = Space.m), horizontalAlignment = Alignment.CenterHorizontally) {
        PrimaryButton(stringResource(if (state.first) R.string.ui2_welcome_go else R.string.ui2_welcome_ok), actions.done, icon = if (state.first) DurusIcons.PlayFilled else DurusIcons.Check)
        if (state.first && LocalConfiguration.current.screenHeightDp >= 480 && !Durus.textSize.isHuge) Text(stringResource(R.string.ui2_welcome_free), Modifier.padding(top = Space.m), color = Durus.colors.text2, style = Type.small)
    }
}

@Composable
private fun Question(text: Int) = Text(stringResource(text), Modifier.padding(top = Space.xl, bottom = Space.s).semantics { heading() }, style = Type.section)

@Composable
private fun Logo() = Row(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
    Text("دروس", style = Type.calligraphy(26))
    Box(Modifier.size(8.dp).background(Durus.colors.amber, Radius.pill))
    Text("Durus", style = Type.section)
}
