package com.yjorimhdok.pephan.components.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController

/**
 * Returns a callback that clears text-field focus and hides the soft keyboard.
 */
@Composable
fun rememberDismissKeyboard(): () -> Unit {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
}

/**
 * Dismisses the soft keyboard and clears text-field focus when tapping on empty space
 * (unconsumed taps). Buttons, text fields, switches, and scroll gestures continue normally.
 */
@Composable
fun Modifier.dismissKeyboardOnTap(): Modifier {
    val dismiss = rememberDismissKeyboard()
    return this.pointerInput(dismiss) {
        detectTapGestures(
            onTap = { dismiss() },
        )
    }
}

/**
 * Consumes taps without ripple so empty-area clicks inside a Dialog or Sheet card
 * do not dismiss the scrim, while automatically hiding the soft keyboard.
 */
@Composable
fun Modifier.consumeAndDismissKeyboard(): Modifier {
    val dismiss = rememberDismissKeyboard()
    return this.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = dismiss,
    )
}
