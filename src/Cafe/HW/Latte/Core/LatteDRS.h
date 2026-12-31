// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

#pragma once

#include "Cafe/HW/Latte/ISA/LatteReg.h"
#include <cstdint>

class LatteTexture;

namespace LatteDRS
{

enum class Mode : int32_t
{
	Off = 0,
	Balanced = 1,   // 65% - 100% discrete tiers: 100, 85, 75, 65
	Aggressive = 2, // 50% - 100% discrete tiers: 100, 85, 75, 62, 50
};

static constexpr uint32_t kMaxTiers = 5;

// Effective mode (config + perf/tuning.txt drs_mode override)
Mode GetEffectiveMode();
bool IsEnabled();

// Current active scale percentage (50..100) and discrete tier index (0..kMaxTiers-1, where 0 == 100%)
uint32_t GetCurrentScalePercent();
uint32_t GetCurrentTierIndex();
uint32_t GetTierScalePercent(uint32_t tierIndex);
float GetSmoothedGpuMs();

// Eligibility predicate: 3D color/depth render targets >= 640x360, tiled, uncompressed, non-readback.
// Protects 2D UI/HUD atlases, linear buffers, videos, and small shadow/LUT textures.
bool IsTextureEligible(Latte::E_DIM dim, Latte::E_GX2SURFFMT format, Latte::E_HWTILEMODE tileMode,
                       uint32_t baseWidth, uint32_t baseHeight, uint32_t depth, uint32_t mipLevels,
                       bool isDepth, bool enableReadback);

// Compute aligned scaled dimension (even, minimum 16 px)
int32_t ScaleDimension(int32_t baseDim, uint32_t scalePercent);

// Feed real GPU execution time from Vulkan timestamps (preferred) or non-present frame render fallback.
void ReportGpuWorkNs(uint64_t durationNs);
void ReportFallbackRenderNs(uint64_t durationNs);

// Called once per TV swap at a clean frame boundary.
// Returns true if the active tier changed and VulkanRenderer should switch eligible 3D render targets.
bool EndOfFrameUpdate(uint32_t guestSwapInterval, bool smartPacer30Locked);

// Reset state on game start / shutdown / mode change
void Reset();
void NotifyNewGpuTarget();
bool ConsumePendingResync();

} // namespace LatteDRS
