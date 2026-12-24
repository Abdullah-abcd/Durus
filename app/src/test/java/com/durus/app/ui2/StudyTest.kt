package com.durus.app.ui2

import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.request.ErrorResult
import coil.request.SuccessResult
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.ShellState
import com.durus.app.ui2.nav.rememberShellState
import com.durus.app.ui2.screen.ScreenOf
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before

/** The screens behind Explorer in the real shell, on [StudyWorld]. */
@OptIn(ExperimentalRoborazziApi::class)
abstract class StudyTest : Ui2Test() {
    private val dir = File(ApplicationProvider.getApplicationContext<android.app.Application>().filesDir, "study").also { it.mkdirs() }
    protected var world = StudyWorld(dir)
    protected var online by mutableStateOf(true)
    protected lateinit var shell: ShellState
    protected var shorts: com.durus.app.ui2.screen.ShortsSource = com.durus.app.ui2.screen.ShortsSource.None
    protected var quran: com.durus.app.ui2.screen.QuranSource = com.durus.app.ui2.screen.QuranSource.None
    /** Addresses given to the browser. */
    protected val opened = java.util.concurrent.CopyOnWriteArrayList<String>()
    private val browser = object : androidx.compose.ui.platform.UriHandler { override fun openUri(uri: String) { opened += uri } }

    protected fun newWorld(proofs: Boolean = true, empty: Boolean = false, compilations: com.durus.app.data.Compilations = com.durus.app.data.Compilations.None) {
        world.scope.cancel(); world = StudyWorld(dir, proofs, empty, "marks-$proofs-$empty-${compilations !== com.durus.app.data.Compilations.None}", compilations)
    }

    /** The lessons that show the scholar have a picture; the others his name, as when there is no network. */
    @Before fun pictures() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val drawn = BitmapDrawable(context.resources, android.graphics.BitmapFactory.decodeFile(java.net.URI(picture).path))
        Coil.setImageLoader(ImageLoader.Builder(context).dispatcher(Dispatchers.Main.immediate).crossfade(false).components {
            add(coil.intercept.Interceptor { chain ->
                val id = chain.request.data.toString().substringAfter("/vi/").substringBefore('/')
                if (id.startsWith("v") || id.startsWith("x")) SuccessResult(drawn, chain.request, coil.decode.DataSource.MEMORY) else ErrorResult(null, chain.request, java.io.IOException("offline"))
            })
        }.build())
    }

    @After fun end() { world.scope.cancel() }

    protected fun open(route: Route = Route.Explore, language: String = "fr", w: Int = 360, h: Int = 740, font: Float = 1f, dark: Boolean = false) {
        show(language, w, h, font, dark) {
            shell = rememberShellState()
            // Only the first time: after Android has closed the app, the page comes back by itself.
            var here by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) { if (!here) { here = true; shell.open(Route.Explore); if (route != Route.Explore) shell.open(route) } }
            CompositionLocalProvider(LocalStudy provides world.study, com.durus.app.ui2.screen.LocalShorts provides shorts, com.durus.app.ui2.screen.LocalQuran provides quran, androidx.compose.ui.platform.LocalUriHandler provides browser) { Shell(shell, online, null, player = {}) { ScreenOf(it) } }
        }
    }

    protected fun waitFor(text: String, substring: Boolean = false) {
        try { compose.waitUntil(10_000) { compose.onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty() } } catch (e: androidx.compose.ui.test.ComposeTimeoutException) { shoot("failed-" + text.filter { it.isLetterOrDigit() }); throw AssertionError("« $text » never came. ${world.errors.map { it.kind + ": " + it.message }}", e) }
        compose.waitForIdle()
    }
    protected fun waitUntil(what: () -> Boolean) { compose.waitUntil(10_000) { what() }; compose.waitForIdle() }

    protected val vertical = hasScrollToNodeAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    protected fun swipe() { compose.onNode(vertical).performTouchInput { swipeUp(bottom * 0.9f, bottom * 0.2f, 1_000) }; compose.waitForIdle() }
    protected fun scrollTo(text: String, substring: Boolean = false) { compose.onNode(vertical).performScrollToNode(hasText(text, substring)); compose.waitForIdle() }
    protected fun shoot(name: String) { compose.waitForIdle(); captureScreenRoboImage("build/outputs/roborazzi/t26-$name.png") }
    /** A picture, the size of what is touched, and no word cut; then the same lower down, [pages] times. */
    protected fun look(name: String, pages: Int = 1) {
        shoot(name); checkTouchTargets(); checkNoCutText()
        for (i in 2..pages) { swipe(); shoot("$name-$i"); checkTouchTargets(); checkNoCutText() }
        assertEquals(emptyList<String>(), world.errors.map { "${it.kind}: ${it.message}" })
    }
}
