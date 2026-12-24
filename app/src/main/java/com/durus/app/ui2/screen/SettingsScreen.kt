package com.durus.app.ui2.screen

import com.durus.app.ui2.data.updateNow
import com.durus.app.ui2.data.LocalUpdates
import androidx.compose.foundation.layout.Arrangement
import com.durus.app.ui2.component.PrimaryButton
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.material3.LinearProgressIndicator
import com.durus.app.ui2.data.UpdateUi
import com.durus.core.cards.SessionRules
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.durus.app.BuildConfig
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.data.repo.SettingsRepository.ThemeMode
import com.durus.app.ui2.LocalLeaveUi2
import com.durus.app.ui2.component.LocalMessages
import com.durus.app.ui2.component.SecondaryButton
import com.durus.app.ui2.component.SectionTitle
import com.durus.app.ui2.component.Segments
import com.durus.app.ui2.component.SettingLine
import com.durus.app.ui2.component.SwitchLine
import com.durus.app.ui2.component.appLocale
import com.durus.app.ui2.component.hijriText
import com.durus.app.ui2.component.sameOrder
import com.durus.app.ui2.data.Choices
import com.durus.app.ui2.data.Copies
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.LocalLearner
import com.durus.app.ui2.data.Moment
import com.durus.app.ui2.data.TextChoice
import com.durus.app.ui2.data.Ui2Graph
import com.durus.app.ui2.data.appLanguages
import com.durus.app.ui2.data.changeLanguage
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part
import com.durus.core.hijri.HijriCalendar
import com.durus.core.hijri.HijriDate
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What became of the copy asked last, said once. */
enum class CopyResult { SAVED, RESTORED, FAILED }

@Immutable
data class SettingsUi(
    val language: String = "fr", val theme: ThemeMode = ThemeMode.SYSTEM, val text: TextChoice = TextChoice.NORMAL,
    val reminder: Boolean = false, val moment: Moment = Moment.EVENING,
    /** Asked, but Android shows nothing from Durus. */
    val blocked: Boolean = false,
    val hijri: HijriDate? = null, val shift: Int = 0, val working: Boolean = false,
    /** « Mots nouveaux par jour ». */
    val newPerDay: Int = SessionRules().newPerDay, val update: UpdateUi? = null,
)

fun settingsUi(c: Choices, theme: ThemeMode, today: LocalDate, working: Boolean) =
    SettingsUi(theme = theme, text = c.text, reminder = c.reminder, moment = c.moment, hijri = HijriCalendar(c.hijri).of(today), shift = shownShift(c, today), working = working)

class SettingsActions(
    val language: (String) -> Unit = {}, val theme: (ThemeMode) -> Unit = {}, val text: (TextChoice) -> Unit = {}, val reminder: (Boolean) -> Unit = {}, val moment: (Moment) -> Unit = {},
    val unblock: () -> Unit = {}, val shift: (Int) -> Unit = {}, val save: () -> Unit = {}, val restore: () -> Unit = {}, val subjects: () -> Unit = {}, val leave: () -> Unit = {},
    val newPerDay: (Int) -> Unit = {}, val install: () -> Unit = {},
)

class SettingsModel(private val learner: Learner, private val copies: Copies, theme: Flow<ThemeMode>) : ViewModel() {
    private val working = MutableStateFlow(false)
    val result = MutableStateFlow<CopyResult?>(null)
    /** Null for the moment of reading: the screen never shows a choice that is not the person's. */
    val state: StateFlow<SettingsUi?> = combine(learner.store.choices, theme, working, learner.store.newPerDay) { c, t, w, n -> settingsUi(c, t, learner.today(), w).copy(newPerDay = n) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [com.durus.app.ui2.Ui2Root] sets the clock from what is written here. */
    fun reminder(on: Boolean) = learner.change { it.copy(reminder = on) }
    fun moment(m: Moment) = learner.change { it.copy(moment = m) }
    fun shift(offset: Int) { val shift = HijriCalendar.shift(learner.today(), offset); learner.change { it.copy(hijri = shift) } }
    fun newPerDay(count: Int) = learner.act("new_per_day") { learner.store.setNewPerDay(count) }
    fun save(to: Uri) = copy(CopyResult.SAVED) { copies.save(to, System.currentTimeMillis()) }
    fun restore(from: Uri) = copy(CopyResult.RESTORED) { copies.restore(from) }

    private fun copy(good: CopyResult, work: suspend () -> Boolean) {
        if (!working.compareAndSet(false, true)) return
        // Goes on when the screen is left: half a copy is of no use.
        AppGraph.io.launch { try { result.value = if (work()) good else CopyResult.FAILED } finally { working.value = false } }
    }
}

@Composable
fun SettingsScreen() {
    val leave = LocalLeaveUi2.current
    val learner = LocalLearner.current ?: return SettingsContent(SettingsUi(), SettingsActions(leave = leave))
    val context = LocalContext.current
    val activity = LocalActivity.current
    val messages = LocalMessages.current
    val shell = LocalShell.current
    val model = viewModel { SettingsModel(learner, Copies(AppGraph.app, Ui2Graph.userDb, AppGraph.settingsStore), AppGraph.settings.settings.map { it.theme }) }
    val state by model.state.collectAsStateWithLifecycle()
    val updates = LocalUpdates.current; val update = updateNow()
    val result by model.result.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) { allowed = NotificationManagerCompat.from(context).areNotificationsEnabled(); onPauseOrDispose { } }
    val saved = stringResource(R.string.ui2_set_saved); val restored = stringResource(R.string.ui2_set_restored); val failed = stringResource(R.string.ui2_error)
    LaunchedEffect(result) {
        when (result) { CopyResult.SAVED -> messages.show(saved); CopyResult.RESTORED -> messages.show(restored); CopyResult.FAILED -> messages.show(failed); null -> return@LaunchedEffect }
        model.result.value = null
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { yes -> allowed = yes; model.reminder(true) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { it?.let(model::save) }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(model::restore) }
    // A phone without any app for files refuses by an exception.
    fun files(open: () -> Unit) = try { open() } catch (_: ActivityNotFoundException) { messages.show(failed) }
    val language = appLocale().language
    SettingsContent(
        state?.copy(language = language, blocked = !allowed, update = update), SettingsActions(
            language = { if (it != language) changeLanguage(activity, it) },
            theme = { t -> AppGraph.io.launch { AppGraph.settings.setTheme(t) } },
            text = { t -> learner.change { it.copy(text = t) } },
            reminder = { on ->
                if (on && Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                else model.reminder(on)
            },
            moment = model::moment, unblock = { openNotifications(context) }, shift = model::shift,
            save = { files { save.launch("durus-${learner.today()}.zip") } }, restore = { files { restore.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) } },
            subjects = { shell.open(Route.Welcome) }, newPerDay = model::newPerDay, install = { updates?.install() }, leave = leave,
        ),
    )
}

private fun openNotifications(context: Context) {
    try { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) } catch (_: ActivityNotFoundException) { }
}

/** [state] null: still reading. */
@Composable
fun SettingsContent(state: SettingsUi?, actions: SettingsActions = SettingsActions()) = ScreenFrame(stringResource(R.string.ui2_settings)) {
    if (state == null) return@ScreenFrame
    state.update?.let { u -> part("update") { Update(u, actions.install) } }
    part("language") { SectionTitle(stringResource(R.string.ui2_set_language)); Segments(appLanguages, state.language, actions.language) }
    part("theme") {
        SectionTitle(stringResource(R.string.ui2_set_theme))
        Segments(listOf(ThemeMode.SYSTEM to stringResource(R.string.ui2_set_auto), ThemeMode.LIGHT to stringResource(R.string.ui2_set_light), ThemeMode.DARK to stringResource(R.string.ui2_set_dark)), state.theme, actions.theme)
    }
    part("text") {
        SectionTitle(stringResource(R.string.ui2_set_text))
        Segments(listOf(TextChoice.NORMAL to stringResource(R.string.ui2_set_text_normal), TextChoice.LARGE to stringResource(R.string.ui2_set_text_large), TextChoice.HUGE to stringResource(R.string.ui2_set_text_huge)), state.text, actions.text)
    }
    part("day") {
        SectionTitle(stringResource(R.string.ui2_set_day))
        Card {
            SwitchLine(DurusIcons.Bell, stringResource(R.string.ui2_set_reminder), state.reminder, actions.reminder, if (state.reminder) stringResource(R.string.ui2_set_reminder_on, clock(state.moment)) else stringResource(R.string.ui2_set_reminder_off))
            AnimatedVisibility(state.reminder) {
                Column(Modifier.padding(bottom = Space.m)) {
                    Segments(listOf(Moment.MORNING to stringResource(R.string.ui2_set_morning), Moment.NOON to stringResource(R.string.ui2_set_noon), Moment.EVENING to stringResource(R.string.ui2_set_evening)), state.moment, actions.moment)
                    if (state.blocked) Touch(actions.unblock) { SettingLine(DurusIcons.Settings, stringResource(R.string.ui2_set_blocked), text = stringResource(R.string.ui2_set_unblock)) { Go() } }
                }
            }
        }
    }
    part("words") {
        SectionTitle(stringResource(R.string.ui2_set_new_words))
        Segments(SessionRules.NEW_PER_DAY_CHOICES.map { it to it.toString() }, state.newPerDay, actions.newPerDay)
    }
    part("hijri") {
        SectionTitle(stringResource(R.string.ui2_day_hijri))
        state.hijri?.let { Text(sameOrder(hijriText(it)), Modifier.padding(bottom = Space.s), color = Durus.colors.text2, style = Type.small) }
        HijriChoice(state.shift, actions.shift)
    }
    part("taste") { SectionTitle(stringResource(R.string.ui2_set_taste)); Card { Touch(actions.subjects) { SettingLine(DurusIcons.Star, stringResource(R.string.ui2_welcome_again)) { Go() } } } }
    part("copy") {
        SectionTitle(stringResource(R.string.ui2_set_copy))
        Card {
            val turning: @Composable () -> Unit = { if (state.working) CircularProgressIndicator(Modifier.size(20.dp), color = Durus.colors.text2, strokeWidth = 2.dp) }
            Touch(actions.save, !state.working) { SettingLine(DurusIcons.Up, stringResource(R.string.ui2_set_save), text = stringResource(R.string.ui2_set_save_text), trailing = turning) }
            Touch(actions.restore, !state.working) { SettingLine(DurusIcons.Download, stringResource(R.string.ui2_set_restore), text = stringResource(R.string.ui2_set_restore_text)) }
        }
    }
    part("app") {
        SectionTitle(stringResource(R.string.ui2_set_app))
        Card { SettingLine(DurusIcons.Lock, stringResource(R.string.ui2_set_private), text = stringResource(R.string.ui2_set_version, BuildConfig.VERSION_NAME)) }
        SecondaryButton(stringResource(R.string.ui2_leave), actions.leave, Modifier.padding(top = Space.l), DurusIcons.Leave)
    }
}

/** The first thing of the page when there is one. The words of the old interface: they were already translated. */
@Composable
private fun Update(u: UpdateUi, onInstall: () -> Unit) = Column(
    Modifier.padding(top = Space.l).fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(Space.l).semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Space.m),
) {
    Text(stringResource(R.string.update_available, u.version), style = Type.strong)
    val p = u.progress
    if (p == null) {
        u.problem?.let { Text(stringResource(if (it == UpdateUi.Problem.NOT_ALLOWED) R.string.allow_install else R.string.update_failed), color = Durus.colors.text2, style = Type.small) }
        PrimaryButton(stringResource(R.string.update_install), onInstall, icon = DurusIcons.Download)
    } else {
        if (p < 0f) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Durus.colors.text, trackColor = Durus.colors.line)
        else LinearProgressIndicator({ p.coerceIn(0f, 1f) }, Modifier.fillMaxWidth(), color = Durus.colors.text, trackColor = Durus.colors.line)
        Text(stringResource(if (p >= 1f) R.string.update_restart_notice else R.string.update_downloading), color = Durus.colors.text2, style = Type.small)
    }
}

private fun clock(m: Moment) = String.format(Locale.ROOT, "%d:%02d", m.hour, m.minute)

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().background(Durus.colors.surface, Radius.card).padding(horizontal = Space.l, vertical = Space.xs), content = content)

@Composable
private fun Touch(onClick: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit) =
    Column(Modifier.clip(Radius.button).clickable(enabled = enabled, role = Role.Button, onClick = onClick)) { content() }

@Composable
private fun Go() = Icon(DurusIcons.Right, null, Modifier.size(18.dp), tint = Durus.colors.text2)
