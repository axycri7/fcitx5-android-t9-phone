/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

import android.view.KeyEvent
import org.fcitx.fcitx5.android.input.t9.PhysicalT9KeyFlow.Command
import org.fcitx.fcitx5.android.input.t9.PhysicalT9KeyFlow.Decision
import org.fcitx.fcitx5.android.input.t9.PhysicalT9KeyFlow.State

internal class PhysicalT9PendingPunctuationKeyFlow(
    private val session: PhysicalT9KeyFlowSession
) {
    fun handle(
        input: PhysicalT9KeyHandler.KeyInput,
        state: State
    ): Decision? {
        if (input.action == KeyEvent.ACTION_DOWN &&
            !PhysicalT9KeyPolicy.isPendingPunctuationControlKey(input.keyCode) &&
            input.keyCode != KeyEvent.KEYCODE_SPACE
        ) {
            // Non-control keys commit the visible punctuation preview, then keep normal delivery.
            return Decision(
                handled = false,
                commands = listOf(Command.CommitPendingPunctuation)
            )
        }
        val digit = PhysicalT9KeyPolicy.t9Digit(input.keyCode)
        return when {
            input.keyCode == KeyEvent.KEYCODE_POUND -> handlePound(input, state)
            input.keyCode == KeyEvent.KEYCODE_STAR -> handleStar(input, state)
            digit != null -> handleDigit(input, state, digit)
            PhysicalT9KeyPolicy.isDeleteKey(input.keyCode) -> handleDelete(input)
            PhysicalT9KeyPolicy.focusKey(input.keyCode) != null ||
                input.keyCode == KeyEvent.KEYCODE_SPACE ->
                PhysicalT9SelectionMode.handle(
                    input = input,
                    state = state,
                    surface = PhysicalT9SelectionMode.Surface.PENDING_PUNCTUATION
                )
            else -> null
        }
    }

    private fun handleDelete(input: PhysicalT9KeyHandler.KeyInput): Decision? = when (input.action) {
        KeyEvent.ACTION_DOWN -> Decision(
            handled = true,
            commands = listOf(Command.CancelPendingPunctuation),
            consumedKeyUp = input.keyCode
        )
        KeyEvent.ACTION_UP -> Decision(handled = true)
        else -> null
    }

    private fun handlePound(
        input: PhysicalT9KeyHandler.KeyInput,
        state: State
    ): Decision? = when (input.action) {
        KeyEvent.ACTION_DOWN -> {
            if (input.repeatCount == 0) {
                session.poundLongPressTriggered = false
                Decision(handled = true)
            } else if (!session.poundLongPressTriggered && state.heldPastLongPressDelay) {
                session.poundLongPressTriggered = true
                Decision(
                    handled = true,
                    commands = listOf(
                        Command.CommitPendingPunctuation,
                        Command.SwitchToNextMode
                    )
                )
            } else {
                Decision(handled = true)
            }
        }
        KeyEvent.ACTION_UP -> {
            if (session.poundLongPressTriggered) {
                session.poundLongPressTriggered = false
                Decision(handled = true)
            } else {
                Decision(
                    handled = true,
                    commands = listOf(Command.CommitPendingPunctuation)
                )
            }
        }
        else -> null
    }

    private fun handleStar(
        input: PhysicalT9KeyHandler.KeyInput,
        state: State
    ): Decision? = when (input.action) {
        KeyEvent.ACTION_DOWN -> {
            if (input.repeatCount == 0) {
                session.setDigitLongPressFlag(input.keyCode, false)
                Decision(handled = true)
            } else if (!session.isDigitLongPressFlagSet(input.keyCode) && state.heldPastLongPressDelay) {
                session.setDigitLongPressFlag(input.keyCode, true)
                Decision(
                    handled = true,
                    commands = when (state.mode) {
                        PhysicalT9KeyHandler.Mode.NUMBER -> listOf(
                            Command.CancelPendingPunctuation,
                            Command.ShowNumberOperatorHintPanel
                        )
                        PhysicalT9KeyHandler.Mode.ENGLISH -> listOf(
                            Command.CancelPendingPunctuation,
                            Command.CommitLiteralStar,
                            Command.FlushEnglishLearningWord
                        )
                        PhysicalT9KeyHandler.Mode.CHINESE -> listOf(
                            Command.CancelPendingPunctuation,
                            Command.CommitLiteralStar
                        )
                    }
                )
            } else {
                Decision(handled = true)
            }
        }
        KeyEvent.ACTION_UP -> {
            val wasLongPress = session.isDigitLongPressFlagSet(input.keyCode)
            session.setDigitLongPressFlag(input.keyCode, false)
            Decision(
                handled = true,
                commands = if (wasLongPress) {
                    emptyList()
                } else {
                    listOf(Command.TogglePendingPunctuationSet)
                }
            )
        }
        else -> null
    }

    private fun handleDigit(
        input: PhysicalT9KeyHandler.KeyInput,
        state: State,
        digit: Int
    ): Decision? = when (input.action) {
        KeyEvent.ACTION_DOWN -> {
            if (input.repeatCount == 0) {
                session.setDigitLongPressFlag(input.keyCode, false)
                Decision(handled = true)
            } else if (
                !session.isDigitLongPressFlagSet(input.keyCode) &&
                state.heldPastLongPressDelay
            ) {
                session.setDigitLongPressFlag(input.keyCode, true)
                val shortcutCommand = if (
                    state.mode == PhysicalT9KeyHandler.Mode.ENGLISH && digit in 1..9
                ) {
                    Command.CommitPendingPunctuationShortcut(input.keyCode)
                } else {
                    Command.CommitPendingPunctuationShortcutOrText(
                        keyCode = input.keyCode,
                        text = digit.toString()
                    )
                }
                Decision(
                    handled = true,
                    commands = listOf(shortcutCommand)
                )
            } else {
                Decision(handled = true)
            }
        }
        KeyEvent.ACTION_UP -> {
            val wasLongPress = session.isDigitLongPressFlagSet(input.keyCode)
            session.setDigitLongPressFlag(input.keyCode, false)
            Decision(
                handled = true,
                commands = when {
                    wasLongPress -> emptyList()
                    digit == 0 -> listOf(Command.CommitPendingPunctuation)
                    state.mode == PhysicalT9KeyHandler.Mode.ENGLISH && digit == 1 -> emptyList()
                    state.mode == PhysicalT9KeyHandler.Mode.ENGLISH && state.isSmartEnglishActive ->
                        listOf(
                            Command.CommitPendingPunctuation,
                            Command.AppendSmartEnglishDigit(digit)
                        )
                    state.mode == PhysicalT9KeyHandler.Mode.ENGLISH -> listOf(
                        Command.CommitPendingPunctuation,
                        Command.HandleMultiTapKey(input.keyCode)
                    )
                    else -> listOf(
                        Command.CommitPendingPunctuation,
                        Command.CommitText(digit.toString())
                    )
                }
            )
        }
        else -> null
    }
}
