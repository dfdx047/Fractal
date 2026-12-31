// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

// HOST_TEST_OK
#include "Cafe/HW/Latte/Renderer/Vulkan/SmartFramePacer.h"
#include <cstdio>
#include <cstdlib>

using Latte::SmartFramePacer;
using Latte::SmartFramePacerMode;

#define CHECK(cond, msg) do { if (!(cond)) { std::fprintf(stderr, "FAIL: %s\n", msg); return 1; } } while (0)

int main()
{
	// 1. Native 30 FPS (33.33 ms + jitter) must NEVER skip a frame (no collapse to 15 FPS)
	{
		SmartFramePacer p;
		uint64_t t = 1000000000ULL;
		uint64_t presented = 0;
		for (int i = 0; i < 120; ++i)
		{
			t += (i % 2 == 0) ? 32000000ULL : 34666666ULL;
			auto d = p.Evaluate(t, SmartFramePacerMode::Smart30);
			if (d.present) ++presented;
		}
		CHECK(presented == 120, "Native 30 FPS with jitter skipped a frame");
	}
	// 2. Slow 22 FPS game (45 ms) must NEVER skip a frame
	{
		SmartFramePacer p;
		uint64_t t = 1000000000ULL;
		uint64_t presented = 0;
		for (int i = 0; i < 100; ++i)
		{
			t += 45000000ULL;
			auto d = p.Evaluate(t, SmartFramePacerMode::Smart30);
			if (d.present) ++presented;
		}
		CHECK(presented == 100, "Slow 22 FPS game skipped a frame");
	}
	// 3. Bursty 40 FPS game (alternating 16.7 / 33.3 ms swaps) under Smart30 must pace cleanly at ~30 FPS (not 20 FPS!)
	{
		SmartFramePacer p;
		uint64_t t = 1000000000ULL;
		uint64_t t0 = t;
		uint64_t presented = 0;
		for (int i = 0; i < 240; ++i)
		{
			t += (i % 2 == 0) ? 16666667ULL : 33333333ULL; // avg 25ms = 40 FPS
			auto d = p.Evaluate(t, SmartFramePacerMode::Smart30);
			if (d.present) ++presented;
		}
		const double secs = double(t - t0) / 1e9;
		const double fps = double(presented) / secs;
		CHECK(fps >= 28.0 && fps <= 31.5, "Bursty 40 FPS under Smart30 collapsed outside 28..31.5 FPS");
	}
	// 4. Adaptive mode on solid 60 FPS game must NEVER skip a single frame (zero regression!)
	{
		SmartFramePacer p;
		uint64_t t = 1000000000ULL;
		uint64_t presented = 0;
		for (int i = 0; i < 300; ++i)
		{
			t += 16666667ULL;
			auto d = p.Evaluate(t, SmartFramePacerMode::Adaptive);
			if (d.present) ++presented;
		}
		CHECK(presented == 300, "Adaptive mode skipped frames on locked 60 FPS game");
	}
	// 5. Adaptive mode on stuttering 42 FPS game (23.8 ms) engages 30 Hz lock cleanly
	{
		SmartFramePacer p;
		uint64_t t = 1000000000ULL;
		for (int i = 0; i < 120; ++i)
		{
			t += 23800000ULL;
			p.Evaluate(t, SmartFramePacerMode::Adaptive);
		}
		CHECK(p.IsAdaptiveLocked(), "Adaptive mode did not engage on sustained 42 FPS stutter");
	}
	// 6. Smart40 on 60 FPS source paces near 40 FPS (120 Hz clean 1/3 divisor)
	{
		SmartFramePacer p;
		uint64_t t = 1000000000ULL;
		uint64_t t0 = t;
		uint64_t presented = 0;
		for (int i = 0; i < 180; ++i)
		{
			t += 16666667ULL;
			auto d = p.Evaluate(t, SmartFramePacerMode::Smart40);
			if (d.present) ++presented;
		}
		const double fps = double(presented) / (double(t - t0) / 1e9);
		CHECK(fps >= 38.0 && fps <= 41.5, "Smart40 on 60 FPS source missed 38..41.5 FPS window");
	}
	// 7. Off mode never skips a single frame
	{
		SmartFramePacer p;
		uint64_t t = 1000000000ULL;
		uint64_t presented = 0;
		for (int i = 0; i < 120; ++i)
		{
			t += 16666667ULL;
			auto d = p.Evaluate(t, SmartFramePacerMode::Off);
			if (d.present) ++presented;
		}
		CHECK(presented == 120, "Off mode skipped frames");
	}
	std::printf("smart_pacer: OK\n");
	return 0;
}
