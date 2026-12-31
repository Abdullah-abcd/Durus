package com.durus.app.ui2.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.R
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.ui2.component.ArabicText
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.LoadingState
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.durationText
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.LearningPath
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.PathProgress
import com.durus.app.ui2.data.PathStepState
import com.durus.app.ui2.data.current
import com.durus.app.ui2.data.parsePaths
import com.durus.app.ui2.design.Durus
import com.durus.core.progress.DayPath
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.Tab
import com.durus.app.ui2.nav.part
import com.durus.core.rec.OpenedFrom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** [paths] null: the file of the app could not be read. [saved]: the lessons that are in the phone. */
data class PathsUi(val paths: List<PathProgress>?, val saved: Set<String> = emptySet())

class PathsModel(learner: Learner?, read: () -> String) : ViewModel() {
    private val file = flow<List<LearningPath>?> { emit(parsePaths(read())) }.catch { emit(null) }.flowOn(Dispatchers.IO)
    private val person = learner?.now?.map { l -> l?.let { it.person.progress to it.downloads.filter { d -> d.audioUri != null }.mapTo(HashSet()) { d -> d.videoId } } }
        ?: flowOf(emptyList<ProgressRow>() to HashSet<String>())
    /** Null while the phone reads. */
    val state: StateFlow<PathsUi?> = combine(file, person) { paths, mine ->
        mine?.let { (rows, saved) -> rows.associateBy { it.videoId }.let { progress -> PathsUi(paths?.map { PathProgress(it, progress) }, saved) } }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
private fun pathsState(): Pair<PathsUi?, (PathProgress, Int) -> Unit> {
    val learner = LocalLearner.current
    val shell = LocalShell.current
    val assets = LocalContext.current.applicationContext.assets
    val model = viewModel { PathsModel(learner) { assets.open("paths.json").bufferedReader().use { it.readText() } } }
    val state by model.state.collectAsStateWithLifecycle()
    return state to { p: PathProgress, index: Int -> learner?.open(p.queue(index), OpenedFrom.PLAN); if (learner != null) shell.openPlayer() }
}

@Composable
fun PathsScreen() {
    val (state, play) = pathsState()
    PathsContent(state, play)
}

@Composable
fun PathScreen(id: String) {
    val (state, play) = pathsState()
    PathContent(state, id, play)
}

@Composable
private fun subjectName(subject: String) = stringResource(
    when (subject) {
        "fundamentals" -> R.string.ui2_paths_fundamentals
        "wudu" -> R.string.ui2_paths_wudu
        "prayer" -> R.string.ui2_paths_prayer
        "hadith" -> R.string.ui2_paths_hadith
        "arabic" -> R.string.ui2_paths_arabic
        else -> R.string.ui2_paths_title
    },
)

private val language @Composable get() = LocalConfiguration.current.locales[0].language

@Composable
private fun scholarName(p: LearningPath) = if (language == "ar") p.scholarAr else p.scholar

/** The button of the lesson of « Tu es ici »; grey without network when it is not in the phone. */
@Composable
private fun GoOn(p: PathProgress, saved: Set<String>, play: (PathProgress, Int) -> Unit, modifier: Modifier = Modifier) {
    val at = p.here.coerceAtLeast(0)
    PrimaryButton(
        stringResource(if (p.finished) R.string.ui2_paths_again else if (p.begun) R.string.ui2_paths_resume else R.string.ui2_paths_start),
        { play(p, at) }, modifier.testTag("go-on"), DurusIcons.PlayFilled, enabled = LocalOnline.current || p.path.lessons[at].id in saved,
    )
}

/** A lesson of 1 h 30 is not to be heard at once: the day asks a part of it. */
@Composable
private fun LongNote(p: PathProgress) {
    if (p.finished || p.path.lessons[p.here].seconds <= DayPath.WHOLE_SECONDS) return
    Text(stringResource(R.string.ui2_day_piece_enough, (DayPath.STEP_SECONDS / 60).toString()), color = Durus.colors.text2, style = Type.small)
}

@Composable
fun PathsContent(state: PathsUi?, play: (PathProgress, Int) -> Unit = { _, _ -> }) {
    val shell = LocalShell.current
    ScreenFrame(stringResource(R.string.ui2_paths_title), tab = Tab.PATHS) {
        val paths = state?.paths
        if (state == null) part("loading") { LoadingState() }
        else if (paths == null) part("broken") { EmptyState(DurusIcons.Retry, stringResource(R.string.ui2_error)) }
        else {
            // The one used last: where the person is, one touch away.
            val last = paths.current()
            if (last != null) part("here") {
                Column(Modifier.padding(top = Space.m).fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(stringResource(R.string.ui2_paths_here), color = Durus.colors.text2, style = Type.kicker)
                    Text(subjectName(last.path.subject) + " · " + stringResource(R.string.ui2_paths_lesson, (last.here + 1).toString()), style = Type.section)
                    GoOn(last, state.saved, play)
                    LongNote(last)
                }
            }
            part("all") { SectionTitle(stringResource(R.string.ui2_paths_all)) }
            paths.forEach { p ->
                part("p:${p.path.id}", "path") {
                    Row(
                        Modifier.padding(bottom = Space.m).fillMaxWidth().clip(Radius.card).background(Durus.colors.surface)
                            .clickable(role = Role.Button) { shell.open(Route.Path(p.path.id)) }.testTag("path-${p.path.id}").padding(Space.m),
                        horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GoldBook(p.fraction, 52.dp, 68.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(subjectName(p.path.subject), style = Type.section)
                            ArabicText(p.path.titleAr)
                            Text(sameOrder(scholarName(p.path)), color = Durus.colors.text2, style = Type.small)
                            Text(stringResource(R.string.ui2_paths_count, p.done.toString(), p.total.toString()), color = Durus.colors.text2, style = Type.kicker)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PathContent(state: PathsUi?, id: String, play: (PathProgress, Int) -> Unit = { _, _ -> }) {
    val p = state?.paths?.firstOrNull { it.path.id == id }
    val messages = LocalMessages.current
    val locked = stringResource(R.string.ui2_paths_locked_word)
    ScreenFrame(p?.let { subjectName(it.path.subject) } ?: stringResource(R.string.ui2_paths_title)) {
        if (p == null) part("loading") { if (state == null) LoadingState() else EmptyState(DurusIcons.Retry, stringResource(R.string.ui2_error)) }
        else {
            part("book") {
                Column(Modifier.fillMaxWidth().padding(top = Space.m), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    val count = stringResource(R.string.ui2_paths_count, p.done.toString(), p.total.toString())
                    GoldBook(p.fraction, 112.dp, 148.dp, Modifier.semantics { contentDescription = count })
                    ArabicTitle(p.path.titleAr)
                    p.path.titleFr?.takeIf { language == "fr" }?.let { Text(it, style = Type.kicker, textAlign = TextAlign.Center) }
                    Text(sameOrder(scholarName(p.path)), color = Durus.colors.text2, style = Type.small, textAlign = TextAlign.Center)
                    Text(if (p.finished) stringResource(R.string.ui2_paths_finished) + " · " + count else count, style = Type.section, textAlign = TextAlign.Center)
                }
            }
            part("go") {
                Column(Modifier.padding(top = Space.m, bottom = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    GoOn(p, state.saved, play)
                    LongNote(p)
                }
            }
            p.path.lessons.forEachIndexed { i, lesson ->
                part("l:${lesson.id}", "step") {
                    val step = p.states[i]
                    Step(i, p.total, lesson.title, lesson.seconds, step) { if (step == PathStepState.LOCKED) messages.show(locked) else play(p, i) }
                }
            }
        }
    }
}

@Composable
private fun ArabicTitle(text: String) =
    Text(text, Modifier.fillMaxWidth(), style = Type.arabic(18, androidx.compose.ui.text.font.FontWeight.Bold), textAlign = TextAlign.Center)

/** One lesson on the line of the path: heard (gold), « Tu es ici », or locked. */
@Composable
private fun Step(index: Int, total: Int, title: String, seconds: Int, state: PathStepState, onClick: () -> Unit) {
    val c = Durus.colors
    val here = state == PathStepState.HERE
    val words = stringResource(when (state) { PathStepState.DONE -> R.string.ui2_step_done; PathStepState.HERE -> R.string.ui2_step_now; PathStepState.LOCKED -> R.string.ui2_paths_locked })
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(Radius.card).then(if (here) Modifier.background(c.surface) else Modifier)
            .clickable(role = Role.Button, onClick = onClick).testTag("step-$index").semantics { stateDescription = words }.padding(horizontal = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Box(Modifier.width(36.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
                val x = size.width / 2
                if (index > 0) drawLine(if (state == PathStepState.DONE) c.amber else c.line, Offset(x, 0f), Offset(x, size.height / 2), 3.dp.toPx())
                if (index < total - 1) drawLine(if (state == PathStepState.DONE) c.amber else c.line, Offset(x, size.height / 2), Offset(x, size.height), 3.dp.toPx())
            }
            Box(
                Modifier.size(36.dp).background(if (state == PathStepState.DONE) c.amber else c.background, Radius.pill)
                    .border(2.dp, if (state == PathStepState.LOCKED) c.line else c.amber, Radius.pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    when (state) { PathStepState.DONE -> DurusIcons.Check; PathStepState.HERE -> DurusIcons.PlayFilled; PathStepState.LOCKED -> DurusIcons.Lock },
                    null, Modifier.size(18.dp), tint = when (state) { PathStepState.DONE -> c.onAmber; PathStepState.HERE -> c.text; PathStepState.LOCKED -> c.text2 },
                )
            }
        }
        Column(Modifier.weight(1f).heightIn(min = 72.dp).padding(vertical = Space.m), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val number = stringResource(R.string.ui2_paths_lesson, (index + 1).toString())
            Text(
                if (here) stringResource(R.string.ui2_paths_here) + " · " + number else number,
                color = if (here) c.amberText else c.text2, style = Type.kicker,
            )
            ArabicText(title, color = if (state == PathStepState.LOCKED) c.text2 else c.text, maxLines = 3)
            Text(durationText(seconds.toLong()), color = c.text2, style = Type.tiny)
        }
    }
}

/** A closed book that fills with gold from the bottom: all gold when every lesson is heard. */
@Composable
private fun GoldBook(fraction: Float, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val c = Durus.colors
    Canvas(modifier.size(width, height)) {
        val corner = CornerRadius(size.width * 0.1f)
        val cover = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
        drawPath(cover, c.surface2)
        clipPath(cover) {
            if (fraction > 0f) {
                // Never less than a visible edge once a lesson is heard.
                val top = size.height * (1f - fraction.coerceIn(0.05f, 1f))
                drawRect(Brush.verticalGradient(listOf(lerp(c.amber, androidx.compose.ui.graphics.Color.White, 0.35f), c.amber), startY = top, endY = size.height), Offset(0f, top), Size(size.width, size.height - top))
            }
            val spine = size.width * 0.16f
            drawRect(c.text.copy(alpha = 0.10f), Offset.Zero, Size(spine, size.height))
            val inset = size.width * 0.1f
            drawRoundRect(
                c.text.copy(alpha = 0.25f), Offset(spine + inset, inset), Size(size.width - spine - 2 * inset, size.height - 2 * inset),
                CornerRadius(corner.x / 2), style = Stroke(1.5.dp.toPx()),
            )
        }
        drawPath(cover, if (fraction >= 1f) c.amber else c.line, style = Stroke(2.dp.toPx()))
    }
}
