// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

#pragma once

#include "Common/precompiled.h"
#include "Cafe/TitleList/TitleId.h"

#include <cstdint>
#include <string>
#include <vector>

// Guest clock continuity hooks (implemented in PPCTimer.cpp)
uint64 PPCTimer_GetTickSummary();
void PPCTimer_SetTickSummary(uint64 tick);

namespace coreinit
{
	struct SaveStateThreadMeta
	{
		uint32 threadMptr;
		uint8 hleWaitMode; // 0=normal/reenter, 1=returnToLR, 2=cancelWaitAndRestoreSp, 3=resumeWaitCond, 4=resumeFastCond
		uint8 pad[3];
		uint32 savedAux;   // saved gpr[1] for OSSleepTicks or prevLockCount for WaitCond/FastCond
	};

	struct SaveStateAlarmMeta
	{
		uint32 alarmMptr;
		uint64 nextTime;
		uint64 period;
	};

	// Freeze all PPC scheduler cores cleanly at their idle loop and acquire the scheduler lock.
	// Returns true if cores are frozen (caller MUST call SaveState_ThawCores()).
	bool SaveState_FreezeCores(uint32 timeoutMs = 1500);
	void SaveState_ThawCores();

	// Adjust suspendCounter temporarily while cores are frozen so states saved while paused
	// in the emulator menu are 100% compatible with live Quick Load (and vice versa).
	bool SaveState_IsMenuPaused();
	void SaveState_AdjustMenuPauseSuspend(sint32 delta);

	// Capture & restore activeThread table + fiber HLE metadata (called while cores are frozen).
	void SaveState_CaptureScheduler(std::vector<SaveStateThreadMeta>& outThreads);
	void SaveState_RestoreScheduler(const std::vector<SaveStateThreadMeta>& threads);

	// Capture & restore active host alarms (called while cores are frozen).
	void SaveState_CaptureAlarms(std::vector<SaveStateAlarmMeta>& outAlarms);
	void SaveState_RestoreAlarms(const std::vector<SaveStateAlarmMeta>& alarms);

	// Callable HLE resume entrypoints for WaitCond / FastCond
	uint32 SaveState_GetWaitCondResumeMPTR();
	uint32 SaveState_GetFastCondResumeMPTR();

	// Locked Cache (LC) host state per core
	struct SaveStateLockedCacheBlob
	{
		uint8 cacheMask[3][32];
		uint32 allocatedBlocks[3];
		uint32 isEnabled[3];
	};
	void SaveState_CaptureLockedCache(SaveStateLockedCacheBlob& out);
	void SaveState_RestoreLockedCache(const SaveStateLockedCacheBlob& in);
} // namespace coreinit

namespace GX2
{
	struct SaveStateCBSlot
	{
		uint32 bufferMptr;
		uint32 bufferSizeInU32s;
		uint32 currentWriteMptr;
		uint8 isDisplayList;
		uint8 pad[3];
	};

	struct SaveStateCommandBlob
	{
		SaveStateCBSlot perCore[3];
		SaveStateCBSlot mainCoreLast;
		uint8 cbBufferInternallyAllocated;
		uint8 pad[3];
	};

	void SaveState_CaptureCommandState(SaveStateCommandBlob& out);
	void SaveState_RestoreCommandState(const SaveStateCommandBlob& in);
} // namespace GX2

namespace TCL
{
	void SaveState_CaptureState(uint64& outRetireMarker, std::vector<uint32>& outPendingRingWords);
	void SaveState_RestoreState(uint64 retireMarker, const std::vector<uint32>& pendingRingWords);
} // namespace TCL

namespace SaveState
{
	constexpr int kNumSlots = 5;
	constexpr int kUndoSlot = -1;

	enum class Result : sint32
	{
		Ok = 0,
		NotRunning = -1,
		InvalidSlot = -2,
		FileNotFound = -3,
		CorruptHeader = -4,
		TitleMismatch = -5,
		RpxMismatch = -6,
		CompressionFailed = -7,
		IoError = -8,
		FreezeTimeout = -9,
		Busy = -10,
	};

	struct SlotInfo
	{
		int slot{0};
		bool exists{false};
		uint64 titleId{0};
		uint32 rpxHash{0};
		uint64 timestampUnix{0};
		uint64 fileSizeBytes{0};
		std::vector<uint8> thumbnailPng;
	};

	// Request Save / Load / Undo Load (blocks caller until serviced at clean frame/idle barrier on LatteThread).
	Result SaveToSlot(int slot, const std::vector<uint8>& thumbnailPng);
	Result LoadFromSlot(int slot); // pass kUndoSlot (-1) to Undo Load
	bool DeleteSlot(TitleId titleId, int slot);

	// Fast header-only inspection (does NOT decompress RAM).
	SlotInfo GetSlotInfo(TitleId titleId, int slot);
	bool HasUndoSlot(TitleId titleId);
	uint64 GetLastOperationMs();

	// Must be called ONLY from LatteThread at top-level ringbuffer boundary (returns true if a LoadState executed).
	bool ProcessPending();
} // namespace SaveState
