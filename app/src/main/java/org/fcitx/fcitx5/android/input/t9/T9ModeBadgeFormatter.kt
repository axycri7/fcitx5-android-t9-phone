/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

/**
 * Formats active T9 mode/scheme labels into compact, user-friendly status dock badges.
 */
object T9ModeBadgeFormatter {
    fun format(rawModeLabel: String): String {
        val trimmed = rawModeLabel.trim()
        if (trimmed.isEmpty()) return "T9"
        val unwrapped = trimmed
            .substringAfter("(", trimmed)
            .removeSuffix(")")
            .trim()
            .ifEmpty { trimmed }
        return when (unwrapped) {
            "拼音", "Pinyin", "拼音九键", "拼音九鍵" -> "拼"
            "笔画", "笔画九键", "Stroke" -> "笔"
            "筆畫", "筆畫九鍵" -> "筆"
            "注音", "注音九键", "注音九鍵", "Zhuyin" -> "注"
            "En", "EN", "abc", "Abc", "ABC", "123" -> unwrapped
            else -> if (unwrapped.length <= 4) unwrapped else unwrapped.take(4)
        }
    }
}
