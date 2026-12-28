// SPDX-FileCopyrightText: Copyright 2026 Eden Emulator Project
// SPDX-License-Identifier: GPL-3.0-or-later

#pragma once

#include "Cafe/HW/Latte/Renderer/Vulkan/VulkanAPI.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/FrameGenPacer.h"

#include <array>
#include <memory>

class VulkanRenderer;
struct VkImageMemAllocation;

namespace LSFG
{
	class Allocator;
	class Chain;
	class Shaders;
}

namespace zerofg
{
	class Interpolator;
}

enum class FrameGenRuntimeStatus : sint32
{
	Inactive = 0, // disabled or no Vulkan renderer running
	Active = 1,
	UnsupportedDevice = 2, // missing required Vulkan features
	DllUnavailable = 3, // Lossless.dll missing or invalid (Lossless engine only)
	InitFailed = 4,
	RestartRequired = 5, // Lossless engine turned on while a game runs
};

struct ZeroFgDeviceCaps
{
	uint32_t vendorId{0};
	uint32_t effectiveApiVersion{VK_API_VERSION_1_1};
	bool isMali{false};
	bool isTurnip{false};
	bool synchronization2{false};
	bool maintenance4{false};
	bool shaderInt16{false};
	bool shaderStorageImageExtendedFormats{false};
	bool subgroupSizeControl{false};
	bool computeFullSubgroups{false};
	uint32_t subgroupSize{0};
	VkShaderStageFlags subgroupSupportedStages{0};
	VkSubgroupFeatureFlags subgroupSupportedOperations{0};
};

// Unified frame generation for the TV swapchain:
//  - Engine 0 (default): Built-in ZeroFG v1.3.0 (Vulkan 1.3 sync2 optical-flow engine with HUD S.H.I.E.L.D. /
//    Motion R.A.N.G.E. / Clean S.C.O.U.T. + automatic Vulkan 1.1 compute fallback for older GPUs). No DLL required!
//  - Engine 1: Lossless Scaling (user-supplied Lossless.dll).
class FrameGenVk
{
public:
	FrameGenVk(VulkanRenderer* renderer, bool lsfgDeviceSupported, bool lsfgFeaturesEnabled, const ZeroFgDeviceCaps& zeroFgCaps);
	~FrameGenVk();
	FrameGenVk(const FrameGenVk&) = delete;
	FrameGenVk& operator=(const FrameGenVk&) = delete;

	// true while frame generation is enabled and usable. Presentation is forced to FIFO in this state
	bool IsActive();

	// copies the finished frame out of the swapchain image and runs the shared optical flow passes
	// returns the number of generated frames that have to be presented before the real frame
	size_t ProcessFrame(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D extent, uint32 sourceWidth);
	void PresentGenerated(VkCommandBuffer cmd, size_t generation, VkImage swapchainImage, VkExtent2D swapchainExtent);
	void PresentReal(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D swapchainExtent);

	void Release();
	void SuspendAndDrain();
	void ResetHistoryAndResume();
	void NotifyPauseStateChanged(bool paused);
	bool HasResources() const { return m_chain || m_allocator || m_zfgAllocated; }

	static FrameGenRuntimeStatus GetRuntimeStatus();
	static bool IsZeroFgActive();
	static float GetPresentedFps();
	static void RecordPresentedFrame();

private:
	struct ZfgTarget
	{
		VkImage image{VK_NULL_HANDLE};
		VkImageView view{VK_NULL_HANDLE};
		VkFramebuffer framebuffer{VK_NULL_HANDLE};
		VkImageMemAllocation* allocation{nullptr};
		VkImageLayout layout{VK_IMAGE_LAYOUT_UNDEFINED};
		VkExtent2D extent{};
	};

	static constexpr uint32 kZfgHistCount = 4;
	static constexpr uint32 kZfgOutCount = 6;

	bool CreateZfgTarget(ZfgTarget& t, VkExtent2D extent, VkImageUsageFlags usage);
	void DestroyZfgTarget(ZfgTarget& t);
	void ReleaseZeroFg();
	bool EnsureZeroFg(VkExtent2D swapExtent);
	bool EnsureZfgLitePipeline();
	void DestroyZfgLitePipeline();
	size_t ProcessZeroFg(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D extent);
	void PresentZeroFgGenerated(VkCommandBuffer cmd, size_t generation, VkImage swapchainImage, VkExtent2D swapchainExtent);
	void PresentZeroFgReal(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D swapchainExtent);
	void DispatchZfgLite(VkCommandBuffer cmd, const ZfgTarget& prev, const ZfgTarget& curr, ZfgTarget& out, float phase);

	bool EnsureLsfgShaders();
	void RebuildLsfg(VkExtent2D extent, float flowScale);
	void ReleaseLsfg();
	void SetUnavailable(FrameGenRuntimeStatus status, const char* message);

	VulkanRenderer* m_renderer;
	bool m_lsfgDeviceSupported;
	bool m_lsfgFeaturesEnabled;
	ZeroFgDeviceCaps m_zfgCaps;
	bool m_lsfgUnavailable{false};
	bool m_zfgUnavailable{false};
	uint32 m_dllChangeCounter{0};

	// LSFG resources
	std::unique_ptr<LSFG::Shaders> m_shaders;
	std::unique_ptr<LSFG::Allocator> m_allocator;
	std::unique_ptr<LSFG::Chain> m_chain;
	VkExtent2D m_builtExtent{};
	float m_builtFlowScale{};
	uint32 m_peakSourceWidth{};
	uint64 m_frameCount{};
	uint64 m_lastCount{};
	uint32 m_warmStreak{};

	// ZeroFG v1.3.0 (+ Vulkan 1.1 Lite fallback) resources
	std::unique_ptr<zerofg::Interpolator> m_zfgInterp;
	bool m_zfgUsingLiteFallback{false};
	bool m_zfgAllocated{false};
	FrameGenSettings::ZeroFgPreset m_zfgBuiltPreset{FrameGenSettings::ZeroFgPreset::ReallyZero};
	FrameGenSettings::ZeroFgBackend m_zfgBuiltBackend{FrameGenSettings::ZeroFgBackend::Auto};
	VkExtent2D m_zfgWorkExtent{};
	std::array<ZfgTarget, kZfgHistCount> m_zfgHist{};
	std::array<ZfgTarget, kZfgOutCount> m_zfgOut{};
	std::array<uint64, kZfgOutCount> m_zfgOutCmdIds{};
	uint32 m_zfgHistIndex{0};
	uint32 m_zfgPrevHistIndex{0};
	uint32 m_zfgCurHistIndex{0};
	uint32 m_zfgOutIndex{0};
	uint64 m_zfgSequence{0};
	bool m_zfgHasHistory{false};
	bool m_zfgForceCut{true};
	bool m_zfgNextPairIsCut{true};
	std::atomic<bool> m_suspended{false};

	// Vulkan 1.1 ZeroFG Lite fullscreen-triangle graphics fallback pipeline (100% compatible with Adreno 610 / older Vulkan 1.1 GPUs)
	VkSampler m_zfgLiteSampler{VK_NULL_HANDLE};
	VkRenderPass m_zfgLiteRenderPass{VK_NULL_HANDLE};
	VkDescriptorSetLayout m_zfgLiteDsLayout{VK_NULL_HANDLE};
	VkPipelineLayout m_zfgLitePipeLayout{VK_NULL_HANDLE};
	VkPipeline m_zfgLitePipeline{VK_NULL_HANDLE};
	VkDescriptorPool m_zfgLiteDsPool{VK_NULL_HANDLE};
	std::array<VkDescriptorSet, kZfgOutCount> m_zfgLiteDs{};

	FrameGenPacer m_pacer;
	size_t m_lastGenerations{};
	bool m_lastUsedZeroFg{false};
};
