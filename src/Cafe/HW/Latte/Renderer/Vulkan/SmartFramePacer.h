// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

#pragma once

#include <atomic>
#include <chrono>
#include <cstdint>

namespace Latte
{

enum class SmartFramePacerMode : int32_t
{
	Off = 0,
	Smart30 = 1,       // Nearest-deadline 30.0 Hz lock (guest runs at 100% speed)
	Adaptive = 2,      // Pass-through at >=56 FPS; smooth 30.0 Hz lock when stuck in 33-53 FPS stutter band
	Smart40 = 3,       // Nearest-deadline 40.0 Hz lock (25.0 ms, ideal for 120 Hz panels)
};

// Fractional nearest-deadline + EWMA presentation pacer (ported from Xenaissance SmartFramePacer v2).
// Keeps the Wii U guest clock, VSync/GX2 events and audio at 100% speed while eliminating
// double-buffering FIFO collapse (60 -> 30 -> 20 FPS stutter) and reducing GPU/thermal load.
// Zero-regression invariants:
//   - Off mode never skips a frame.
//   - Adaptive mode never skips when sustained rate >= 56 FPS.
//   - Games running <= 30 FPS never skip a frame (never collapse to 15 FPS).
class SmartFramePacer
{
public:
	static constexpr uint64_t kPeriod30HzNs = 33333333ULL;
	static constexpr uint64_t kPeriod40HzNs = 25000000ULL;
	static constexpr uint64_t kJitterToleranceNs = 2000000ULL; // 2 ms tolerance

	struct Decision
	{
		bool present{true};
		uint64_t presentedTotal{0};
		uint64_t skippedTotal{0};
		uint64_t activeTargetPeriodNs{0};
	};

	Decision Evaluate(uint64_t nowNs, SmartFramePacerMode mode)
	{
		if (mode == SmartFramePacerMode::Off)
		{
			ResetTiming();
			m_adaptiveLocked = false;
			m_adaptiveBadStreak = 0;
			m_adaptiveGoodStreak = 0;
			return {true, ++m_presentedCount, m_skippedCount, 0};
		}

		if (m_lastSwapNs == 0 || nowNs < m_lastSwapNs)
		{
			m_lastSwapNs = nowNs;
			const uint64_t targetPeriod = (mode == SmartFramePacerMode::Smart40) ? kPeriod40HzNs : kPeriod30HzNs;
			m_nextPresentNs = nowNs + targetPeriod;
			m_smoothedIntervalNs = 0;
			return {true, ++m_presentedCount, m_skippedCount, m_adaptiveLocked || mode != SmartFramePacerMode::Adaptive ? targetPeriod : 0};
		}

		const uint64_t swapDt = nowNs - m_lastSwapNs;
		m_lastSwapNs = nowNs;

		// Clamp dt for EWMA stability
		uint64_t clampedDt = swapDt;
		if (clampedDt < 2000000ULL)
			clampedDt = 2000000ULL;
		if (clampedDt > 66666666ULL)
			clampedDt = 66666666ULL;

		if (m_smoothedIntervalNs == 0)
			m_smoothedIntervalNs = clampedDt;
		else
			m_smoothedIntervalNs = (m_smoothedIntervalNs * 3ULL + clampedDt) / 4ULL;

		// Adaptive mode hysteresis: engage 30 Hz lock only in the 33-53 FPS stutter band (18.8ms..30.3ms)
		// Never engage if game sustains >= 56 FPS (< 17.85ms) or is natively <= 30 FPS (>= 31.3ms).
		uint64_t targetPeriodNs = (mode == SmartFramePacerMode::Smart40) ? kPeriod40HzNs : kPeriod30HzNs;
		if (mode == SmartFramePacerMode::Adaptive)
		{
			const bool inStutterBand = (m_smoothedIntervalNs > 18800000ULL && m_smoothedIntervalNs < 30300000ULL);
			const bool fullSpeed = (m_smoothedIntervalNs <= 17600000ULL);
			const bool native30OrSlower = (m_smoothedIntervalNs >= (kPeriod30HzNs - kJitterToleranceNs));

			if (!m_adaptiveLocked)
			{
				if (inStutterBand)
				{
					if (++m_adaptiveBadStreak >= 60) // ~1.3-1.5s sustained stutter
					{
						m_adaptiveLocked = true;
						m_adaptiveGoodStreak = 0;
						m_nextPresentNs = nowNs + kPeriod30HzNs;
					}
				}
				else
				{
					m_adaptiveBadStreak = 0;
				}
				if (!m_adaptiveLocked)
					return {true, ++m_presentedCount, m_skippedCount, 0};
			}
			else
			{
				if (fullSpeed || native30OrSlower)
				{
					if (++m_adaptiveGoodStreak >= 120) // ~2-3s sustained headroom or native <=30 FPS
					{
						m_adaptiveLocked = false;
						m_adaptiveBadStreak = 0;
						return {true, ++m_presentedCount, m_skippedCount, 0};
					}
				}
				else
				{
					m_adaptiveGoodStreak = 0;
				}
			}
			targetPeriodNs = kPeriod30HzNs;
		}

		// Native <= target rate and slow GPU frames must never skip or collapse to half-rate (e.g. 30 -> 15 FPS)
		if (swapDt >= (targetPeriodNs - kJitterToleranceNs) &&
			m_smoothedIntervalNs >= (targetPeriodNs - kJitterToleranceNs))
		{
			m_nextPresentNs = nowNs + targetPeriodNs;
			return {true, ++m_presentedCount, m_skippedCount, targetPeriodNs};
		}

		if (nowNs >= m_nextPresentNs)
		{
			if ((nowNs - m_nextPresentNs) >= targetPeriodNs)
			{
				// Genuine slow GPU stall: rebase instead of accumulating unbounded debt
				m_nextPresentNs = nowNs + targetPeriodNs;
			}
			else
			{
				// Preserve fractional target grid phase across bursty 16.7/33.3ms swaps
				m_nextPresentNs += targetPeriodNs;
			}
			return {true, ++m_presentedCount, m_skippedCount, targetPeriodNs};
		}

		const uint64_t early = m_nextPresentNs - nowNs;
		const uint64_t minDt = swapDt < m_smoothedIntervalNs ? swapDt : m_smoothedIntervalNs;
		const uint64_t halfDt = minDt / 2ULL;
		const uint64_t earlyWindow = halfDt > kJitterToleranceNs ? halfDt : kJitterToleranceNs;
		if (early <= earlyWindow)
		{
			m_nextPresentNs += targetPeriodNs;
			return {true, ++m_presentedCount, m_skippedCount, targetPeriodNs};
		}

		return {false, m_presentedCount, ++m_skippedCount, targetPeriodNs};
	}

	void Reset()
	{
		ResetTiming();
		m_adaptiveLocked = false;
		m_adaptiveBadStreak = 0;
		m_adaptiveGoodStreak = 0;
		m_presentedCount = 0;
		m_skippedCount = 0;
	}

	bool IsAdaptiveLocked() const { return m_adaptiveLocked; }
	uint64_t GetSmoothedIntervalNs() const { return m_smoothedIntervalNs; }
	uint64_t GetPresentedCount() const { return m_presentedCount; }
	uint64_t GetSkippedCount() const { return m_skippedCount; }

	// True when the pacer has >25% frame budget headroom (used by ADPF / Prime-core battery saver hint)
	bool HasComfortableHeadroom(uint64_t targetPeriodNs) const
	{
		if (targetPeriodNs == 0 || m_smoothedIntervalNs == 0)
			return false;
		return m_smoothedIntervalNs * 4ULL <= targetPeriodNs * 3ULL;
	}

private:
	void ResetTiming()
	{
		m_lastSwapNs = 0;
		m_nextPresentNs = 0;
		m_smoothedIntervalNs = 0;
	}

	uint64_t m_lastSwapNs{0};
	uint64_t m_nextPresentNs{0};
	uint64_t m_smoothedIntervalNs{0};
	uint64_t m_presentedCount{0};
	uint64_t m_skippedCount{0};
	bool m_adaptiveLocked{false};
	uint32_t m_adaptiveBadStreak{0};
	uint32_t m_adaptiveGoodStreak{0};
};

// Global pacer bridge used by LatteRenderTarget / VulkanRenderer / HUD / JNI
SmartFramePacerMode SmartFramePacer_GetEffectiveMode();
bool SmartFramePacer_EvaluateTVSwap();
void SmartFramePacer_OnFrameSwap(uint32_t guestSwapInterval);
bool SmartFramePacer_ShouldSkipRenderFrame();
bool SmartFramePacer_IsRenderSkipActive();
void SmartFramePacer_Reset();
uint64_t SmartFramePacer_GetActiveTargetPeriodNs();
bool SmartFramePacer_IsLocked();
uint64_t SmartFramePacer_GetSkippedCount();
bool SmartFramePacer_HasComfortableHeadroom();

} // namespace Latte
