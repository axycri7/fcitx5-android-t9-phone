/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input

import android.view.View
import androidx.annotation.Size
import kotlin.math.roundToInt

class FloatingCandidateWindowController(
    private val host: Host
) {
    interface Host {
        val visibility: Int
        val width: Int
        val height: Int
        val parentViewWidth: Int
        val parentViewHeight: Int
        var maxWidth: Int

        fun requestLayout()
        fun invalidate()
        fun setTranslation(x: Float, y: Float)
        fun setVisibilityImmediately(visibility: Int)
        fun showTouchReceiverAt(x: Int, y: Int, width: Int, height: Int)
        fun dismissTouchReceiver()
    }

    data class PositionConfig(
        val horizontalMarginPx: Int,
        val shadowOutsetPx: Int,
        val inputPanelGapPx: Int
    )

    private val anchorPosition = floatArrayOf(0f, 0f, 0f)
    private val parentSize = floatArrayOf(0f, 0f)

    private var shouldUpdatePosition = false
    private var showAfterPositioned = false
    private var showAfterPositionedContentReady = true
    private var preferAboveInputPanel = false
    private var dockAboveInputPanel = false
    private var inputPanelTop = 0
    private var bottomInsets = 0
    private var lastDockedTopPx: Int? = null

    val isWaitingForPosition: Boolean
        get() = showAfterPositioned

    val parentWidthPx: Int
        get() = parentSize[0].roundToInt()

    val dockedVisibleTopPx: Int?
        get() = if (host.visibility == View.VISIBLE && dockAboveInputPanel && !preferAboveInputPanel) {
            lastDockedTopPx
        } else {
            null
        }

    fun setPreferAboveInputPanel(preferAboveInputPanel: Boolean) {
        this.preferAboveInputPanel = preferAboveInputPanel
    }

    fun setDockAboveInputPanel(docked: Boolean) {
        if (dockAboveInputPanel == docked) return
        dockAboveInputPanel = docked
        if (!docked) lastDockedTopPx = null
        shouldUpdatePosition = true
    }

    fun setBottomInsets(bottomInsets: Int) {
        if (this.bottomInsets == bottomInsets) return
        this.bottomInsets = bottomInsets
        shouldUpdatePosition = true
    }

    fun setInputPanelTop(inputPanelTop: Int) {
        this.inputPanelTop = inputPanelTop
        shouldUpdatePosition = true
    }

    fun requestPositionUpdate() {
        shouldUpdatePosition = true
    }

    fun onPreDraw(config: PositionConfig) {
        if (shouldUpdatePosition || showAfterPositioned) {
            updatePosition(config)
        }
    }

    fun showWhenPositioned(contentReady: Boolean) {
        showAfterPositionedContentReady = contentReady
        if (!contentReady && host.visibility != View.VISIBLE) {
            showAfterPositioned = true
            shouldUpdatePosition = true
            host.setVisibilityImmediately(View.INVISIBLE)
            host.requestLayout()
            host.invalidate()
            return
        }
        if (host.visibility == View.VISIBLE) {
            shouldUpdatePosition = true
            host.requestLayout()
            host.invalidate()
            return
        }
        showAfterPositioned = true
        shouldUpdatePosition = true
        host.setVisibilityImmediately(View.INVISIBLE)
        host.requestLayout()
        host.invalidate()
    }

    fun onSurfaceHidden() {
        showAfterPositioned = false
        showAfterPositionedContentReady = true
        lastDockedTopPx = null
        host.dismissTouchReceiver()
    }

    fun onDetached() {
        host.dismissTouchReceiver()
    }

    fun updateCursorAnchor(
        @Size(4) anchor: FloatArray,
        @Size(2) parent: FloatArray,
        config: PositionConfig
    ) {
        val (horizontal, bottom, _, top) = anchor
        val (parentWidth, parentHeight) = parent
        anchorPosition[0] = horizontal
        anchorPosition[1] = bottom
        anchorPosition[2] = top
        parentSize[0] = parentWidth
        parentSize[1] = parentHeight
        updatePosition(config)
    }

    /**
     * Anchors the surface to the bottom-left corner above the navigation bar. Only for editors
     * whose CursorAnchorInfo is missing or invalid; on API 35+ the content size includes the
     * navigation bar area, so the plain bottom edge would place candidates behind it.
     */
    fun updateBottomAnchor(@Size(2) parent: FloatArray, config: PositionConfig) {
        val (parentWidth, parentHeight) = parent
        val bottom = parentHeight - bottomInsets
        anchorPosition[0] = 0f
        anchorPosition[1] = bottom
        anchorPosition[2] = bottom
        parentSize[0] = parentWidth
        parentSize[1] = parentHeight
        updatePosition(config)
    }

    fun updatePosition(config: PositionConfig) {
        // A recreated candidate view starts without an editor-reported parent size, and nothing
        // resends the cursor anchor until the editor's cursor moves. Fall back to the host's own
        // parent so a pending surface still reveals instead of staying invisible while typing.
        val parentWidth = parentSize[0].takeIf { it > 0f } ?: host.parentViewWidth.toFloat()
        val parentHeight = parentSize[1].takeIf { it > 0f } ?: host.parentViewHeight.toFloat()
        val flushBottomDock = dockAboveInputPanel && !preferAboveInputPanel
        if (parentWidth > 0) {
            val maxW = if (flushBottomDock) {
                parentWidth.toInt().coerceAtLeast(1)
            } else {
                val windowMargin = (config.horizontalMarginPx - config.shadowOutsetPx).coerceAtLeast(0)
                // The viewport is a hard bound; a preferred minimum may be wider on compact or
                // density-overridden devices, but letting it raise maxWidth makes candidate geometry
                // believe off-screen pixels are available.
                (parentWidth - 2 * windowMargin).toInt().coerceAtLeast(1)
            }
            if (host.maxWidth != maxW) {
                host.maxWidth = maxW
                host.requestLayout()
            }
        }
        if (host.visibility != View.VISIBLE && !showAfterPositioned) {
            return
        }
        if (showAfterPositioned && (host.width <= 0 || host.height <= 0)) {
            shouldUpdatePosition = true
            host.requestLayout()
            return
        }
        val positioned = parentWidth > 0 && parentHeight > 0
        val (_, bottom, top) = anchorPosition
        val width = host.width
        val height = host.height
        val selfHeight = height.toFloat()
        val translationX = when {
            !positioned -> 0f
            flushBottomDock -> 0f
            else -> (config.horizontalMarginPx - config.shadowOutsetPx).coerceAtLeast(0).toFloat()
        }
        val bottomLimit = parentHeight - bottomInsets
        val bottomSpace = bottomLimit - bottom
        val translationY = if (!positioned) {
            0f
        } else if (flushBottomDock) {
            // Flush bottom-docked bar covers the idle toolbar at the bottom of the screen.
            (bottomLimit - selfHeight).coerceAtLeast(0f)
        } else if (preferAboveInputPanel && inputPanelTop > 0) {
            // Handwriting is operated at the bottom of the screen. Its choices belong next to the
            // tray, not to a remote editor cursor that the user's hand is no longer watching.
            (inputPanelTop - config.inputPanelGapPx - selfHeight)
                .coerceIn(0f, (bottomLimit - selfHeight).coerceAtLeast(0f))
        } else if (
            bottom + selfHeight > bottomLimit &&
            top > bottomSpace
        ) {
            top - selfHeight
        } else {
            bottom
        }
        lastDockedTopPx = if (positioned && flushBottomDock) translationY.roundToInt() else null
        host.setTranslation(translationX, translationY)
        if (showAfterPositioned) {
            if (!showAfterPositionedContentReady) {
                // Product decision: the first Chinese T9 pinyin-filter frame should appear as one
                // complete bubble. Positioning may finish before the pinyin row has a trustworthy
                // width, so keep the whole candidate surface invisible until that row is ready.
                shouldUpdatePosition = true
                return
            }
            showAfterPositioned = false
            host.setVisibilityImmediately(View.VISIBLE)
        }
        host.showTouchReceiverAt(
            translationX.roundToInt(),
            translationY.roundToInt(),
            width,
            height
        )
        // Without any parent size the top-left reveal is provisional; retry on the next frame.
        shouldUpdatePosition = !positioned
    }
}
