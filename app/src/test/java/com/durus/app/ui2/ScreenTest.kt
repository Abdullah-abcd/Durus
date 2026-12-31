package com.durus.app.ui2

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.map.Mapper
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.Shell
import com.durus.app.ui2.nav.ShellState
import com.durus.app.ui2.nav.rememberShellState
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import java.net.URI
import kotlinx.coroutines.Dispatchers
import org.junit.Before

/** A real screen inside the real frame, drawn in app/build/outputs/roborazzi. */
@OptIn(ExperimentalRoborazziApi::class)
abstract class ScreenTest : Ui2Test() {
    protected lateinit var shell: ShellState

    /** No network here: every address gives the same landscape. */
    @Before fun pictures() {
        val file = File(URI(picture))
        Coil.setImageLoader(
            ImageLoader.Builder(ApplicationProvider.getApplicationContext<Application>()).dispatcher(Dispatchers.Main.immediate).crossfade(false)
                .components { add(Mapper<String, File> { _, _ -> file }) }.build(),
        )
    }

    /** [route]: opened above the tab, as a finger would. */
    @Composable protected fun InShell(route: Route? = null, online: Boolean = true, mini: MiniUi? = null, player: @Composable () -> Unit = {}, screen: @Composable (Route) -> Unit) {
        val state = rememberShellState()
        shell = state
        LaunchedEffect(Unit) { if (route != null && state.current != route) state.open(route) }
        Shell(state, online, mini, player = player, screen = screen)
    }

    protected fun shoot(name: String) { compose.waitForIdle(); captureScreenRoboImage("build/outputs/roborazzi/e1-$name.png") }

    protected fun swipe(slow: Boolean = false) {
        compose.onNode(hasScrollToNodeAction()).performTouchInput { swipeUp(bottom * 0.9f, bottom * 0.2f, if (slow) 1_000 else 300) }
        compose.waitForIdle()
    }

    /** Pictures of the top, then of what comes below; nothing cut, every button big enough. */
    protected fun look(name: String, pages: Int = 2) {
        shoot(name); checkTouchTargets(); checkNoCutText()
        for (i in 2..pages) { swipe(slow = true); shoot("$name-$i"); checkTouchTargets(); checkNoCutText() }
    }
}
