/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.View.GONE
import android.view.View.VISIBLE
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.PaintCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import org.fcitx.fcitx5.android.data.RecentlyUsed
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.picker.PickerData
import org.fcitx.fcitx5.android.input.t9.T9EmojiPanelState
import org.fcitx.fcitx5.android.input.t9.T9UiTokens
import org.fcitx.fcitx5.android.utils.alpha
import splitties.dimensions.dp

internal class T9EmojiPanel(
    private val context: Context,
    private val theme: Theme,
    private val onCommitEmoji: (String) -> Unit,
    private val onCycleToPunctuation: () -> Unit,
    private val onVisibilityChanged: () -> Unit
) {
    private val prefs = AppPrefs.getInstance()
    private val candidatesPrefs = prefs.candidates
    private val recentlyUsed = RecentlyUsed("emoji", 36)
    private val state = T9EmojiPanelState()
    private var categoriesLoaded = false

    private val cardRadiusDp = candidatesPrefs.t9CardCornerRadius.getValue().toFloat()
    private val itemRadiusPx = context.dp(candidatesPrefs.t9ItemCornerRadius.getValue()).toFloat()
    private val cardPadH = context.dp(candidatesPrefs.t9CardHorizontalPadding.getValue())
    private val cardPadV = context.dp(candidatesPrefs.t9CardVerticalPadding.getValue())
    private val rowGap = context.dp(candidatesPrefs.t9RowVerticalGap.getValue())

    private var navBarBottomInset = 0
    private val locationInWindow = intArrayOf(0, 0)

    private val categoryViews = mutableListOf<TextView>()
    private val categoryUnderlines = mutableListOf<View>()
    private val gridCells = mutableListOf<TextView>()

    private val pageIndicatorView = TextView(context).apply {
        gravity = Gravity.CENTER
        includeFontPadding = false
        maxLines = 1
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
        setTextColor(theme.candidateCommentColor)
        setPadding(context.dp(3), 0, context.dp(1), 0)
    }

    private val categoryBar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private val divider = View(context).apply {
        setBackgroundColor(T9UiTokens.dividerColor(theme))
    }

    private val gridContainer = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    private val root = object : LinearLayout(context) {
        override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
            val compat = WindowInsetsCompat.toWindowInsetsCompat(insets)
            val bottom = maxOf(
                compat.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom,
                compat.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures()).bottom
            )
            if (navBarBottomInset != bottom) {
                navBarBottomInset = bottom
                (layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                    if (params.bottomMargin != bottom) {
                        params.bottomMargin = bottom
                        layoutParams = params
                    }
                }
            }
            return insets
        }
    }.apply {
        visibility = GONE
        orientation = LinearLayout.VERTICAL
        isClickable = true
        isFocusable = false
        isFocusableInTouchMode = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        setPadding(cardPadH, cardPadV, cardPadH, cardPadV)
        background = T9UiTokens.makeDockedBarBackground(
            context = context,
            theme = theme,
            cornerRadiusDp = cardRadiusDp
        )
        clipToOutline = true
        outlineProvider = ViewOutlineProvider.BACKGROUND
        elevation = context.dp(4).toFloat()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            defaultFocusHighlightEnabled = false
        }

        addView(
            categoryBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        addView(
            divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(1).coerceAtLeast(1)
            ).apply {
                topMargin = rowGap
                bottomMargin = rowGap
            }
        )
        addView(
            gridContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    init {
        buildGridRows()
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (isVisible) {
                onVisibilityChanged()
            }
        }
    }

    val isVisible: Boolean
        get() = root.visibility == VISIBLE

    fun visibleTopPx(): Int? {
        if (!isVisible || root.height <= 0) return null
        root.getLocationInWindow(locationInWindow)
        return locationInWindow[1]
    }

    fun attachTo(parent: FrameLayout) {
        detach()
        parent.addView(
            root,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            ).apply {
                bottomMargin = navBarBottomInset
            }
        )
        ViewCompat.requestApplyInsets(root)
    }

    fun detach() {
        (root.parent as? ViewGroup)?.removeView(root)
    }

    fun show() {
        ensureCategoriesLoaded()
        state.open(state.categories)
        refreshRecentCategory()
        render()
        if (root.visibility != VISIBLE) {
            root.visibility = VISIBLE
            ViewCompat.requestApplyInsets(root)
            onVisibilityChanged()
        }
    }

    fun dismiss() {
        if (root.visibility != GONE) {
            root.visibility = GONE
            onVisibilityChanged()
        }
    }

    fun handleKeyDown(keyCode: Int, repeatCount: Int): Boolean {
        if (!isVisible) return false
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (state.moveLeft()) render()
                true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (state.moveRight()) render()
                true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (state.moveUp()) render()
                true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (state.moveDown()) render()
                true
            }
            KeyEvent.KEYCODE_POUND -> {
                if (state.nextPage()) render()
                true
            }
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_SPACE -> {
                if (repeatCount == 0) {
                    if (state.focus == T9EmojiPanelState.Focus.CATEGORY) {
                        if (state.moveDown()) render()
                    } else {
                        state.highlightedEmoji?.let(::commitEmoji)
                    }
                }
                true
            }
            KeyEvent.KEYCODE_STAR -> {
                if (repeatCount == 0) {
                    dismiss()
                    onCycleToPunctuation()
                }
                true
            }
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_DEL,
            KeyEvent.KEYCODE_FORWARD_DEL -> {
                if (repeatCount == 0) {
                    dismiss()
                }
                true
            }
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
                if (repeatCount == 0) {
                    val categoryIndex = keyCode - KeyEvent.KEYCODE_0
                    if (state.selectCategory(categoryIndex)) render()
                }
                true
            }
            else -> false
        }
    }

    private fun commitEmoji(emoji: String) {
        recentlyUsed.insert(emoji)
        onCommitEmoji(emoji)
        refreshRecentCategory()
        render()
    }

    private fun refreshRecentCategory() {
        val recent = filterRenderable(recentlyUsed.items)
        state.updateRecentItems(recent)
    }

    private fun ensureCategoriesLoaded() {
        if (categoriesLoaded) return
        val recent = filterRenderable(recentlyUsed.items)
        val list = buildList {
            add(T9EmojiPanelState.CategoryData(PickerData.RecentlyUsedCategory.label, recent))
            PickerData.Emoji.forEach { (category, emojis) ->
                val filtered = filterRenderable(emojis.asList())
                if (filtered.isNotEmpty()) {
                    add(T9EmojiPanelState.CategoryData(category.label, filtered))
                }
            }
        }
        state.open(list)
        buildCategoryTabs(list)
        categoriesLoaded = true
    }

    private fun filterRenderable(items: List<String>): List<String> {
        if (!prefs.symbols.hideUnsupportedEmojis.getValue()) return items
        val paint = Paint().apply {
            textSize = context.dp(18).toFloat()
        }
        return items.filter { PaintCompat.hasGlyph(paint, it) }
    }

    private fun buildCategoryTabs(categories: List<T9EmojiPanelState.CategoryData>) {
        categoryBar.removeAllViews()
        categoryViews.clear()
        categoryUnderlines.clear()
        categories.forEachIndexed { index, category ->
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setOnClickListener {
                    if (state.selectCategory(index)) render()
                }
            }
            val labelView = TextView(context).apply {
                text = category.label
                gravity = Gravity.CENTER
                includeFontPadding = false
                maxLines = 1
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setPadding(context.dp(1), context.dp(2), context.dp(1), context.dp(2))
            }
            val underline = View(context).apply {
                setBackgroundColor(T9UiTokens.activeReadingUnderlineColor(theme))
            }
            container.addView(
                labelView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            container.addView(
                underline,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    context.dp(2).coerceAtLeast(2)
                )
            )
            categoryViews += labelView
            categoryUnderlines += underline
            categoryBar.addView(
                container,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
        categoryBar.addView(
            pageIndicatorView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun buildGridRows() {
        gridContainer.removeAllViews()
        gridCells.clear()
        val cellHeight = context.dp(30)
        repeat(T9EmojiPanelState.ROWS) { row ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            repeat(T9EmojiPanelState.COLUMNS) { col ->
                val cellIndex = row * T9EmojiPanelState.COLUMNS + col
                val cell = TextView(context).apply {
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    maxLines = 1
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
                    setTextColor(theme.keyTextColor)
                    setOnClickListener {
                        state.currentPageItems.getOrNull(cellIndex)?.let(::commitEmoji)
                    }
                }
                gridCells += cell
                rowLayout.addView(
                    cell,
                    LinearLayout.LayoutParams(0, cellHeight, 1f)
                )
            }
            gridContainer.addView(
                rowLayout,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (row > 0) topMargin = rowGap
                }
            )
        }
    }

    private fun render() {
        val activeCategory = state.categoryIndex
        val categoryFocused = state.focus == T9EmojiPanelState.Focus.CATEGORY
        categoryViews.forEachIndexed { index, view ->
            val selected = index == activeCategory
            val hasItems = state.categories.getOrNull(index)?.items?.isNotEmpty() == true
            val color = when {
                selected && categoryFocused -> theme.genericActiveForegroundColor
                selected -> theme.candidateTextColor
                !hasItems -> theme.candidateCommentColor.alpha(0.35f)
                else -> theme.candidateCommentColor
            }
            view.setTextColor(color)
            (view.parent as? View)?.background = if (selected && categoryFocused) {
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = itemRadiusPx
                    setColor(theme.genericActiveBackgroundColor)
                }
            } else {
                null
            }
            categoryUnderlines.getOrNull(index)?.visibility =
                if (selected && !categoryFocused) View.VISIBLE else View.INVISIBLE
        }

        pageIndicatorView.text = "${state.pageIndex + 1}/${state.pageCount}"

        val pageItems = state.currentPageItems
        val gridFocused = state.focus == T9EmojiPanelState.Focus.GRID
        val highlighted = state.gridIndex
        gridCells.forEachIndexed { index, cell ->
            val emoji = pageItems.getOrNull(index)
            if (emoji == null) {
                cell.text = ""
                cell.background = null
                cell.isClickable = false
            } else {
                cell.text = emoji
                cell.isClickable = true
                val active = gridFocused && index == highlighted
                cell.background = if (active) {
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = itemRadiusPx
                        setColor(theme.genericActiveBackgroundColor)
                    }
                } else {
                    null
                }
            }
        }
    }
}
