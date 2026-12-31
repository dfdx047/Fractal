// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.nativeinterface

object NativeSaveState {
    const val NUM_SLOTS = 5
    const val UNDO_SLOT = -1

    const val RESULT_OK = 0
    const val RESULT_NOT_RUNNING = -1
    const val RESULT_INVALID_SLOT = -2
    const val RESULT_FILE_NOT_FOUND = -3
    const val RESULT_CORRUPT = -4
    const val RESULT_TITLE_MISMATCH = -5
    const val RESULT_RPX_MISMATCH = -6

    data class SlotInfo(
        val slot: Int,
        val exists: Boolean,
        val timestampUnix: Long,
        val fileSizeBytes: Long,
        val rpxHash: Long,
        val thumbnailPng: ByteArray?,
    )

    @JvmStatic
    external fun saveState(slot: Int, thumbPng: ByteArray?): Int

    @JvmStatic
    external fun loadState(slot: Int): Int

    @JvmStatic
    external fun deleteState(titleId: Long, slot: Int): Boolean

    @JvmStatic
    external fun hasUndoState(titleId: Long): Boolean

    @JvmStatic
    external fun getLastOperationMs(): Long

    @JvmStatic
    external fun getSlotMeta(titleId: Long, slot: Int): LongArray?

    @JvmStatic
    external fun getSlotThumbnail(titleId: Long, slot: Int): ByteArray?

    fun readSlotInfo(titleId: Long, slot: Int): SlotInfo {
        val meta = runCatching { getSlotMeta(titleId, slot) }.getOrNull()
        val exists = meta != null && meta.size >= 4 && meta[0] != 0L
        val thumb = if (exists) runCatching { getSlotThumbnail(titleId, slot) }.getOrNull() else null
        return SlotInfo(
            slot = slot,
            exists = exists,
            timestampUnix = if (exists) meta[1] else 0L,
            fileSizeBytes = if (exists) meta[2] else 0L,
            rpxHash = if (exists) meta[3] else 0L,
            thumbnailPng = thumb,
        )
    }

    fun readAllSlots(titleId: Long): List<SlotInfo> =
        (0 until NUM_SLOTS).map { readSlotInfo(titleId, it) }
}
