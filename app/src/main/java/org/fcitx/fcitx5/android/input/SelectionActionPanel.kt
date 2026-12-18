/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2025 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.t9.T9UiTokens
import splitties.dimensions.dp
import splitties.views.dsl.constraintlayout.centerHorizontally
import splitties.views.dsl.constraintlayout.centerVertically
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.core.add

class SelectionActionPanel(
    private val context: Context,
    private val theme: Theme
) {

    private fun actionKeycap(
        label: String,
        isAccent: Boolean = false
    ): View = AutoScaleTextView(context).apply {
        gravity = Gravity.CENTER
        setPadding(context.dp(6), 0, context.dp(6), 0)
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
        InputUiFont.applyTo(this, Typeface.BOLD)
        text = label
        setTextColor(if (isAccent) theme.genericActiveForegroundColor else theme.keyTextColor)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = T9UiTokens.dp(context, T9UiTokens.CHIP_CORNER_RADIUS_DP)
            setColor(if (isAccent) theme.genericActiveBackgroundColor else theme.keyBackgroundColor)
            if (!isAccent) {
                setStroke(T9UiTokens.dp(context, 1).coerceAtLeast(1), T9UiTokens.borderColor(theme))
            }
        }
    }

    private fun spacerCell(): View = View(context)

    private fun actionRow(vararg cells: View): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        val cellW = context.dp(62)
        val cellH = context.dp(38)
        cells.forEachIndexed { index, cell ->
            addView(
                cell,
                LinearLayout.LayoutParams(cellW, cellH).apply {
                    if (index > 0) marginStart = context.dp(6)
                }
            )
        }
    }

    private val panel = LinearLayout(context).apply {
        alpha = 0f
        visibility = View.GONE
        isClickable = false
        isFocusable = false
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(context.dp(10), context.dp(10), context.dp(10), context.dp(10))
        background = T9UiTokens.makeCardBackground(context, theme, docked = false)
        clipToOutline = true
        outlineProvider = ViewOutlineProvider.BACKGROUND
        elevation = context.dp(8).toFloat()

        listOf(
            actionRow(spacerCell(), actionKeycap("↑ 复制"), spacerCell()),
            actionRow(actionKeycap("← 剪切"), actionKeycap("确认", isAccent = true), actionKeycap("→ 粘贴")),
            actionRow(spacerCell(), actionKeycap("↓ 删除"), spacerCell())
        ).forEachIndexed { index, row ->
            addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index > 0) topMargin = context.dp(6)
                }
            )
        }
    }

    fun addTo(parent: ConstraintLayout) {
        parent.add(
            panel,
            parent.lParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) {
                centerVertically()
                centerHorizontally()
            }
        )
    }

    fun show() {
        panel.animate().cancel()
        panel.visibility = View.VISIBLE
        panel.alpha = 0f
        panel.scaleX = 0.92f
        panel.scaleY = 0.92f
        panel.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(80L)
            .start()
    }

    fun hide() {
        panel.animate().cancel()
        panel.animate()
            .alpha(0f)
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(120L)
            .withEndAction {
                panel.visibility = View.GONE
            }
            .start()
    }
}
