/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.t9

class T9EmojiPanelState {
    companion object {
        const val COLUMNS = 6
        const val ROWS = 3
        const val PAGE_SIZE = COLUMNS * ROWS
    }

    enum class Focus {
        CATEGORY,
        GRID
    }

    data class CategoryData(
        val label: String,
        val items: List<String>
    )

    var categories: List<CategoryData> = emptyList()
        private set

    var categoryIndex: Int = 0
        private set

    var pageIndex: Int = 0
        private set

    var gridIndex: Int = 0
        private set

    var focus: Focus = Focus.GRID
        private set

    val currentCategory: CategoryData?
        get() = categories.getOrNull(categoryIndex)

    val pageCount: Int
        get() {
            val size = currentCategory?.items?.size ?: 0
            if (size <= 0) return 1
            return (size + PAGE_SIZE - 1) / PAGE_SIZE
        }

    val currentPageItems: List<String>
        get() {
            val items = currentCategory?.items.orEmpty()
            if (items.isEmpty()) return emptyList()
            val start = (pageIndex.coerceIn(0, pageCount - 1)) * PAGE_SIZE
            val end = (start + PAGE_SIZE).coerceAtMost(items.size)
            return items.subList(start, end)
        }

    val highlightedEmoji: String?
        get() = currentPageItems.getOrNull(gridIndex)

    fun open(categories: List<CategoryData>) {
        this.categories = categories
        categoryIndex = if (categories.firstOrNull()?.items?.isNotEmpty() == true) {
            0
        } else {
            categories.indexOfFirst { it.items.isNotEmpty() }.coerceAtLeast(0)
        }
        pageIndex = 0
        gridIndex = 0
        focus = Focus.GRID
    }

    fun updateRecentItems(recentItems: List<String>) {
        if (categories.isEmpty()) return
        val updatedFirst = categories[0].copy(items = recentItems)
        categories = listOf(updatedFirst) + categories.drop(1)
        if (categoryIndex == 0) {
            if (updatedFirst.items.isEmpty()) {
                val fallback = categories.indexOfFirst { it.items.isNotEmpty() }
                if (fallback >= 0) {
                    categoryIndex = fallback
                    pageIndex = 0
                    gridIndex = 0
                }
            } else {
                pageIndex = pageIndex.coerceIn(0, pageCount - 1)
                gridIndex = gridIndex.coerceIn(0, currentPageItems.lastIndex.coerceAtLeast(0))
            }
        }
    }

    fun moveLeft(): Boolean {
        if (categories.isEmpty()) return false
        return when (focus) {
            Focus.CATEGORY -> {
                val prev = (categoryIndex - 1 downTo 0).firstOrNull {
                    categories[it].items.isNotEmpty()
                } ?: return false
                categoryIndex = prev
                pageIndex = 0
                gridIndex = 0
                true
            }
            Focus.GRID -> {
                val pageItems = currentPageItems
                if (pageItems.isEmpty()) return false
                if (gridIndex > 0) {
                    gridIndex -= 1
                    true
                } else if (pageIndex > 0) {
                    pageIndex -= 1
                    gridIndex = currentPageItems.lastIndex.coerceAtLeast(0)
                    true
                } else {
                    false
                }
            }
        }
    }

    fun moveRight(): Boolean {
        if (categories.isEmpty()) return false
        return when (focus) {
            Focus.CATEGORY -> {
                val next = ((categoryIndex + 1)..categories.lastIndex).firstOrNull {
                    categories[it].items.isNotEmpty()
                } ?: return false
                categoryIndex = next
                pageIndex = 0
                gridIndex = 0
                true
            }
            Focus.GRID -> {
                val pageItems = currentPageItems
                if (pageItems.isEmpty()) return false
                if (gridIndex < pageItems.lastIndex) {
                    gridIndex += 1
                    true
                } else if (pageIndex < pageCount - 1) {
                    pageIndex += 1
                    gridIndex = 0
                    true
                } else {
                    false
                }
            }
        }
    }

    fun moveUp(): Boolean {
        if (categories.isEmpty()) return false
        return when (focus) {
            Focus.CATEGORY -> false
            Focus.GRID -> {
                if (gridIndex >= COLUMNS) {
                    gridIndex -= COLUMNS
                } else {
                    focus = Focus.CATEGORY
                }
                true
            }
        }
    }

    fun moveDown(): Boolean {
        if (categories.isEmpty()) return false
        return when (focus) {
            Focus.CATEGORY -> {
                if (currentPageItems.isEmpty()) return false
                focus = Focus.GRID
                gridIndex = gridIndex.coerceIn(0, currentPageItems.lastIndex)
                true
            }
            Focus.GRID -> {
                val pageItems = currentPageItems
                if (pageItems.isEmpty()) return false
                if (gridIndex + COLUMNS < pageItems.size) {
                    gridIndex += COLUMNS
                    true
                } else if (pageIndex < pageCount - 1) {
                    val col = gridIndex % COLUMNS
                    pageIndex += 1
                    gridIndex = col.coerceAtMost(currentPageItems.lastIndex.coerceAtLeast(0))
                    true
                } else {
                    false
                }
            }
        }
    }

    fun nextPage(): Boolean {
        if (pageCount <= 1) return false
        pageIndex = (pageIndex + 1) % pageCount
        gridIndex = 0
        focus = Focus.GRID
        return true
    }

    fun selectCategory(index: Int): Boolean {
        if (index !in categories.indices || categories[index].items.isEmpty()) return false
        categoryIndex = index
        pageIndex = 0
        gridIndex = 0
        focus = Focus.GRID
        return true
    }
}
