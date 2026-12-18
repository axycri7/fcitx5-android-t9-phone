/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

import org.junit.Assert.assertEquals
import org.junit.Test

class T9ModeBadgeFormatterTest {
    @Test
    fun formatsChineseSchemesToSingleGlyphBadges() {
        assertEquals("拼", T9ModeBadgeFormatter.format("拼音"))
        assertEquals("笔", T9ModeBadgeFormatter.format("笔画"))
        assertEquals("筆", T9ModeBadgeFormatter.format("筆畫"))
        assertEquals("注", T9ModeBadgeFormatter.format("注音"))
        assertEquals("拼", T9ModeBadgeFormatter.format("中州韵 (拼音)"))
    }

    @Test
    fun preservesEnglishCaseAndNumberModeLabels() {
        assertEquals("En", T9ModeBadgeFormatter.format("En"))
        assertEquals("abc", T9ModeBadgeFormatter.format("abc"))
        assertEquals("Abc", T9ModeBadgeFormatter.format("Abc"))
        assertEquals("ABC", T9ModeBadgeFormatter.format("ABC"))
        assertEquals("123", T9ModeBadgeFormatter.format("123"))
    }

    @Test
    fun handlesBlankAndLongLabelsGracefully() {
        assertEquals("T9", T9ModeBadgeFormatter.format(""))
        assertEquals("T9", T9ModeBadgeFormatter.format("   "))
        assertEquals("Cust", T9ModeBadgeFormatter.format("CustomLongName"))
    }
}
