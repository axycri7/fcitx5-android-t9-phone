/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.candidates.floating

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceEnum

enum class T9CandidateAnchorMode(override val stringRes: Int) : ManagedPreferenceEnum {
    BottomDocked(R.string.candidates_t9_anchor_bottom_docked),
    FollowCursor(R.string.candidates_t9_anchor_follow_cursor)
}
