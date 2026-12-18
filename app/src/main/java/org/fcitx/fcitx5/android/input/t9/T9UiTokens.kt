/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import org.fcitx.fcitx5.android.data.theme.Theme

/**
 * Shared visual tokens for T9-native candidate cards and auxiliary overlays.
 */
object T9UiTokens {
    const val CARD_CORNER_RADIUS_DP = 10f
    const val DOCKED_CARD_CORNER_RADIUS_DP = 12f
    const val CHIP_CORNER_RADIUS_DP = 6f
    const val CANDIDATE_ITEM_SPACING_DP = 6
    const val ITEM_HORIZONTAL_PADDING_DP = 4
    const val CARD_PADDING_HORIZONTAL_DP = 6
    const val CARD_PADDING_VERTICAL_DP = 4
    const val SECTION_VERTICAL_GAP_DP = 3
    const val PINYIN_TO_HANZI_GAP_DP = 5

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun dp(context: Context, value: Float): Float =
        value * context.resources.displayMetrics.density

    fun borderColor(theme: Theme): Int {
        val base = theme.dividerColor
        val alpha = Color.alpha(base)
        return if (alpha < 0x80) {
            withAlpha(base, alpha.coerceAtLeast(0x24))
        } else {
            withAlpha(base, 0x38)
        }
    }

    fun dividerColor(theme: Theme): Int {
        val base = theme.dividerColor
        val alpha = Color.alpha(base)
        return if (alpha < 0x80) {
            withAlpha(base, alpha.coerceAtLeast(0x1f))
        } else {
            withAlpha(base, 0x28)
        }
    }

    fun focusedStripColor(theme: Theme): Int =
        withAlpha(theme.genericActiveBackgroundColor, 0x1A)

    fun activeReadingUnderlineColor(theme: Theme): Int =
        withAlpha(theme.genericActiveBackgroundColor, 0xD9)

    fun makeCardBackground(
        context: Context,
        theme: Theme,
        docked: Boolean
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(
            context,
            if (docked) DOCKED_CARD_CORNER_RADIUS_DP else CARD_CORNER_RADIUS_DP
        )
        setColor(theme.keyboardColor)
        setStroke(dp(context, 1).coerceAtLeast(1), borderColor(theme))
    }

    fun makeDockedBarBackground(
        context: Context,
        theme: Theme
    ): GradientDrawable {
        val topRadius = dp(context, DOCKED_CARD_CORNER_RADIUS_DP)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(
                topRadius, topRadius,
                topRadius, topRadius,
                0f, 0f,
                0f, 0f
            )
            setColor(theme.keyboardColor)
            setStroke(dp(context, 1).coerceAtLeast(1), borderColor(theme))
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
}
