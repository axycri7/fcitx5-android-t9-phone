/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

import android.view.KeyEvent

internal class PhysicalT9NumberKeyFlow(
    private val session: PhysicalT9KeyFlowSession
) {
    fun handle(
        input: PhysicalT9KeyHandler.KeyInput,
        state: PhysicalT9KeyFlow.State
    ): PhysicalT9KeyFlow.Decision? {
        val digit = PhysicalT9KeyPolicy.t9Digit(input.keyCode)
        return when {
            input.keyCode == KeyEvent.KEYCODE_POUND -> handleNumberPound(input, state)
            digit != null -> handleNumberDigit(input, state, digit)
            input.keyCode == KeyEvent.KEYCODE_STAR -> handleNumberStar(input, state)
            state.hasPendingPunctuation &&
                input.action == KeyEvent.ACTION_DOWN &&
                PhysicalT9KeyPolicy.isDeleteKey(input.keyCode) ->
                PhysicalT9KeyFlow.Decision(
                    handled = true,
                    commands = listOf(PhysicalT9KeyFlow.Command.CancelPendingPunctuation),
                    consumedKeyUp = input.keyCode
                )
            state.hasPendingPunctuation &&
                (PhysicalT9KeyPolicy.focusKey(input.keyCode) != null || input.keyCode == KeyEvent.KEYCODE_SPACE) ->
                PhysicalT9SelectionMode.handle(
                    input = input,
                    state = state,
                    surface = PhysicalT9SelectionMode.Surface.PENDING_PUNCTUATION
                )
            else -> null
        }
    }

    private fun handleNumberPound(
        input: PhysicalT9KeyHandler.KeyInput,
        state: PhysicalT9KeyFlow.State
    ): PhysicalT9KeyFlow.Decision? = when (input.action) {
        KeyEvent.ACTION_DOWN -> {
            if (input.repeatCount == 0) {
                session.poundLongPressTriggered = false
                PhysicalT9KeyFlow.Decision(handled = true)
            } else if (!session.poundLongPressTriggered && state.heldPastLongPressDelay) {
                session.poundLongPressTriggered = true
                PhysicalT9KeyFlow.Decision(
                    handled = true,
                    commands = buildList {
                        if (state.hasPendingPunctuation) {
                            add(PhysicalT9KeyFlow.Command.CommitPendingPunctuation)
                        }
                        add(PhysicalT9KeyFlow.Command.SwitchToNextMode)
                    }
                )
            } else {
                PhysicalT9KeyFlow.Decision(handled = true)
            }
        }
        KeyEvent.ACTION_UP -> {
            if (session.poundLongPressTriggered) {
                session.poundLongPressTriggered = false
                PhysicalT9KeyFlow.Decision(handled = true)
            } else {
                PhysicalT9KeyFlow.Decision(
                    handled = true,
                    commands = if (state.hasPendingPunctuation) {
                        listOf(PhysicalT9KeyFlow.Command.CommitPendingPunctuation)
                    } else {
                        listOf(PhysicalT9KeyFlow.Command.CommitEnglishPendingOrReturn)
                    }
                )
            }
        }
        else -> null
    }

    private fun handleNumberDigit(
        input: PhysicalT9KeyHandler.KeyInput,
        state: PhysicalT9KeyFlow.State,
        digit: Int
    ): PhysicalT9KeyFlow.Decision? = when (input.action) {
        KeyEvent.ACTION_DOWN -> {
            if (input.repeatCount == 0) {
                session.setDigitLongPressFlag(input.keyCode, false)
                PhysicalT9KeyFlow.Decision(handled = true)
            } else if (!session.isDigitLongPressFlagSet(input.keyCode) && state.heldPastLongPressDelay) {
                session.setDigitLongPressFlag(input.keyCode, true)
                PhysicalT9KeyFlow.Decision(
                    handled = true,
                    commands = if (state.hasPendingPunctuation) {
                        listOf(
                            PhysicalT9KeyFlow.Command.CommitPendingPunctuationShortcutOrText(
                                keyCode = input.keyCode,
                                text = digit.toString()
                            )
                        )
                    } else {
                        listOf(
                            PhysicalT9KeyFlow.Command.CommitNumberOperatorForKey(
                                keyCode = input.keyCode,
                                fallbackDigit = digit
                            )
                        )
                    }
                )
            } else {
                PhysicalT9KeyFlow.Decision(handled = true)
            }
        }
        KeyEvent.ACTION_UP -> {
            val wasLongPress = session.isDigitLongPressFlagSet(input.keyCode)
            session.setDigitLongPressFlag(input.keyCode, false)
            PhysicalT9KeyFlow.Decision(
                handled = true,
                commands = when {
                    wasLongPress -> emptyList()
                    state.hasPendingPunctuation && digit == 0 -> listOf(
                        PhysicalT9KeyFlow.Command.CommitPendingPunctuation
                    )
                    state.hasPendingPunctuation -> listOf(
                        PhysicalT9KeyFlow.Command.CommitPendingPunctuation,
                        PhysicalT9KeyFlow.Command.CommitText(digit.toString())
                    )
                    else -> listOf(PhysicalT9KeyFlow.Command.CommitText(digit.toString()))
                }
            )
        }
        else -> null
    }

    private fun handleNumberStar(
        input: PhysicalT9KeyHandler.KeyInput,
        state: PhysicalT9KeyFlow.State
    ): PhysicalT9KeyFlow.Decision? = when (input.action) {
        KeyEvent.ACTION_DOWN -> {
            if (input.repeatCount == 0) {
                session.setDigitLongPressFlag(input.keyCode, false)
                PhysicalT9KeyFlow.Decision(handled = true)
            } else if (!session.isDigitLongPressFlagSet(input.keyCode) && state.heldPastLongPressDelay) {
                session.setDigitLongPressFlag(input.keyCode, true)
                PhysicalT9KeyFlow.Decision(
                    handled = true,
                    commands = buildList {
                        if (state.hasPendingPunctuation) {
                            add(PhysicalT9KeyFlow.Command.CancelPendingPunctuation)
                        }
                        add(PhysicalT9KeyFlow.Command.ShowNumberOperatorHintPanel)
                    }
                )
            } else {
                PhysicalT9KeyFlow.Decision(handled = true)
            }
        }
        KeyEvent.ACTION_UP -> {
            val wasLongPress = session.isDigitLongPressFlagSet(input.keyCode)
            session.setDigitLongPressFlag(input.keyCode, false)
            PhysicalT9KeyFlow.Decision(
                handled = true,
                commands = when {
                    wasLongPress -> emptyList()
                    state.hasPendingPunctuation -> listOf(
                        PhysicalT9KeyFlow.Command.TogglePendingPunctuationSet
                    )
                    else -> listOf(PhysicalT9KeyFlow.Command.ShowEnglishPunctuationCandidates)
                }
            )
        }
        else -> null
    }
}
