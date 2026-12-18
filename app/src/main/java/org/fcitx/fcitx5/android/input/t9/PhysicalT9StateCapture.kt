/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

internal class PhysicalT9StateCapture(
    private val source: Source
) {
    data class Source(
        val mode: () -> PhysicalT9KeyHandler.Mode,
        val chineseScheme: () -> ChineseT9Scheme,
        val isSmartEnglishActive: () -> Boolean,
        val chineseComposing: () -> Boolean,
        val compositionKeyCount: () -> Int,
        val hasPendingPunctuation: () -> Boolean,
        val hasChinesePredictionCandidates: () -> Boolean,
        val hasSmartEnglishDigits: () -> Boolean,
        val hasSmartEnglishCandidates: () -> Boolean,
        val hasMultiTapPendingChar: () -> Boolean,
        val hasTopReadingCandidates: () -> Boolean,
        val hasBottomCandidateRow: () -> Boolean,
        val candidateFocus: () -> PhysicalT9KeyHandler.CandidateFocus,
        val idleLongZeroVoiceEnabled: () -> Boolean = { false },
        val heldPastLongPressDelay: (PhysicalT9KeyHandler.KeyInput) -> Boolean
    )

    fun capture(input: PhysicalT9KeyHandler.KeyInput): PhysicalT9KeyFlow.State {
        val mode = source.mode()
        val hasPendingPunctuation = source.hasPendingPunctuation()
        val heldPastLongPressDelay = source.heldPastLongPressDelay(input)
        val isChinese = mode == PhysicalT9KeyHandler.Mode.CHINESE
        val isEnglish = mode == PhysicalT9KeyHandler.Mode.ENGLISH
        val smartEnglish = isEnglish && source.isSmartEnglishActive()
        val ownsCandidateSurface = isChinese || smartEnglish || hasPendingPunctuation
        return PhysicalT9KeyFlow.State(
            mode = mode,
            isSmartEnglishActive = smartEnglish,
            chineseComposing = isChinese && source.chineseComposing(),
            compositionKeyCount = if (isChinese) source.compositionKeyCount() else 0,
            hasPendingPunctuation = hasPendingPunctuation,
            hasChinesePredictionCandidates = isChinese && source.hasChinesePredictionCandidates(),
            hasSmartEnglishDigits = smartEnglish && source.hasSmartEnglishDigits(),
            hasSmartEnglishCandidates = smartEnglish && source.hasSmartEnglishCandidates(),
            hasMultiTapPendingChar = isEnglish && source.hasMultiTapPendingChar(),
            hasTopReadingCandidates = isChinese && source.hasTopReadingCandidates(),
            hasBottomCandidateRow = ownsCandidateSurface && source.hasBottomCandidateRow(),
            candidateFocus = if (ownsCandidateSurface) {
                source.candidateFocus()
            } else {
                PhysicalT9KeyHandler.CandidateFocus.BOTTOM
            },
            heldPastLongPressDelay = heldPastLongPressDelay,
            chineseScheme = if (isChinese) source.chineseScheme() else ChineseT9Scheme.PINYIN,
            idleLongZeroVoiceEnabled = (isChinese || isEnglish) && source.idleLongZeroVoiceEnabled()
        )
    }
}
