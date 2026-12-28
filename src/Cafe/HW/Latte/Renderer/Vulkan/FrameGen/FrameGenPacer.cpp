// SPDX-FileCopyrightText: Copyright 2026 Eden Emulator Project
// SPDX-License-Identifier: GPL-3.0-or-later

#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/FrameGenPacer.h"
#include "Cafe/HW/Latte/Core/Latte.h"
#include "Cafe/HW/Latte/Core/LattePerfLog.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/SmartFramePacer.h"
#include "config/CemuConfig.h"

#include <atomic>
#include <cmath>

namespace FrameGenSettings
{
	namespace
	{
		std::atomic<float> s_displayRefreshHz{60.0f};
	}

	void SetDisplayRefreshRate(float hz)
	{
		if (hz >= 30.0f && hz <= 360.0f)
			s_displayRefreshHz.store(hz, std::memory_order_relaxed);
	}

	float DisplayRefreshRate()
	{
		static const sint64 s_overrideHz = PerfLog::Tunable("display_refresh_hz", 0);
		if (s_overrideHz >= 30 && s_overrideHz <= 360)
			return static_cast<float>(s_overrideHz);
		return s_displayRefreshHz.load(std::memory_order_relaxed);
	}
	bool IsEnabled()
	{
		static const sint64 s_zfgTunable = PerfLog::Tunable("zerofg_mode", -1);
		if (s_zfgTunable == 0)
			return false;
		if (s_zfgTunable >= 1 && s_zfgTunable <= 3)
			return true;
		return GetConfig().frame_gen.enabled.GetValue();
	}

	Engine ActiveEngine()
	{
		static const sint64 s_zfgTunable = PerfLog::Tunable("zerofg_mode", -1);
		if (s_zfgTunable >= 1 && s_zfgTunable <= 3)
			return Engine::ZeroFG;
		return GetConfig().frame_gen.engine.GetValue() == 1 ? Engine::Lossless : Engine::ZeroFG;
	}

	ZeroFgPreset ZeroFgMode()
	{
		static const sint64 s_zfgTunable = PerfLog::Tunable("zerofg_mode", -1);
		const sint32 raw = (s_zfgTunable >= 1 && s_zfgTunable <= 3)
			? static_cast<sint32>(s_zfgTunable)
			: GetConfig().frame_gen.zerofg_mode.GetValue();
		if (raw == 2)
			return ZeroFgPreset::Zero;
		if (raw == 3)
			return ZeroFgPreset::ZeroLight;
		return ZeroFgPreset::ReallyZero;
	}

	ZeroFgBackend ZeroFgBackendMode()
	{
		static const sint64 s_backendTunable = PerfLog::Tunable("zerofg_backend", -1);
		const sint32 raw = (s_backendTunable >= 0 && s_backendTunable <= 2)
			? static_cast<sint32>(s_backendTunable)
			: GetConfig().frame_gen.zerofg_backend.GetValue();
		if (raw == 1)
			return ZeroFgBackend::Compat;
		if (raw == 2)
			return ZeroFgBackend::Lite;
		return ZeroFgBackend::Auto;
	}

	sint32 ZeroFgMaxHeight()
	{
		static const sint64 s_maxH = PerfLog::Tunable("zerofg_max_height", -1);
		const sint32 raw = s_maxH >= 0 ? static_cast<sint32>(s_maxH) : GetConfig().frame_gen.zerofg_max_height.GetValue();
		return std::max<sint32>(0, raw);
	}

	uint32 Multiplier()
	{
		static const sint64 s_mult = PerfLog::Tunable("zerofg_mult", 0);
		if (s_mult >= MIN_MULTIPLIER && s_mult <= MAX_MULTIPLIER)
			return static_cast<uint32>(s_mult);
		return std::clamp<uint32>(GetConfig().frame_gen.multiplier.GetValue(), MIN_MULTIPLIER, MAX_MULTIPLIER);
	}

	uint32 TargetRate()
	{
		return std::max(0, GetConfig().frame_gen.target_rate.GetValue());
	}

	sint32 FlowScalePercentage()
	{
		const sint32 value = GetConfig().frame_gen.flow_scale.GetValue();
		return value <= 0 ? 0 : std::clamp(value, 25, 100);
	}

	size_t Generations()
	{
		return IsEnabled() ? Multiplier() - 1 : 0;
	}

	size_t MaxGenerations()
	{
		if (!IsEnabled())
			return 0;
		if (TargetRate() != 0)
			return MAX_MULTIPLIER - 1;
		return Multiplier() - 1;
	}
}

namespace
{
	using Clock = std::chrono::steady_clock;

	constexpr float INTERVAL_SMOOTHING = 0.25f;
	constexpr float MINIMUM_BASE_RATE = 10.0f;
	constexpr float BURST_CADENCE_RATIO = 3.0f;
	constexpr float BURST_TARGET_RATIO = 2.0f;
	constexpr float PROBE_THROUGHPUT_TOLERANCE = 0.95f;
	constexpr float PROBE_BASE_COLLAPSE_RATIO = 0.70f;
	constexpr float PROBE_MARGINAL_GAIN = 1.15f;
	constexpr float TARGET_SATISFIED_RATIO = 0.95f;
	constexpr float UNLOADED_BASE_RETENTION = 0.75f;
	constexpr float CREDIT_EPSILON = 1.0e-4f;
	constexpr uint32 MAX_PROBE_FAILURES = 4;

	constexpr auto STABILIZATION_DURATION = std::chrono::seconds(1);
	constexpr auto PROBE_DURATION = std::chrono::seconds(1);
	constexpr auto DEFICIT_DURATION = std::chrono::seconds(1);
	constexpr auto PROBE_STEP_DELAY = std::chrono::milliseconds(250);

	Clock::duration ProbeBackoff(uint32 failures)
	{
		switch (failures)
		{
		case 1:
			return std::chrono::seconds(5);
		case 2:
			return std::chrono::seconds(15);
		case 3:
			return std::chrono::seconds(30);
		default:
			return std::chrono::seconds(60);
		}
	}
}

FrameGenPlan FrameGenPacer::Plan(size_t capacity)
{
	const size_t ceiling = std::min(capacity, FrameGenSettings::MaxGenerations());
	if (ceiling == 0)
	{
		Reset();
		return {};
	}

	const Clock::time_point now = Clock::now();
	const size_t previousGenerations = std::exchange(m_issuedGenerations, 0);
	if (!m_lastFrame)
	{
		m_lastFrame = now;
		return {};
	}

	const Clock::duration interval = now - *m_lastFrame;
	const float intervalSeconds = std::chrono::duration<float>(interval).count();
	m_lastFrame = now;

	if (intervalSeconds <= 0.0f)
	{
		Stabilize(now);
		return {};
	}

	const float targetRate = static_cast<float>(FrameGenSettings::TargetRate());

	if (m_smoothedInterval > 0.0f)
	{
		float burstThreshold = BURST_CADENCE_RATIO / m_smoothedInterval;
		if (targetRate > 0.0f)
			burstThreshold = std::max(burstThreshold, targetRate * BURST_TARGET_RATIO);
		if (1.0f / intervalSeconds > burstThreshold)
		{
			DeferEvaluations(interval);
			m_outputCredit = 0.0f;
			return {};
		}
	}

	if (intervalSeconds > 1.0f / MINIMUM_BASE_RATE)
	{
		Stabilize(now);
		return {};
	}

	m_smoothedInterval = m_smoothedInterval > 0.0f ? m_smoothedInterval + (intervalSeconds - m_smoothedInterval) * INTERVAL_SMOOTHING : intervalSeconds;

	if (previousGenerations == 0)
	{
		const float measured = 1.0f / m_smoothedInterval;
		m_unloadedBaseRate = m_unloadedBaseRate > 0.0f ? m_unloadedBaseRate + (measured - m_unloadedBaseRate) * INTERVAL_SMOOTHING : measured;
	}

	if (m_stableUntil)
	{
		if (now < *m_stableUntil)
			return {};
		m_stableUntil.reset();
	}

	if (targetRate == 0.0f)
	{
		size_t desired = std::min(FrameGenSettings::Generations(), ceiling);
		// Safe display refresh-rate cap: FIFO presentation stalls and halves game speed if
		// baseRate * (generations + 1) exceeds the real display refresh rate (e.g. 60 FPS x 2x
		// or 30 FPS x 3x/4x on a 60 Hz screen). Clamp smoothly to the display's maximum Hz!
		static const sint64 s_ignoreCap = PerfLog::Tunable("zerofg_ignore_display_cap", 0);
		if (s_ignoreCap == 0 && m_smoothedInterval > 0.0f)
		{
			const float displayHz = FrameGenSettings::DisplayRefreshRate();
			const float measuredBase = std::max(10.0f, 1.0f / m_smoothedInterval);
			// Anchor cap against the guest's true expected render rate:
			// - On 60 Hz panels, a swapInterval=1 game without Smart30 skip runs at 60 Hz (clamping 2x -> 1x prevents
			//   the self-reinforcing FIFO stall loop where 60->120 stalls down to 30 and looks like a 30 FPS game).
			// - On high-refresh panels (>= 90 Hz, e.g. Odin 3 120 Hz), use m_unloadedBaseRate when measured so native
			//   30 FPS games that still present with swapInterval=1 (like BotW) can reach 3x/4x (90/120 FPS)!
			const uint32 guestSwap = LatteGPUState.sharedArea ? LatteGPUState.sharedArea->swapInterval : 1u;
			float expectedBase = (guestSwap <= 1u && !Latte::SmartFramePacer_IsRenderSkipActive()) ? 60.0f : 30.0f;
			if (displayHz >= 85.0f && m_unloadedBaseRate >= MINIMUM_BASE_RATE && m_unloadedBaseRate <= 42.0f)
				expectedBase = m_unloadedBaseRate;
			const float baseRate = std::max(measuredBase, expectedBase);
			const size_t maxOutputs = std::max<size_t>(1, static_cast<size_t>(std::floor((displayHz + 3.5f) / baseRate)));
			const size_t maxSafeGen = maxOutputs > 0 ? (maxOutputs - 1) : 0;
			if (desired > maxSafeGen)
			{
				static bool s_loggedCap = false;
				if (!s_loggedCap)
				{
					s_loggedCap = true;
					cemuLog_log(LogType::Force, "FrameGen: clamping multiplier {}x -> {}x to protect {:.0f} Hz display (base {:.1f} FPS, expected {:.0f} Hz)",
						desired + 1, maxSafeGen + 1, displayHz, measuredBase, expectedBase);
				}
				desired = maxSafeGen;
			}
		}
		m_limit = desired;
		m_outputCredit = 0.0f;
		m_issuedGenerations = m_limit;
		return {m_limit, m_limit > 0};
	}

	UpdateLimit(now, 1.0f / m_smoothedInterval, targetRate, ceiling);

	const size_t allowed = std::min(m_limit, ceiling);
	const float desiredOutputs = m_smoothedInterval * targetRate;
	if (allowed == 0 || desiredOutputs <= 1.0f)
	{
		m_outputCredit = 0.0f;
		return {};
	}

	m_outputCredit += desiredOutputs;
	const size_t outputs = std::max<size_t>(1, static_cast<size_t>(std::floor(m_outputCredit + CREDIT_EPSILON)));
	const size_t generations = std::min(outputs - 1, allowed);

	m_outputCredit -= static_cast<float>(generations + 1);
	if (m_outputCredit < 0.0f)
		m_outputCredit = 0.0f;
	else if (generations == allowed && m_outputCredit >= 1.0f)
		m_outputCredit = std::fmod(m_outputCredit, 1.0f);

	m_issuedGenerations = generations;
	return {generations, true};
}

void FrameGenPacer::UpdateLimit(Clock::time_point now, float baseRate, float targetRate, size_t ceiling)
{
	m_limit = std::min(m_limit, ceiling);

	if (m_probeUntil)
	{
		if (now < *m_probeUntil)
			return;
		m_probeUntil.reset();
		m_outputCredit = 0.0f;

		const float previousOutput = std::min(targetRate, m_probeBaseRate * static_cast<float>(m_probePreviousLimit + 1));
		const float currentOutput = std::min(targetRate, baseRate * static_cast<float>(m_limit + 1));

		const bool throughputRegressed = currentOutput < previousOutput * PROBE_THROUGHPUT_TOLERANCE;
		const bool collapsedForMarginalGain = baseRate < m_probeBaseRate * PROBE_BASE_COLLAPSE_RATIO && currentOutput < previousOutput * PROBE_MARGINAL_GAIN;
		const bool emulationSlowed = m_unloadedBaseRate > 0.0f && baseRate < m_unloadedBaseRate * UNLOADED_BASE_RETENTION;

		if (throughputRegressed || collapsedForMarginalGain || emulationSlowed)
		{
			m_limit = m_probePreviousLimit;
			m_probeFailures = std::min(m_probeFailures + 1, MAX_PROBE_FAILURES);
			m_nextProbe = now + ProbeBackoff(m_probeFailures);
			m_deficitSince.reset();
			return;
		}

		m_probeFailures = 0;
		m_nextProbe = now + PROBE_STEP_DELAY;
	}

	if (baseRate * static_cast<float>(m_limit + 1) >= targetRate * TARGET_SATISFIED_RATIO || m_limit >= ceiling)
	{
		m_deficitSince.reset();
		return;
	}

	if (!m_deficitSince)
	{
		m_deficitSince = now;
		return;
	}
	if (now - *m_deficitSince < DEFICIT_DURATION)
		return;
	if (m_nextProbe && now < *m_nextProbe)
		return;

	m_probePreviousLimit = m_limit;
	m_probeBaseRate = baseRate;
	++m_limit;
	m_probeUntil = now + PROBE_DURATION;
	m_deficitSince.reset();
	m_outputCredit = 0.0f;
}

void FrameGenPacer::DeferEvaluations(Clock::duration amount)
{
	const auto defer = [amount](std::optional<Clock::time_point>& deadline) {
		if (deadline)
			*deadline += amount;
	};
	defer(m_stableUntil);
	defer(m_probeUntil);
	defer(m_nextProbe);
	m_deficitSince.reset();
}

void FrameGenPacer::Stabilize(Clock::time_point now)
{
	m_stableUntil = now + STABILIZATION_DURATION;
	m_probeUntil.reset();
	m_deficitSince.reset();
	m_smoothedInterval = 0.0f;
	m_outputCredit = 0.0f;
}

void FrameGenPacer::Reset()
{
	m_lastFrame.reset();
	m_stableUntil.reset();
	m_probeUntil.reset();
	m_nextProbe.reset();
	m_deficitSince.reset();
	m_smoothedInterval = 0.0f;
	m_outputCredit = 0.0f;
	m_probeBaseRate = 0.0f;
	m_unloadedBaseRate = 0.0f;
	m_issuedGenerations = 0;
	m_probePreviousLimit = 0;
	m_limit = 0;
	m_probeFailures = 0;
}
