package com.dreamedge.usewhatyouhave.presentation.components

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Motion

/**
 * Honours the system "Remove animations" accessibility setting. Every animated token in
 * the app multiplies its duration by this, so turning the setting on genuinely stops
 * motion rather than merely shortening it.
 */
@Composable
fun animationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

/** Duration in millis, collapsed to 0 when the user has asked for no animations. */
@Composable
fun motionDuration(millis: Int): Int = if (animationsEnabled()) millis else 0

/**
 * Press feedback: scale to 0.97 while held. Applied to every card and button so the whole
 * app reacts the same way to a touch.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = Motion.PRESS_SCALE,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val enabled = animationsEnabled()
    val target = if (pressed && enabled) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = Motion.springy(),
        label = "pressScale",
    )
    this.scale(scale)
}

/** Hides purely decorative content from TalkBack instead of announcing it. */
fun Modifier.decorative(): Modifier = this.clearAndSetSemantics { }
