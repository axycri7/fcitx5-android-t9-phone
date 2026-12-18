/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

import org.fcitx.fcitx5.android.R
import org.junit.Assert.assertEquals
import org.junit.Test

class T9StatusIconMapperTest {
    @Test
    fun mapsChineseSchemesToDistinctIcons() {
        assertEquals(
            R.drawable.ic_status_t9_pinyin,
            T9StatusIconMapper.iconRes(T9InputMode.CHINESE, ChineseT9Scheme.PINYIN, "拼")
        )
        assertEquals(
            R.drawable.ic_status_t9_stroke,
            T9StatusIconMapper.iconRes(T9InputMode.CHINESE, ChineseT9Scheme.STROKE, "笔")
        )
        assertEquals(
            R.drawable.ic_status_t9_zhuyin,
            T9StatusIconMapper.iconRes(T9InputMode.CHINESE, ChineseT9Scheme.ZHUYIN, "注")
        )
    }

    @Test
    fun mapsEnglishCaseAndNumberModes() {
        assertEquals(
            R.drawable.ic_status_t9_en_lower,
            T9StatusIconMapper.iconRes(T9InputMode.ENGLISH, ChineseT9Scheme.PINYIN, "abc")
        )
        assertEquals(
            R.drawable.ic_status_t9_en_lower,
            T9StatusIconMapper.iconRes(T9InputMode.ENGLISH, ChineseT9Scheme.PINYIN, "En")
        )
        assertEquals(
            R.drawable.ic_status_t9_en_cap,
            T9StatusIconMapper.iconRes(T9InputMode.ENGLISH, ChineseT9Scheme.PINYIN, "Abc")
        )
        assertEquals(
            R.drawable.ic_status_t9_en_upper,
            T9StatusIconMapper.iconRes(T9InputMode.ENGLISH, ChineseT9Scheme.PINYIN, "ABC")
        )
        assertEquals(
            R.drawable.ic_status_t9_number,
            T9StatusIconMapper.iconRes(T9InputMode.NUMBER, ChineseT9Scheme.PINYIN, "123")
        )
    }
}
