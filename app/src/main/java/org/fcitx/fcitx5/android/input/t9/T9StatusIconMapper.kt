/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

import androidx.annotation.DrawableRes
import org.fcitx.fcitx5.android.R

/**
 * Maps the active T9 mode, Chinese scheme, and English case label to a monochrome status bar icon.
 */
object T9StatusIconMapper {
    @DrawableRes
    fun iconRes(
        mode: T9InputMode,
        chineseScheme: ChineseT9Scheme,
        modeLabel: String
    ): Int = when (mode) {
        T9InputMode.CHINESE -> when (chineseScheme) {
            ChineseT9Scheme.PINYIN -> R.drawable.ic_status_t9_pinyin
            ChineseT9Scheme.STROKE -> R.drawable.ic_status_t9_stroke
            ChineseT9Scheme.ZHUYIN -> R.drawable.ic_status_t9_zhuyin
        }
        T9InputMode.NUMBER -> R.drawable.ic_status_t9_number
        T9InputMode.ENGLISH -> when (modeLabel.trim()) {
            "ABC" -> R.drawable.ic_status_t9_en_upper
            "Abc" -> R.drawable.ic_status_t9_en_cap
            else -> R.drawable.ic_status_t9_en_lower
        }
    }
}
