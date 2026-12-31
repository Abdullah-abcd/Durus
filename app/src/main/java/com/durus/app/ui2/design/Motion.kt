package com.durus.app.ui2.design

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/** Short movements (docs/refonte/EXPERIENCE.md §9). Every one has its quiet version for « Réduire les animations ». */
object Motion {
    val enter = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val leave = CubicBezierEasing(0.3f, 0f, 1f, 1f)
    const val PRESS = 90
    const val ENTER = 280
    const val LEAVE = 200
    /** The thumbnail that becomes the player. */
    const val HERO = 320
    const val REDUCED = 120

    /** The point of the day that fills. */
    fun <T> soft() = spring<T>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)

    fun screenIn(reduced: Boolean): EnterTransition =
        if (reduced) fadeIn(tween(REDUCED)) else fadeIn(tween(ENTER, easing = enter)) + slideInVertically(tween(ENTER, easing = enter)) { it / 60 }
    fun screenOut(reduced: Boolean): ExitTransition = fadeOut(tween(if (reduced) REDUCED else PRESS))
    fun layerIn(reduced: Boolean): EnterTransition =
        if (reduced) fadeIn(tween(REDUCED)) else slideInVertically(tween(HERO, easing = enter)) { it }
    fun layerOut(reduced: Boolean): ExitTransition =
        if (reduced) fadeOut(tween(REDUCED)) else slideOutVertically(tween(LEAVE, easing = leave)) { it }
}

/** Under the finger: 97 % of its size. */
fun Modifier.pressScale(source: InteractionSource): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val reduced = Durus.reducedMotion
    val scale by animateFloatAsState(if (pressed && !reduced) 0.97f else 1f, tween(Motion.PRESS, easing = LinearEasing), label = "press")
    graphicsLayer { scaleX = scale; scaleY = scale }
}
