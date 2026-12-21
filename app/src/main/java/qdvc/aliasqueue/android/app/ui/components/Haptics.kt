package qdvc.aliasqueue.android.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Short tactile confirmations for the actions that change what the app is
 * showing, or commit something (spec A9/B14, as in QDVC Checklists).
 *
 * Routed through [View.performHapticFeedback] rather than the Vibrator: it
 * honours the system's own touch-feedback setting, so a person who has turned
 * haptics off is not overridden; it needs no `VIBRATE` permission; and it does
 * nothing quietly on a device with no vibrator.
 *
 * Where each sensation is used in this app:
 *
 * | Event                                                      | Sensation |
 * | ---------------------------------------------------------- | --------- |
 * | Tapping an enabled bar slot or toolbar back arrow          | tap       |
 * | Tapping an alias (opens "Mark as used"), Copy, Show large  | tap       |
 * | A menu item or button that opens a dialog or a screen      | tap       |
 * | A settings stepper or choice                               | tap       |
 * | Marking used, adding aliases, saving a record, importing   | confirm   |
 * | Deleting, or Undo of a mark (work thrown away)             | reject    |
 * | Disabled controls; opening a menu; cancelling a dialog     | (silent)  |
 *
 * Get one with [rememberHaptics]. Call it at the interaction site, never in the
 * ViewModel: the same ViewModel action can also be reached by an Undo or a
 * restore, and only the user's own touch should buzz.
 */
class Haptics(private val view: View) {

    // Roughly, the platform maps these to three intensities:
    //   CONTEXT_CLICK / CLOCK_TICK -> a faint tick
    //   VIRTUAL_KEY / KEYBOARD_TAP -> a normal click, as used for button presses
    //   LONG_PRESS                 -> a heavy click
    // If a sensation below needs more or less weight, move it a rung. Taps must
    // not use CONTEXT_CLICK: it is the platform's faintest effect, and the app
    // then reads as having broken haptics (Cursed Knowledge).

    /** A tap that navigates, opens something, or toggles a state. */
    fun tap() = perform(HapticFeedbackConstants.VIRTUAL_KEY)

    /** One notch of a continuous gesture. Faintest, because it repeats. */
    fun step() = perform(HapticFeedbackConstants.CLOCK_TICK)

    /** A change going through: a confirmation accepted. */
    fun confirm() = perform(
        // CONFIRM is API 30+; the minSdk-26 fallback is the heavy click.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
    )

    /** Work being thrown away: a deletion, or an Undo. */
    fun reject() = perform(
        // REJECT is API 30+; the minSdk-26 fallback is the heavy click.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
    )

    private fun perform(constant: Int) {
        // Deliberately without FLAG_IGNORE_GLOBAL_SETTING: if haptics are off,
        // they stay off.
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
