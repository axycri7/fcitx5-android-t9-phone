/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class T9EmojiPanelStateTest {

    @Test
    fun openSkipsEmptyRecentCategoryAndStartsInFirstNonEmptyCategory() {
        val state = T9EmojiPanelState()
        state.open(sampleCategories(recentCount = 0))

        assertEquals(1, state.categoryIndex)
        assertEquals(0, state.pageIndex)
        assertEquals(0, state.gridIndex)
        assertEquals(T9EmojiPanelState.Focus.GRID, state.focus)
        assertEquals("e0", state.highlightedEmoji)
    }

    @Test
    fun openDefaultsToRecentWhenRecentItemsExist() {
        val state = T9EmojiPanelState()
        state.open(sampleCategories(recentCount = 3))

        assertEquals(0, state.categoryIndex)
        assertEquals("r0", state.highlightedEmoji)
    }

    @Test
    fun gridNavigationMoves2DAndCrossesPages() {
        val state = T9EmojiPanelState()
        state.open(sampleCategories(recentCount = 0))

        assertTrue(state.moveRight())
        assertEquals("e1", state.highlightedEmoji)

        assertTrue(state.moveDown())
        assertEquals("e7", state.highlightedEmoji)

        assertTrue(state.moveDown())
        assertEquals("e13", state.highlightedEmoji)

        // Moving down from bottom row flips to next page preserving column 1.
        assertTrue(state.moveDown())
        assertEquals(1, state.pageIndex)
        assertEquals("e19", state.highlightedEmoji)

        // Moving left from col 0 on page 1 goes back to page 0 last item.
        assertTrue(state.moveLeft())
        assertEquals("e18", state.highlightedEmoji)
        assertTrue(state.moveLeft())
        assertEquals(0, state.pageIndex)
        assertEquals("e17", state.highlightedEmoji)
    }

    @Test
    fun movingUpFromTopRowEntersCategoryBarAndSwitchesCategories() {
        val state = T9EmojiPanelState()
        state.open(sampleCategories(recentCount = 2))

        assertTrue(state.moveUp())
        assertEquals(T9EmojiPanelState.Focus.CATEGORY, state.focus)
        assertFalse(state.moveUp())

        assertTrue(state.moveRight())
        assertEquals(1, state.categoryIndex)
        assertEquals(T9EmojiPanelState.Focus.CATEGORY, state.focus)

        assertTrue(state.moveDown())
        assertEquals(T9EmojiPanelState.Focus.GRID, state.focus)
        assertEquals("e0", state.highlightedEmoji)
    }

    @Test
    fun selectCategoryAndNextPageWrapCleanly() {
        val state = T9EmojiPanelState()
        state.open(sampleCategories(recentCount = 0))

        assertFalse(state.selectCategory(0))
        assertTrue(state.selectCategory(2))
        assertEquals(2, state.categoryIndex)
        assertEquals("a0", state.highlightedEmoji)

        assertTrue(state.selectCategory(1))
        assertEquals(2, state.pageCount)
        assertTrue(state.nextPage())
        assertEquals(1, state.pageIndex)
        assertTrue(state.nextPage())
        assertEquals(0, state.pageIndex)
    }

    private fun sampleCategories(recentCount: Int): List<T9EmojiPanelState.CategoryData> = listOf(
        T9EmojiPanelState.CategoryData("⟳", List(recentCount) { "r$it" }),
        T9EmojiPanelState.CategoryData("🙂", List(24) { "e$it" }),
        T9EmojiPanelState.CategoryData("🌸", List(5) { "a$it" })
    )
}
