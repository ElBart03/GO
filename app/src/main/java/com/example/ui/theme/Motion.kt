package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Matches CSS --ios-ease: cubic-bezier(0.32, 0.72, 0, 1)
 */
val IosEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * Matches CSS overshoot spring: cubic-bezier(0.34, 1.56, 0.64, 1)
 */
val IosSpringEase = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

fun <T> iosTween(durationMillis: Int = 340): TweenSpec<T> =
    tween(durationMillis = durationMillis, easing = IosEase)

fun <T> iosSpring(
    dampingRatio: Float = 0.85f,
    stiffness: Float = 480f
): SpringSpec<T> = spring(dampingRatio = dampingRatio, stiffness = stiffness)

/**
 * Subtle iPhone-like tactile spring scale on press down without interfering with
 * clickable/combinedClickable gestures (uses awaitPointerEventScope pass-through).
 */
@Composable
fun Modifier.iosPressScale(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "iosPressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val anyPressed = event.changes.any { it.pressed }
                    if (isPressed != anyPressed) {
                        isPressed = anyPressed
                    }
                }
            }
        }
}
