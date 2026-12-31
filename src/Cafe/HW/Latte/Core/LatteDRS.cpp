// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

#include "Cafe/HW/Latte/Core/LatteDRS.h"
#include "Cafe/HW/Latte/Core/LattePerfLog.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/SmartFramePacer.h"
#include "config/CemuConfig.h"

#include <algorithm>
#include <atomic>
#include <chrono>

namespace Latte
{
namespace
{
	SmartFramePacer s_tvPacer;
	std::atomic<uint64_t> s_activeTargetPeriodNs{0};
	std::atomic<bool> s_isLocked{false};
	std::atomic<uint64_t> s_skippedCount{0};
	std::atomic<bool> s_comfortableHeadroom{false};
	// 1:2 GPU render frame-skip for 60 FPS logic games (swapInterval == 1) when Smart30 (or Adaptive locked) is active.
	// Keeps PPC CPU, game logic, VSync and audio at 100% speed (60 ticks/s) while halving GPU 3D draw load (30 rendered FPS).
	std::atomic<bool> s_renderSkipActive{false};
	std::atomic<bool> s_skipRenderCurrentFrame{false};
	uint64_t s_renderSkipParity{0};
}

SmartFramePacerMode SmartFramePacer_GetEffectiveMode()
{
	static const sint64 s_tunable = PerfLog::Tunable("smart_frame_pacer", -1);
	const sint32 raw = s_tunable >= 0 ? static_cast<sint32>(s_tunable) : GetConfig().smart_frame_pacer.GetValue();
	if (raw < 0 || raw > 3)
		return SmartFramePacerMode::Off;
	return static_cast<SmartFramePacerMode>(raw);
}

bool SmartFramePacer_EvaluateTVSwap()
{
	const auto mode = SmartFramePacer_GetEffectiveMode();
	// When 1:2 GPU render frame-skip is active on a 60 FPS logic game (swapInterval == 1):
	//   - Odd frames had 3D draws skipped -> skip TV present cleanly.
	//   - Even frames rendered the full 3D scene -> always present (exact 30.0 FPS lock, never double-skip).
	if (s_renderSkipActive.load(std::memory_order_relaxed))
	{
		if (mode == SmartFramePacerMode::Smart30 || (mode == SmartFramePacerMode::Adaptive && s_tvPacer.IsAdaptiveLocked()))
		{
			s_activeTargetPeriodNs.store(SmartFramePacer::kPeriod30HzNs, std::memory_order_relaxed);
			s_isLocked.store(true, std::memory_order_relaxed);
			if (s_skipRenderCurrentFrame.load(std::memory_order_relaxed))
			{
				s_skippedCount.fetch_add(1, std::memory_order_relaxed);
				return false;
			}
			return true;
		}
		s_renderSkipActive.store(false, std::memory_order_relaxed);
		s_skipRenderCurrentFrame.store(false, std::memory_order_relaxed);
	}

	const uint64_t nowNs = static_cast<uint64_t>(
		std::chrono::duration_cast<std::chrono::nanoseconds>(
			std::chrono::steady_clock::now().time_since_epoch()).count());
	const auto decision = s_tvPacer.Evaluate(nowNs, mode);
	s_activeTargetPeriodNs.store(decision.activeTargetPeriodNs, std::memory_order_relaxed);
	s_isLocked.store(decision.activeTargetPeriodNs != 0, std::memory_order_relaxed);
	s_skippedCount.store(decision.skippedTotal, std::memory_order_relaxed);
	s_comfortableHeadroom.store(s_tvPacer.HasComfortableHeadroom(decision.activeTargetPeriodNs), std::memory_order_relaxed);
	return decision.present;
}

void SmartFramePacer_OnFrameSwap(uint32_t guestSwapInterval)
{
	static const sint64 s_skipEnabled = PerfLog::Tunable("smart_pacer_frameskip", 1);
	const auto mode = SmartFramePacer_GetEffectiveMode();
	const bool wantRenderSkip = (s_skipEnabled != 0) &&
		(guestSwapInterval == 1u) &&
		(mode == SmartFramePacerMode::Smart30 || (mode == SmartFramePacerMode::Adaptive && s_tvPacer.IsAdaptiveLocked()));
	if (!wantRenderSkip)
	{
		if (s_renderSkipActive.exchange(false, std::memory_order_relaxed))
		{
			s_skipRenderCurrentFrame.store(false, std::memory_order_relaxed);
			s_renderSkipParity = 0;
		}
		return;
	}
	if (!s_renderSkipActive.exchange(true, std::memory_order_relaxed))
	{
		s_renderSkipParity = 0;
		cemuLog_log(LogType::Force, "SmartFramePacer: 1:2 GPU render frame-skip active (swapInterval=1, 60 Hz logic / 30 Hz GPU)");
	}
	++s_renderSkipParity;
	s_skipRenderCurrentFrame.store((s_renderSkipParity & 1u) != 0u, std::memory_order_relaxed);
}

bool SmartFramePacer_ShouldSkipRenderFrame()
{
	return s_skipRenderCurrentFrame.load(std::memory_order_relaxed);
}

bool SmartFramePacer_IsRenderSkipActive()
{
	return s_renderSkipActive.load(std::memory_order_relaxed);
}

void SmartFramePacer_Reset()
{
	s_tvPacer.Reset();
	s_activeTargetPeriodNs.store(0, std::memory_order_relaxed);
	s_isLocked.store(false, std::memory_order_relaxed);
	s_skippedCount.store(0, std::memory_order_relaxed);
	s_comfortableHeadroom.store(false, std::memory_order_relaxed);
	s_renderSkipActive.store(false, std::memory_order_relaxed);
	s_skipRenderCurrentFrame.store(false, std::memory_order_relaxed);
	s_renderSkipParity = 0;
}

uint64_t SmartFramePacer_GetActiveTargetPeriodNs()
{
	return s_activeTargetPeriodNs.load(std::memory_order_relaxed);
}

bool SmartFramePacer_IsLocked()
{
	return s_isLocked.load(std::memory_order_relaxed);
}

uint64_t SmartFramePacer_GetSkippedCount()
{
	return s_skippedCount.load(std::memory_order_relaxed);
}

bool SmartFramePacer_HasComfortableHeadroom()
{
	return s_comfortableHeadroom.load(std::memory_order_relaxed);
}
} // namespace Latte

namespace LatteDRS
{
namespace
{
	// Discrete tiers avoid frequent VkImage allocations and match cached DrsSlot indices 0..4.
	// Balanced uses tiers 0..3 (100, 85, 75, 65). Aggressive uses 0..4 (100, 85, 75, 62, 50).
	constexpr uint32_t kBalancedScales[kMaxTiers]   = { 100, 85, 75, 65, 65 };
	constexpr uint32_t kAggressiveScales[kMaxTiers] = { 100, 85, 75, 62, 50 };

	std::atomic<uint32_t> s_tierIndex{0};
	std::atomic<uint32_t> s_scalePercent{100};
	std::atomic<uint64_t> s_frameGpuAccumNs{0};
	std::atomic<uint64_t> s_lastTimestampFrame{0};
	std::atomic<float> s_smoothedGpuMs{0.0f};
	std::atomic<bool> s_pendingResync{false};

	uint64_t s_frameCounter{0};
	uint64_t s_fallbackFrameNs{0};
	uint32_t s_overBudgetStreak{0};
	uint32_t s_underBudgetStreak{0};
	std::chrono::steady_clock::time_point s_lastTransition{};
	Mode s_lastMode{Mode::Off};

	uint32_t MaxTierForMode(Mode mode)
	{
		return mode == Mode::Aggressive ? 4u : (mode == Mode::Balanced ? 3u : 0u);
	}

	uint32_t ScaleFor(Mode mode, uint32_t tier)
	{
		tier = std::min(tier, kMaxTiers - 1);
		if (mode == Mode::Aggressive)
			return kAggressiveScales[tier];
		if (mode == Mode::Balanced)
			return kBalancedScales[tier];
		return 100u;
	}
}

Mode GetEffectiveMode()
{
	static const sint64 s_tunable = PerfLog::Tunable("drs_mode", -1);
	const sint32 raw = s_tunable >= 0 ? static_cast<sint32>(s_tunable) : GetConfig().drs_mode.GetValue();
	if (raw == 1)
		return Mode::Balanced;
	if (raw == 2)
		return Mode::Aggressive;
	return Mode::Off;
}

bool IsEnabled()
{
	return GetEffectiveMode() != Mode::Off;
}

uint32_t GetCurrentScalePercent()
{
	return s_scalePercent.load(std::memory_order_relaxed);
}

uint32_t GetCurrentTierIndex()
{
	return s_tierIndex.load(std::memory_order_relaxed);
}

uint32_t GetTierScalePercent(uint32_t tierIndex)
{
	return ScaleFor(GetEffectiveMode(), tierIndex);
}

float GetSmoothedGpuMs()
{
	return s_smoothedGpuMs.load(std::memory_order_relaxed);
}

bool IsTextureEligible(Latte::E_DIM dim, Latte::E_GX2SURFFMT format, Latte::E_HWTILEMODE tileMode,
                       uint32_t baseWidth, uint32_t baseHeight, uint32_t depth, uint32_t mipLevels,
                       bool isDepth, bool enableReadback)
{
	if (enableReadback)
		return false;
	if (dim != Latte::E_DIM::DIM_2D && dim != Latte::E_DIM::DIM_2D_ARRAY)
		return false;
	if (depth != 1 || mipLevels != 1)
		return false;
	if (Latte::IsCompressedFormat(format))
		return false;
	// Linear textures are typically CPU-uploaded 2D HUD/videos or readback buffers: never scale them
	if (tileMode == Latte::E_HWTILEMODE::TM_LINEAR_ALIGNED || tileMode == Latte::E_HWTILEMODE::TM_LINEAR_GENERAL)
		return false;
	// Protect small UI/HUD/shadow/LUT buffers: only scale primary 3D scene targets (>= 640x360)
	if (baseWidth < 640 || baseHeight < 360)
		return false;
	if (isDepth)
		return true;
	// Allow all uncompressed non-linear 2D renderable color formats (except R4G4 which cannot be a VkColorAttachment)
	// so deferred G-buffers (SNORM/UNORM normals, specular, HDR) always scale consistently alongside Color0 and Depth.
	if (format == Latte::E_GX2SURFFMT::R4_G4_UNORM)
		return false;
	return true;
}

int32_t ScaleDimension(int32_t baseDim, uint32_t scalePercent)
{
	if (scalePercent >= 100 || baseDim <= 16)
		return baseDim;
	int32_t scaled = static_cast<int32_t>((static_cast<int64_t>(baseDim) * scalePercent + 50) / 100);
	scaled = std::max(16, (scaled + 1) & ~1); // keep even
	return std::min(scaled, baseDim);
}

void ReportGpuWorkNs(uint64_t durationNs)
{
	// Ignore clearly bogus outliers (>250ms single command buffer)
	if (durationNs == 0 || durationNs > 250000000ULL)
		return;
	s_frameGpuAccumNs.fetch_add(durationNs, std::memory_order_relaxed);
	s_lastTimestampFrame.store(s_frameCounter, std::memory_order_relaxed);
}

void ReportFallbackRenderNs(uint64_t durationNs)
{
	if (durationNs > 0 && durationNs < 250000000ULL)
		s_fallbackFrameNs = durationNs;
}

bool EndOfFrameUpdate(uint32_t guestSwapInterval, bool smartPacer30Locked)
{
	++s_frameCounter;
	const Mode mode = GetEffectiveMode();

	if (mode == Mode::Off)
	{
		s_overBudgetStreak = 0;
		s_underBudgetStreak = 0;
		s_lastMode = Mode::Off;
		if (s_tierIndex.load(std::memory_order_relaxed) != 0)
		{
			s_tierIndex.store(0, std::memory_order_relaxed);
			s_scalePercent.store(100, std::memory_order_relaxed);
			cemuLog_log(LogType::Force, "DRS: disabled -> restoring 100% resolution");
			return true;
		}
		return false;
	}

	// Clamp tier if user switched from Aggressive to Balanced
	const uint32_t maxTier = MaxTierForMode(mode);
	uint32_t currentTier = s_tierIndex.load(std::memory_order_relaxed);
	if (s_lastMode != mode)
	{
		s_lastMode = mode;
		if (currentTier > maxTier)
		{
			s_tierIndex.store(maxTier, std::memory_order_relaxed);
			s_scalePercent.store(ScaleFor(mode, maxTier), std::memory_order_relaxed);
			return true;
		}
		// Refresh scale percentage even at same tier (tier 3 is 65% in Balanced vs 62% in Aggressive)
		const uint32_t newPct = ScaleFor(mode, currentTier);
		if (newPct != s_scalePercent.load(std::memory_order_relaxed))
		{
			s_scalePercent.store(newPct, std::memory_order_relaxed);
			return true;
		}
	}

	// Collect real GPU work time for this frame (prefer Vulkan timestamps; fallback only if timestamps absent)
	const uint64_t gpuNs = s_frameGpuAccumNs.exchange(0, std::memory_order_relaxed);
	const bool hasRecentTimestamps = (s_frameCounter - s_lastTimestampFrame.load(std::memory_order_relaxed)) <= 8;
	const uint64_t sampleNs = hasRecentTimestamps ? gpuNs : s_fallbackFrameNs;
	if (sampleNs == 0)
		return false;

	const float sampleMs = static_cast<float>(sampleNs) / 1.0e6f;
	float smoothed = s_smoothedGpuMs.load(std::memory_order_relaxed);
	// Asymmetric EWMA: react rapidly to upward GPU load spikes, smooth conservatively on cooldown
	if (smoothed <= 0.01f)
		smoothed = sampleMs;
	else if (sampleMs > smoothed)
		smoothed = smoothed * 0.70f + sampleMs * 0.30f;
	else
		smoothed = smoothed * 0.88f + sampleMs * 0.12f;
	s_smoothedGpuMs.store(smoothed, std::memory_order_relaxed);

	// Target GPU budget with wide hysteresis band (fast drop before <28/<56 FPS, zero resolution breathing):
	// 30 FPS target -> 26.0ms high / 19.5ms low; 60 FPS target -> 13.8ms high / 9.8ms low.
	static const sint64 s_targetOverride = PerfLog::Tunable("drs_target_fps", 0);
	const bool is30FpsTarget = (s_targetOverride == 30) ||
		(s_targetOverride == 0 && (guestSwapInterval >= 2 || smartPacer30Locked));
	const float highWaterMs = is30FpsTarget ? 26.0f : 13.8f;
	const float lowWaterMs  = is30FpsTarget ? 19.5f : 9.8f;

	if (smoothed > highWaterMs)
	{
		s_overBudgetStreak += (smoothed > highWaterMs * 1.25f) ? 2u : 1u;
		s_underBudgetStreak = 0;
	}
	else if (smoothed < lowWaterMs)
	{
		++s_underBudgetStreak;
		s_overBudgetStreak = 0;
	}
	else
	{
		s_overBudgetStreak = 0;
		s_underBudgetStreak = 0;
	}

	const auto now = std::chrono::steady_clock::now();
	const auto sinceLast = (s_lastTransition.time_since_epoch().count() == 0)
		? std::chrono::seconds(10)
		: std::chrono::duration_cast<std::chrono::milliseconds>(now - s_lastTransition);

	// Drop fast under GPU overload (8 weighted frames > highWater, >= 750 ms cooldown)
	if (s_overBudgetStreak >= 8 && currentTier < maxTier && sinceLast >= std::chrono::milliseconds(750))
	{
		const uint32_t nextTier = currentTier + 1;
		const uint32_t nextPct = ScaleFor(mode, nextTier);
		s_tierIndex.store(nextTier, std::memory_order_relaxed);
		s_scalePercent.store(nextPct, std::memory_order_relaxed);
		s_overBudgetStreak = 0;
		s_underBudgetStreak = 0;
		s_lastTransition = now;
		cemuLog_log(LogType::Force, "DRS: GPU {:.1f} ms > {:.1f} ms -> scale {}% (tier {})", smoothed, highWaterMs, nextPct, nextTier);
		return true;
	}

	// Climb conservatively when sustained headroom returns (105 frames < lowWater, >= 3000 ms cooldown)
	if (s_underBudgetStreak >= 105 && currentTier > 0 && sinceLast >= std::chrono::milliseconds(3000))
	{
		const uint32_t nextTier = currentTier - 1;
		const uint32_t nextPct = ScaleFor(mode, nextTier);
		s_tierIndex.store(nextTier, std::memory_order_relaxed);
		s_scalePercent.store(nextPct, std::memory_order_relaxed);
		s_overBudgetStreak = 0;
		s_underBudgetStreak = 0;
		s_lastTransition = now;
		cemuLog_log(LogType::Force, "DRS: GPU {:.1f} ms < {:.1f} ms -> scale {}% (tier {})", smoothed, lowWaterMs, nextPct, nextTier);
		return true;
	}

	return false;
}

void Reset()
{
	s_tierIndex.store(0, std::memory_order_relaxed);
	s_scalePercent.store(100, std::memory_order_relaxed);
	s_frameGpuAccumNs.store(0, std::memory_order_relaxed);
	s_lastTimestampFrame.store(0, std::memory_order_relaxed);
	s_smoothedGpuMs.store(0.0f, std::memory_order_relaxed);
	s_pendingResync.store(false, std::memory_order_relaxed);
	s_frameCounter = 0;
	s_fallbackFrameNs = 0;
	s_overBudgetStreak = 0;
	s_underBudgetStreak = 0;
	s_lastTransition = {};
	s_lastMode = Mode::Off;
}

void NotifyNewGpuTarget()
{
	s_pendingResync.store(true, std::memory_order_relaxed);
}

bool ConsumePendingResync()
{
	return s_pendingResync.exchange(false, std::memory_order_relaxed);
}

} // namespace LatteDRS
