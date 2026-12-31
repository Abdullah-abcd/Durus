package com.durus.app.ui2

import android.app.Application
import android.content.ComponentName
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import com.durus.app.ui2.design.InkTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The new screens on the JVM: real layout, real touches, real drawing, without a phone. Language, size and text size per test. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class Ui2Test {
    @get:Rule val compose = createEmptyComposeRule()
    protected var scenario: ActivityScenario<ComponentActivity>? = null
    /** A picture in the phone: no network here. */
    protected val picture: String by lazy {
        val b = Bitmap.createBitmap(480, 360, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(b).drawRect(0f, 0f, 480f, 360f, Paint().apply { shader = LinearGradient(0f, 0f, 480f, 360f, 0xFF3A5A78.toInt(), 0xFFB98A5A.toInt(), Shader.TileMode.CLAMP) })
        File(ApplicationProvider.getApplicationContext<Application>().cacheDir, "picture.png").also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.toURI().toString()
    }

    @Before fun prepare() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // An empty activity, for the tests only: the app itself does not declare it.
        shadowOf(app.packageManager).addOrUpdateActivity(ActivityInfo().apply { name = ComponentActivity::class.java.name; packageName = app.packageName; theme = com.durus.app.R.style.Theme_Durus; exported = true })
        Coil.setImageLoader(ImageLoader.Builder(app).dispatcher(Dispatchers.Main.immediate).crossfade(false).build())
    }
    @After fun close() { scenario?.close(); Coil.reset() }

    protected fun show(language: String = "fr", width: Int = 360, height: Int = 740, fontScale: Float = 1f, dark: Boolean = false, reduced: Boolean = false, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("$language-w${width}dp-h${height}dp-xhdpi")
        RuntimeEnvironment.setFontScale(fontScale)
        val s = ActivityScenario.launch<ComponentActivity>(android.content.Intent().setComponent(ComponentName(ApplicationProvider.getApplicationContext<Application>(), ComponentActivity::class.java)))
        scenario = s
        put = { a -> a.enableEdgeToEdge(); a.setContent { InkTheme(dark, reduced, content) } }
        s.onActivity { put(it) }
        compose.waitForIdle()
    }
    private var put: (ComponentActivity) -> Unit = {}

    protected fun onActivity(action: (ComponentActivity) -> Unit) { scenario!!.onActivity(action); compose.waitForIdle() }
    protected fun back() = onActivity { it.onBackPressedDispatcher.onBackPressed() }
    /** Android closes the app behind, and the person comes back. */
    protected fun killAndReturn() { scenario!!.recreate(); onActivity { put(it) } }

    /** Every button of the screen: at least 48 dp both ways, and a name for TalkBack. */
    protected fun checkTouchTargets() {
        val min = 48 * RuntimeEnvironment.getApplication().resources.displayMetrics.density - 1
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("no button found", nodes.isNotEmpty())
        val bad = nodes.filter { it.boundsInRoot.width > 0 && it.boundsInRoot.height > 0 }.mapNotNull { n ->
            val name = n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString().orEmpty() + n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty() +
                n.config.getOrNull(SemanticsActions.OnClick)?.label.orEmpty()
            when { n.size.width < min || n.size.height < min -> "$name ${n.size}"; name.isBlank() -> "no name ${n.boundsInRoot}"; else -> null }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** Words cut without « … » anywhere on the screen. */
    protected fun checkNoCutText() {
        val all = SemanticsMatcher("text") { it.config.contains(SemanticsActions.GetTextLayoutResult) }
        val cut = compose.onAllNodes(all, useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { n ->
            val out = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
            n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out)
            out.firstOrNull()?.takeIf { t -> !t.isLineEllipsized(t.lineCount - 1) && (t.getLineBottom(t.lineCount - 1) > t.size.height + 2 || (0 until t.lineCount).any { t.getLineRight(it) - t.getLineLeft(it) > t.size.width + 2 }) }?.let { it.layoutInput.text.text + " " + it.size }
        }
        assertTrue(cut.joinToString("\n"), cut.isEmpty())
    }
}
