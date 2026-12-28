// SPDX-FileCopyrightText: Copyright 2026 Eden Emulator Project
// SPDX-License-Identifier: GPL-3.0-or-later

#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/FrameGenVk.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/LosslessDll.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/LsfgChain.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/VulkanRenderer.h"
#include "Cafe/HW/Latte/Core/LatteOverlay.h"

#include <zerofg/zerofg.h>
#include <glslang/Public/ShaderLang.h>
#include <glslang/SPIRV/GlslangToSpv.h>

#include <algorithm>
#include <chrono>
#include <cmath>

namespace
{
	constexpr uint64 REQUIRED_FRAMES = 2;
	constexpr uint32 RECURRENCE_FRAMES = 2;

	std::atomic<sint32> s_runtimeStatus{static_cast<sint32>(FrameGenRuntimeStatus::Inactive)};
	std::atomic<bool> s_zeroFgActive{false};
	std::atomic<float> s_presentedFps{0.0f};
	std::chrono::steady_clock::time_point s_fpsWindowStart{};
	uint32 s_fpsWindowFrames{0};

	void SetRuntimeStatus(FrameGenRuntimeStatus status, bool zeroFg = false)
	{
		s_runtimeStatus.store(static_cast<sint32>(status), std::memory_order_relaxed);
		s_zeroFgActive.store(status == FrameGenRuntimeStatus::Active && zeroFg, std::memory_order_relaxed);
	}

	float ConfiguredFlowScale(uint32 sourceWidth, uint32 presentedWidth)
	{
		const sint32 percentage = FrameGenSettings::FlowScalePercentage();
		if (percentage != 0)
			return static_cast<float>(percentage) / 100.0f;
		if (sourceWidth == 0 || presentedWidth == 0)
			return 1.0f;
		constexpr float FLOW_SCALE_STEPS = 20.0f;
		const float ratio = static_cast<float>(sourceWidth) / static_cast<float>(presentedWidth);
		const float stepped = std::ceil(ratio * FLOW_SCALE_STEPS) / FLOW_SCALE_STEPS;
		return std::clamp(stepped, 0.25f, 1.0f);
	}

	VkImageMemoryBarrier MakeBarrier(VkImage image, VkAccessFlags srcAccess, VkAccessFlags dstAccess, VkImageLayout oldLayout, VkImageLayout newLayout)
	{
		VkImageMemoryBarrier barrier{};
		barrier.sType = VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER;
		barrier.srcAccessMask = srcAccess;
		barrier.dstAccessMask = dstAccess;
		barrier.oldLayout = oldLayout;
		barrier.newLayout = newLayout;
		barrier.srcQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
		barrier.dstQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
		barrier.image = image;
		barrier.subresourceRange = {VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1};
		return barrier;
	}

	void BlitImage(VkCommandBuffer cmd, VkImage src, VkExtent2D srcExtent, VkImage dst, VkExtent2D dstExtent)
	{
		VkImageBlit region{};
		region.srcSubresource = {VK_IMAGE_ASPECT_COLOR_BIT, 0, 0, 1};
		region.srcOffsets[1] = {static_cast<sint32>(srcExtent.width), static_cast<sint32>(srcExtent.height), 1};
		region.dstSubresource = {VK_IMAGE_ASPECT_COLOR_BIT, 0, 0, 1};
		region.dstOffsets[1] = {static_cast<sint32>(dstExtent.width), static_cast<sint32>(dstExtent.height), 1};
		const bool sameSize = srcExtent.width == dstExtent.width && srcExtent.height == dstExtent.height;
		vkCmdBlitImage(cmd, src, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, dst, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 1, &region, sameSize ? VK_FILTER_NEAREST : VK_FILTER_LINEAR);
	}

	void BlitToSwapchain(VkCommandBuffer cmd, LSFG::Image& source, VkImage swapchainImage, VkExtent2D swapchainExtent)
	{
		const std::array before{
			MakeBarrier(source.image, VK_ACCESS_SHADER_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_TRANSFER_READ_BIT, source.layout, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL),
			MakeBarrier(swapchainImage, 0, VK_ACCESS_TRANSFER_WRITE_BIT, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL),
		};
		vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT | VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
			0, 0, nullptr, 0, nullptr, static_cast<uint32>(before.size()), before.data());

		BlitImage(cmd, source.image, source.extent, swapchainImage, swapchainExtent);

		const std::array after{
			MakeBarrier(source.image, VK_ACCESS_TRANSFER_READ_BIT, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_SHADER_WRITE_BIT, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, VK_IMAGE_LAYOUT_GENERAL),
			MakeBarrier(swapchainImage, VK_ACCESS_TRANSFER_WRITE_BIT, 0, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR),
		};
		vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT,
			0, 0, nullptr, 0, nullptr, static_cast<uint32>(after.size()), after.data());
		source.layout = VK_IMAGE_LAYOUT_GENERAL;
	}

	void CaptureFromSwapchain(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D swapchainExtent, LSFG::Image& destination)
	{
		const std::array before{
			MakeBarrier(swapchainImage, VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_TRANSFER_READ_BIT, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL),
			MakeBarrier(destination.image, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_TRANSFER_READ_BIT, VK_ACCESS_TRANSFER_WRITE_BIT, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL),
		};
		vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT | VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
			0, 0, nullptr, 0, nullptr, static_cast<uint32>(before.size()), before.data());

		BlitImage(cmd, swapchainImage, swapchainExtent, destination.image, destination.extent);

		const std::array after{
			MakeBarrier(swapchainImage, VK_ACCESS_TRANSFER_READ_BIT, 0, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR),
			MakeBarrier(destination.image, VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_TRANSFER_READ_BIT, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_GENERAL),
		};
		vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT,
			0, 0, nullptr, 0, nullptr, static_cast<uint32>(after.size()), after.data());
		destination.layout = VK_IMAGE_LAYOUT_GENERAL;
	}

	// ZeroFG v1.3 Lite fallback compute shader (Vulkan 1.1 compatible, ported from DragonRage zerofg.frag).
	// Runs on older GPUs without Vulkan 1.3 + synchronization2 (e.g. Mali-G57 r40p0 / Adreno 610).
	static const char* kZeroFgLiteCompGlsl = R"(#version 450
layout(local_size_x = 8, local_size_y = 8, local_size_z = 1) in;
layout(set = 0, binding = 0) uniform sampler2D prevTex;
layout(set = 0, binding = 1) uniform sampler2D currTex;
layout(set = 0, binding = 2, rgba8) uniform writeonly image2D outImg;
layout(push_constant) uniform Params {
    vec4 p;       // x: phase t (0..1), y: profile (0 Perf, 1 Bal, 2 Qual), z: width, w: height
    vec4 invSize; // xy: 1/width, 1/height
} u;

const vec3 kW = vec3(0.32, 0.52, 0.16);

float match_cost(vec2 uv, vec2 disp, float pen) {
    vec2 uvA = clamp(uv - disp * 0.5, vec2(0.002), vec2(0.998));
    vec2 uvB = clamp(uv + disp * 0.5, vec2(0.002), vec2(0.998));
    return dot(abs(texture(prevTex, uvA).rgb - texture(currTex, uvB).rgb), kW) + pen;
}

void main() {
    ivec2 gid = ivec2(gl_GlobalInvocationID.xy);
    int W = int(u.p.z + 0.5);
    int H = int(u.p.w + 0.5);
    if (gid.x >= W || gid.y >= H) return;

    vec2 vUv = (vec2(gid) + 0.5) * u.invSize.xy;
    float t = u.p.x;
    vec3 cB0 = texture(currTex, vUv).rgb;
    if (t >= 0.995) {
        imageStore(outImg, gid, vec4(cB0, 1.0));
        return;
    }
    vec3 cA0 = texture(prevTex, vUv).rgb;
    float diff0 = dot(abs(cA0 - cB0), kW);

    // 1. Static pixel fast path
    if (diff0 < 0.018) {
        imageStore(outImg, gid, vec4(mix(cA0, cB0, t), 1.0));
        return;
    }
    // 2. HUD S.H.I.E.L.D. + local scene-cut guard
    if (((vUv.y < 0.19 || vUv.y > 0.88) && diff0 < 0.085) || diff0 > 0.50) {
        imageStore(outImg, gid, vec4(cB0, 1.0));
        return;
    }

    // 3. Motion R.A.N.G.E.: compact cache-friendly bidirectional search
    vec2 px = u.invSize.xy;
    vec2 bestV = vec2(0.0);
    float bestC = diff0;
    int prof = int(u.p.y + 0.5);

    vec2 r1 = px * 3.5;
    float c;
    c = match_cost(vUv, vec2( r1.x, 0.0), 0.007); if (c < bestC) { bestC = c; bestV = vec2( r1.x, 0.0); }
    c = match_cost(vUv, vec2(-r1.x, 0.0), 0.007); if (c < bestC) { bestC = c; bestV = vec2(-r1.x, 0.0); }
    c = match_cost(vUv, vec2(0.0,  r1.y), 0.007); if (c < bestC) { bestC = c; bestV = vec2(0.0,  r1.y); }
    c = match_cost(vUv, vec2(0.0, -r1.y), 0.007); if (c < bestC) { bestC = c; bestV = vec2(0.0, -r1.y); }

    if (prof >= 1) {
        vec2 r2 = px * 7.5;
        c = match_cost(vUv, vec2( r2.x,  r2.y), 0.013); if (c < bestC) { bestC = c; bestV = vec2( r2.x,  r2.y); }
        c = match_cost(vUv, vec2(-r2.x, -r2.y), 0.013); if (c < bestC) { bestC = c; bestV = vec2(-r2.x, -r2.y); }
        if (prof >= 2) {
            c = match_cost(vUv, vec2(-r2.x,  r2.y), 0.013); if (c < bestC) { bestC = c; bestV = vec2(-r2.x,  r2.y); }
            c = match_cost(vUv, vec2( r2.x, -r2.y), 0.013); if (c < bestC) { bestC = c; bestV = vec2( r2.x, -r2.y); }
        }
    }

    // 4. Clean S.C.O.U.T. + Phase Synthesis
    vec2 uvA = clamp(vUv - bestV * t, vec2(0.002), vec2(0.998));
    vec2 uvB = clamp(vUv + bestV * (1.0 - t), vec2(0.002), vec2(0.998));
    vec3 wA = texture(prevTex, uvA).rgb;
    vec3 wB = texture(currTex, uvB).rgb;

    float err = dot(abs(wA - wB), kW);
    float improve = diff0 - bestC;
    float trust = smoothstep(0.022, 0.075, improve) * (1.0 - smoothstep(0.045, 0.125, err));
    vec3 warped = mix(wA, wB, t);
    vec3 fallback = mix(mix(cA0, cB0, t), cB0, smoothstep(0.045, 0.13, diff0));
    imageStore(outImg, gid, vec4(mix(fallback, warped, trust), 1.0));
}
)";

	struct ZfgLitePushConstants
	{
		float p[4];
		float invSize[4];
	};

	bool CompileGlslComputeToSpv(const char* source, std::vector<uint32_t>& outSpv)
	{
		glslang::TShader shader(EShLangCompute);
		shader.setStrings(&source, 1);
		shader.setEnvInput(glslang::EShSourceGlsl, EShLangCompute, glslang::EShClientVulkan, 100);
		shader.setEnvClient(glslang::EShClientVulkan, glslang::EShTargetVulkan_1_1);
		shader.setEnvTarget(glslang::EShTargetSpv, glslang::EShTargetSpv_1_3);

		TBuiltInResource res{};
		res.maxComputeWorkGroupCountX = 65535;
		res.maxComputeWorkGroupCountY = 65535;
		res.maxComputeWorkGroupCountZ = 65535;
		res.maxComputeWorkGroupSizeX = 1024;
		res.maxComputeWorkGroupSizeY = 1024;
		res.maxComputeWorkGroupSizeZ = 64;
		res.maxComputeUniformComponents = 1024;
		res.maxComputeTextureImageUnits = 16;
		res.maxComputeImageUniforms = 8;
		res.maxComputeAtomicCounters = 8;
		res.maxComputeAtomicCounterBuffers = 1;
		res.limits.generalUniformIndexing = true;
		res.limits.generalVariableIndexing = true;
		res.limits.generalConstantMatrixVectorIndexing = true;

		if (!shader.parse(&res, 450, false, EShMsgDefault))
		{
			cemuLog_log(LogType::Force, "ZeroFG Lite shader parse failed: {}", shader.getInfoLog());
			return false;
		}
		glslang::TProgram program;
		program.addShader(&shader);
		if (!program.link(EShMsgDefault))
		{
			cemuLog_log(LogType::Force, "ZeroFG Lite shader link failed: {}", program.getInfoLog());
			return false;
		}
		glslang::GlslangToSpv(*program.getIntermediate(EShLangCompute), outSpv);
		return !outSpv.empty();
	}
}

FrameGenVk::FrameGenVk(VulkanRenderer* renderer, bool lsfgDeviceSupported, bool lsfgFeaturesEnabled, const ZeroFgDeviceCaps& zeroFgCaps)
	: m_renderer(renderer),
	  m_lsfgDeviceSupported(lsfgDeviceSupported),
	  m_lsfgFeaturesEnabled(lsfgDeviceSupported && lsfgFeaturesEnabled),
	  m_zfgCaps(zeroFgCaps),
	  m_dllChangeCounter(LosslessDll::GetChangeCounter())
{
	cemuLog_log(LogType::Force, "FrameGen: ZeroFG v1.3.0 ready (vkApi 0x{:X}, sync2 {}, subgroup {}, mali {}, turnip {}, fallback Vulkan 1.1 available)",
		m_zfgCaps.effectiveApiVersion, m_zfgCaps.synchronization2, m_zfgCaps.subgroupSize, m_zfgCaps.isMali, m_zfgCaps.isTurnip);
}

FrameGenVk::~FrameGenVk()
{
	ReleaseZeroFg();
	DestroyZfgLitePipeline();
	m_chain.reset();
	m_allocator.reset();
	m_shaders.reset();
	SetRuntimeStatus(FrameGenRuntimeStatus::Inactive, false);
	s_presentedFps.store(0.0f, std::memory_order_relaxed);
}

FrameGenRuntimeStatus FrameGenVk::GetRuntimeStatus()
{
	return static_cast<FrameGenRuntimeStatus>(s_runtimeStatus.load(std::memory_order_relaxed));
}

bool FrameGenVk::IsZeroFgActive()
{
	return s_zeroFgActive.load(std::memory_order_relaxed);
}

float FrameGenVk::GetPresentedFps()
{
	return s_presentedFps.load(std::memory_order_relaxed);
}

void FrameGenVk::RecordPresentedFrame()
{
	const auto now = std::chrono::steady_clock::now();
	if (s_fpsWindowStart.time_since_epoch().count() == 0)
	{
		s_fpsWindowStart = now;
		s_fpsWindowFrames = 1;
		return;
	}
	++s_fpsWindowFrames;
	const auto elapsedMs = std::chrono::duration_cast<std::chrono::milliseconds>(now - s_fpsWindowStart).count();
	if (elapsedMs >= 500)
	{
		const float fps = static_cast<float>(s_fpsWindowFrames) * 1000.0f / static_cast<float>(elapsedMs);
		s_presentedFps.store(fps, std::memory_order_relaxed);
		s_fpsWindowStart = now;
		s_fpsWindowFrames = 0;
	}
}

bool FrameGenVk::IsActive()
{
	if (!FrameGenSettings::IsEnabled())
		return false;

	if (FrameGenSettings::ActiveEngine() == FrameGenSettings::Engine::ZeroFG)
		return !m_zfgUnavailable;

	// Lossless Scaling engine
	if (!m_lsfgDeviceSupported)
	{
		SetRuntimeStatus(FrameGenRuntimeStatus::UnsupportedDevice, false);
		return false;
	}
	if (!m_lsfgFeaturesEnabled)
	{
		SetRuntimeStatus(FrameGenRuntimeStatus::RestartRequired, false);
		return false;
	}
	if (LosslessDll::GetChangeCounter() != m_dllChangeCounter)
		return true;
	return !m_lsfgUnavailable;
}

void FrameGenVk::SetUnavailable(FrameGenRuntimeStatus status, const char* message)
{
	if (FrameGenSettings::ActiveEngine() == FrameGenSettings::Engine::ZeroFG)
		m_zfgUnavailable = true;
	else
		m_lsfgUnavailable = true;
	SetRuntimeStatus(status, false);
	cemuLog_log(LogType::Force, "FrameGen: {}", message);
	LatteOverlay_pushNotification(message, 6000);
}

bool FrameGenVk::CreateZfgTarget(ZfgTarget& t, VkExtent2D extent, VkImageUsageFlags usage)
{
	DestroyZfgTarget(t);
	VkImageCreateInfo ci{};
	ci.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
	ci.imageType = VK_IMAGE_TYPE_2D;
	ci.format = VK_FORMAT_R8G8B8A8_UNORM;
	ci.extent = {extent.width, extent.height, 1};
	ci.mipLevels = 1;
	ci.arrayLayers = 1;
	ci.samples = VK_SAMPLE_COUNT_1_BIT;
	ci.tiling = VK_IMAGE_TILING_OPTIMAL;
	ci.usage = usage;
	ci.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
	ci.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
	if (vkCreateImage(m_renderer->GetLogicalDevice(), &ci, nullptr, &t.image) != VK_SUCCESS)
		return false;
	t.allocation = m_renderer->GetMemoryManager()->imageMemoryAllocate(t.image);
	if (!t.allocation)
	{
		vkDestroyImage(m_renderer->GetLogicalDevice(), t.image, nullptr);
		t.image = VK_NULL_HANDLE;
		return false;
	}
	VkImageViewCreateInfo vi{};
	vi.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
	vi.image = t.image;
	vi.viewType = VK_IMAGE_VIEW_TYPE_2D;
	vi.format = VK_FORMAT_R8G8B8A8_UNORM;
	vi.subresourceRange = {VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1};
	if (vkCreateImageView(m_renderer->GetLogicalDevice(), &vi, nullptr, &t.view) != VK_SUCCESS)
	{
		DestroyZfgTarget(t);
		return false;
	}
	t.layout = VK_IMAGE_LAYOUT_UNDEFINED;
	t.extent = extent;
	return true;
}

void FrameGenVk::DestroyZfgTarget(ZfgTarget& t)
{
	const VkDevice dev = m_renderer->GetLogicalDevice();
	if (t.view != VK_NULL_HANDLE)
	{
		vkDestroyImageView(dev, t.view, nullptr);
		t.view = VK_NULL_HANDLE;
	}
	if (t.image != VK_NULL_HANDLE)
	{
		vkDestroyImage(dev, t.image, nullptr);
		t.image = VK_NULL_HANDLE;
	}
	if (t.allocation)
	{
		m_renderer->GetMemoryManager()->imageMemoryFree(t.allocation);
		t.allocation = nullptr;
	}
	t.layout = VK_IMAGE_LAYOUT_UNDEFINED;
	t.extent = {};
}

bool FrameGenVk::EnsureZfgLitePipeline()
{
	if (m_zfgLitePipeline != VK_NULL_HANDLE)
		return true;
	const VkDevice dev = m_renderer->GetLogicalDevice();

	std::vector<uint32_t> spv;
	if (!CompileGlslComputeToSpv(kZeroFgLiteCompGlsl, spv))
		return false;

	VkShaderModuleCreateInfo smci{};
	smci.sType = VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO;
	smci.codeSize = spv.size() * sizeof(uint32_t);
	smci.pCode = spv.data();
	VkShaderModule shaderModule = VK_NULL_HANDLE;
	if (vkCreateShaderModule(dev, &smci, nullptr, &shaderModule) != VK_SUCCESS)
		return false;

	VkSamplerCreateInfo sci{};
	sci.sType = VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO;
	sci.magFilter = VK_FILTER_LINEAR;
	sci.minFilter = VK_FILTER_LINEAR;
	sci.addressModeU = VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;
	sci.addressModeV = VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;
	sci.addressModeW = VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;
	if (vkCreateSampler(dev, &sci, nullptr, &m_zfgLiteSampler) != VK_SUCCESS)
	{
		vkDestroyShaderModule(dev, shaderModule, nullptr);
		return false;
	}

	std::array<VkDescriptorSetLayoutBinding, 3> bindings{};
	bindings[0] = {0, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr};
	bindings[1] = {1, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr};
	bindings[2] = {2, VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr};
	VkDescriptorSetLayoutCreateInfo dslci{};
	dslci.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO;
	dslci.bindingCount = static_cast<uint32>(bindings.size());
	dslci.pBindings = bindings.data();
	if (vkCreateDescriptorSetLayout(dev, &dslci, nullptr, &m_zfgLiteDsLayout) != VK_SUCCESS)
	{
		vkDestroyShaderModule(dev, shaderModule, nullptr);
		DestroyZfgLitePipeline();
		return false;
	}

	VkPushConstantRange pcr{VK_SHADER_STAGE_COMPUTE_BIT, 0, sizeof(ZfgLitePushConstants)};
	VkPipelineLayoutCreateInfo plci{};
	plci.sType = VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO;
	plci.setLayoutCount = 1;
	plci.pSetLayouts = &m_zfgLiteDsLayout;
	plci.pushConstantRangeCount = 1;
	plci.pPushConstantRanges = &pcr;
	if (vkCreatePipelineLayout(dev, &plci, nullptr, &m_zfgLitePipeLayout) != VK_SUCCESS)
	{
		vkDestroyShaderModule(dev, shaderModule, nullptr);
		DestroyZfgLitePipeline();
		return false;
	}

	VkComputePipelineCreateInfo cpci{};
	cpci.sType = VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO;
	cpci.stage.sType = VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;
	cpci.stage.stage = VK_SHADER_STAGE_COMPUTE_BIT;
	cpci.stage.module = shaderModule;
	cpci.stage.pName = "main";
	cpci.layout = m_zfgLitePipeLayout;
	const VkResult pipeRes = vkCreateComputePipelines(dev, VK_NULL_HANDLE, 1, &cpci, nullptr, &m_zfgLitePipeline);
	vkDestroyShaderModule(dev, shaderModule, nullptr);
	if (pipeRes != VK_SUCCESS)
	{
		DestroyZfgLitePipeline();
		return false;
	}

	std::array<VkDescriptorPoolSize, 2> poolSizes{};
	poolSizes[0] = {VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, kZfgOutCount * 2};
	poolSizes[1] = {VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, kZfgOutCount};
	VkDescriptorPoolCreateInfo dpci{};
	dpci.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO;
	dpci.maxSets = kZfgOutCount;
	dpci.poolSizeCount = static_cast<uint32>(poolSizes.size());
	dpci.pPoolSizes = poolSizes.data();
	if (vkCreateDescriptorPool(dev, &dpci, nullptr, &m_zfgLiteDsPool) != VK_SUCCESS)
	{
		DestroyZfgLitePipeline();
		return false;
	}

	std::array<VkDescriptorSetLayout, kZfgOutCount> layouts;
	layouts.fill(m_zfgLiteDsLayout);
	VkDescriptorSetAllocateInfo dsai{};
	dsai.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO;
	dsai.descriptorPool = m_zfgLiteDsPool;
	dsai.descriptorSetCount = kZfgOutCount;
	dsai.pSetLayouts = layouts.data();
	if (vkAllocateDescriptorSets(dev, &dsai, m_zfgLiteDs.data()) != VK_SUCCESS)
	{
		DestroyZfgLitePipeline();
		return false;
	}
	return true;
}

void FrameGenVk::DestroyZfgLitePipeline()
{
	const VkDevice dev = m_renderer->GetLogicalDevice();
	if (m_zfgLiteDsPool != VK_NULL_HANDLE)
	{
		vkDestroyDescriptorPool(dev, m_zfgLiteDsPool, nullptr);
		m_zfgLiteDsPool = VK_NULL_HANDLE;
		m_zfgLiteDs.fill(VK_NULL_HANDLE);
	}
	if (m_zfgLitePipeline != VK_NULL_HANDLE)
	{
		vkDestroyPipeline(dev, m_zfgLitePipeline, nullptr);
		m_zfgLitePipeline = VK_NULL_HANDLE;
	}
	if (m_zfgLitePipeLayout != VK_NULL_HANDLE)
	{
		vkDestroyPipelineLayout(dev, m_zfgLitePipeLayout, nullptr);
		m_zfgLitePipeLayout = VK_NULL_HANDLE;
	}
	if (m_zfgLiteDsLayout != VK_NULL_HANDLE)
	{
		vkDestroyDescriptorSetLayout(dev, m_zfgLiteDsLayout, nullptr);
		m_zfgLiteDsLayout = VK_NULL_HANDLE;
	}
	if (m_zfgLiteSampler != VK_NULL_HANDLE)
	{
		vkDestroySampler(dev, m_zfgLiteSampler, nullptr);
		m_zfgLiteSampler = VK_NULL_HANDLE;
	}
}

void FrameGenVk::ReleaseZeroFg()
{
	if (m_zfgAllocated || m_zfgInterp)
	{
		m_renderer->WaitDeviceIdle();
		m_zfgInterp.reset();
		for (auto& t : m_zfgHist)
			DestroyZfgTarget(t);
		for (auto& t : m_zfgOut)
			DestroyZfgTarget(t);
		m_zfgAllocated = false;
	}
	m_zfgUsingLiteFallback = false;
	m_zfgWorkExtent = {};
	m_zfgHistIndex = 0;
	m_zfgPrevHistIndex = 0;
	m_zfgCurHistIndex = 0;
	m_zfgOutIndex = 0;
	m_zfgSequence = 0;
	m_zfgHasHistory = false;
}

bool FrameGenVk::EnsureZeroFg(VkExtent2D swapExtent)
{
	if (swapExtent.width < 16 || swapExtent.height < 16)
		return false;

	const sint32 maxH = FrameGenSettings::ZeroFgMaxHeight();
	VkExtent2D workExtent = swapExtent;
	if (maxH > 0 && workExtent.height > static_cast<uint32>(maxH))
	{
		workExtent.height = static_cast<uint32>(maxH) & ~1u;
		workExtent.width = std::max(16u, ((swapExtent.width * workExtent.height + swapExtent.height / 2) / swapExtent.height) & ~1u);
	}
	else
	{
		workExtent.width = std::max(16u, workExtent.width & ~1u);
		workExtent.height = std::max(16u, workExtent.height & ~1u);
	}

	const auto preset = FrameGenSettings::ZeroFgMode();
	const bool needRebuild = !m_zfgAllocated ||
		m_zfgWorkExtent.width != workExtent.width ||
		m_zfgWorkExtent.height != workExtent.height ||
		m_zfgBuiltPreset != preset;

	if (!needRebuild)
		return true;

	ReleaseZeroFg();

	const VkImageUsageFlags histUsage = VK_IMAGE_USAGE_SAMPLED_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT;
	const VkImageUsageFlags outUsage = histUsage | VK_IMAGE_USAGE_STORAGE_BIT;

	for (auto& t : m_zfgHist)
	{
		if (!CreateZfgTarget(t, workExtent, histUsage))
		{
			ReleaseZeroFg();
			SetUnavailable(FrameGenRuntimeStatus::InitFailed, "ZeroFG v1.3: Failed to allocate history images");
			return false;
		}
	}
	for (auto& t : m_zfgOut)
	{
		if (!CreateZfgTarget(t, workExtent, outUsage))
		{
			ReleaseZeroFg();
			SetUnavailable(FrameGenRuntimeStatus::InitFailed, "ZeroFG v1.3: Failed to allocate output images");
			return false;
		}
	}

	// Prefer full ZeroFG v1.3.0 when Vulkan 1.3 + synchronization2 are enabled
	const bool canUseFullZeroFg = (m_zfgCaps.effectiveApiVersion >= VK_API_VERSION_1_3) && m_zfgCaps.synchronization2 && vkGetInstanceProcAddr;
	if (canUseFullZeroFg)
	{
		zerofg::CreateInfo ci{};
		ci.vulkan.instance = m_renderer->GetVkInstance();
		ci.vulkan.physical_device = m_renderer->GetPhysicalDevice();
		ci.vulkan.device = m_renderer->GetLogicalDevice();
		ci.vulkan.get_instance_proc_addr = vkGetInstanceProcAddr;
		ci.mode = (preset == FrameGenSettings::ZeroFgPreset::ReallyZero) ? zerofg::Mode::kReallyZero : zerofg::Mode::kZero;
		if (preset == FrameGenSettings::ZeroFgPreset::ZeroLight)
			ci.zero_options |= zerofg::ZeroOption::kZeroLight;
		// X360-0471: Compat backend on Mali (0x13B5) and non-Turnip Qualcomm; Auto on Turnip
		const bool useCompat = m_zfgCaps.isMali || (m_zfgCaps.vendorId == 0x5143u && !m_zfgCaps.isTurnip);
		ci.backend = useCompat ? zerofg::Backend::kCompat : zerofg::Backend::kAuto;
		ci.frame_context_count = kZfgOutCount;
		ci.capabilities.effective_api_version = m_zfgCaps.effectiveApiVersion;
		ci.capabilities.synchronization2_enabled = m_zfgCaps.synchronization2;
		ci.capabilities.shader_storage_image_extended_formats_enabled = m_zfgCaps.shaderStorageImageExtendedFormats;
		ci.capabilities.maintenance4_supported = m_zfgCaps.maintenance4;
		ci.capabilities.maintenance4_enabled = m_zfgCaps.maintenance4;
		ci.capabilities.shader_int16_supported = m_zfgCaps.shaderInt16;
		ci.capabilities.shader_int16_enabled = m_zfgCaps.shaderInt16;
		ci.capabilities.subgroup_size_control_supported = m_zfgCaps.subgroupSizeControl;
		ci.capabilities.subgroup_size_control_enabled = m_zfgCaps.subgroupSizeControl;
		ci.capabilities.compute_full_subgroups_supported = m_zfgCaps.computeFullSubgroups;
		ci.capabilities.compute_full_subgroups_enabled = m_zfgCaps.computeFullSubgroups;
		ci.capabilities.subgroup_size = m_zfgCaps.subgroupSize;
		ci.capabilities.subgroup_supported_stages = m_zfgCaps.subgroupSupportedStages;
		ci.capabilities.subgroup_supported_operations = m_zfgCaps.subgroupSupportedOperations;

		zerofg::Status st = zerofg::Status::kSuccess;
		m_zfgInterp = zerofg::Interpolator::Create(ci, &st);
		if (m_zfgInterp && st == zerofg::Status::kSuccess)
		{
			st = m_zfgInterp->Resize(workExtent.width, workExtent.height, VK_FORMAT_R8G8B8A8_UNORM, VK_FORMAT_R8G8B8A8_UNORM);
			if (st == zerofg::Status::kSuccess)
			{
				m_zfgUsingLiteFallback = false;
				m_zfgAllocated = true;
				m_zfgWorkExtent = workExtent;
				m_zfgBuiltPreset = preset;
				cemuLog_log(LogType::Force, "ZeroFG v1.3.0: active at {}x{} (preset {}, backend {}, subgroup {})",
					workExtent.width, workExtent.height, static_cast<int>(preset), useCompat ? "compat" : "auto", m_zfgCaps.subgroupSize);
				return true;
			}
			cemuLog_log(LogType::Force, "ZeroFG v1.3.0: Resize failed ({}), falling back to Vulkan 1.1 Lite engine", static_cast<int>(st));
			m_zfgInterp.reset();
		}
		else
		{
			cemuLog_log(LogType::Force, "ZeroFG v1.3.0: Create failed ({}), falling back to Vulkan 1.1 Lite engine", static_cast<int>(st));
		}
	}

	// Vulkan 1.1 fallback (HUD S.H.I.E.L.D. / Motion R.A.N.G.E. / Clean S.C.O.U.T. compute shader)
	if (!EnsureZfgLitePipeline())
	{
		ReleaseZeroFg();
		SetUnavailable(FrameGenRuntimeStatus::InitFailed, "ZeroFG v1.3: Failed to initialize Vulkan compute pipeline");
		return false;
	}
	m_zfgUsingLiteFallback = true;
	m_zfgAllocated = true;
	m_zfgWorkExtent = workExtent;
	m_zfgBuiltPreset = preset;
	cemuLog_log(LogType::Force, "ZeroFG v1.3 Lite (Vulkan 1.1 fallback): active at {}x{} (preset {})",
		workExtent.width, workExtent.height, static_cast<int>(preset));
	return true;
}

void FrameGenVk::DispatchZfgLite(VkCommandBuffer cmd, const ZfgTarget& prev, const ZfgTarget& curr, ZfgTarget& out, float phase)
{
	const VkDevice dev = m_renderer->GetLogicalDevice();
	const uint32 slot = m_zfgOutIndex;

	// Transition output image to GENERAL for compute imageStore
	const VkImageMemoryBarrier toGeneral = MakeBarrier(
		out.image,
		VK_ACCESS_TRANSFER_READ_BIT | VK_ACCESS_SHADER_WRITE_BIT,
		VK_ACCESS_SHADER_WRITE_BIT,
		out.layout,
		VK_IMAGE_LAYOUT_GENERAL);
	vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT | VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT,
		0, 0, nullptr, 0, nullptr, 1, &toGeneral);
	out.layout = VK_IMAGE_LAYOUT_GENERAL;

	VkDescriptorImageInfo prevInfo{m_zfgLiteSampler, prev.view, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL};
	VkDescriptorImageInfo currInfo{m_zfgLiteSampler, curr.view, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL};
	VkDescriptorImageInfo outInfo{VK_NULL_HANDLE, out.view, VK_IMAGE_LAYOUT_GENERAL};
	std::array<VkWriteDescriptorSet, 3> writes{};
	writes[0] = {VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET, nullptr, m_zfgLiteDs[slot], 0, 0, 1, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &prevInfo, nullptr, nullptr};
	writes[1] = {VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET, nullptr, m_zfgLiteDs[slot], 1, 0, 1, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &currInfo, nullptr, nullptr};
	writes[2] = {VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET, nullptr, m_zfgLiteDs[slot], 2, 0, 1, VK_DESCRIPTOR_TYPE_STORAGE_IMAGE, &outInfo, nullptr, nullptr};
	vkUpdateDescriptorSets(dev, static_cast<uint32>(writes.size()), writes.data(), 0, nullptr);

	vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, m_zfgLitePipeline);
	vkCmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, m_zfgLitePipeLayout, 0, 1, &m_zfgLiteDs[slot], 0, nullptr);

	ZfgLitePushConstants pc{};
	pc.p[0] = phase;
	pc.p[1] = (m_zfgBuiltPreset == FrameGenSettings::ZeroFgPreset::Zero) ? 2.0f
		: (m_zfgBuiltPreset == FrameGenSettings::ZeroFgPreset::ZeroLight ? 1.0f : 0.0f);
	pc.p[2] = static_cast<float>(out.extent.width);
	pc.p[3] = static_cast<float>(out.extent.height);
	pc.invSize[0] = 1.0f / static_cast<float>(out.extent.width);
	pc.invSize[1] = 1.0f / static_cast<float>(out.extent.height);
	vkCmdPushConstants(cmd, m_zfgLitePipeLayout, VK_SHADER_STAGE_COMPUTE_BIT, 0, sizeof(pc), &pc);

	vkCmdDispatch(cmd, (out.extent.width + 7) / 8, (out.extent.height + 7) / 8, 1);
}

size_t FrameGenVk::ProcessZeroFg(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D extent)
{
	if (!EnsureZeroFg(extent))
		return 0;

	SetRuntimeStatus(FrameGenRuntimeStatus::Active, true);
	const FrameGenPlan plan = m_pacer.Plan(kZfgOutCount - 1);
	m_lastGenerations = plan.generations;

	const uint32 curIdx = m_zfgHistIndex;
	const uint32 prevIdx = (curIdx + kZfgHistCount - 1) % kZfgHistCount;
	m_zfgPrevHistIndex = prevIdx;
	m_zfgCurHistIndex = curIdx;
	m_zfgHistIndex = (curIdx + 1) % kZfgHistCount;

	ZfgTarget& dst = m_zfgHist[curIdx];
	const std::array before{
		MakeBarrier(swapchainImage, VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_TRANSFER_READ_BIT, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL),
		MakeBarrier(dst.image, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_TRANSFER_READ_BIT, VK_ACCESS_TRANSFER_WRITE_BIT, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL),
	};
	vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT | VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
		0, 0, nullptr, 0, nullptr, static_cast<uint32>(before.size()), before.data());

	BlitImage(cmd, swapchainImage, extent, dst.image, dst.extent);

	const std::array after{
		MakeBarrier(swapchainImage, VK_ACCESS_TRANSFER_READ_BIT, 0, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR),
		MakeBarrier(dst.image, VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_TRANSFER_READ_BIT, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL),
	};
	vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT,
		0, 0, nullptr, 0, nullptr, static_cast<uint32>(after.size()), after.data());
	dst.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;

	++m_zfgSequence;
	if (!m_zfgHasHistory)
	{
		m_zfgHasHistory = true;
		return 0;
	}
	return (plan.warm && plan.generations > 0) ? plan.generations : 0;
}

void FrameGenVk::PresentZeroFgGenerated(VkCommandBuffer cmd, size_t generation, VkImage swapchainImage, VkExtent2D swapchainExtent)
{
	const float phase = static_cast<float>(generation + 1) / static_cast<float>(m_lastGenerations + 1);
	ZfgTarget& prev = m_zfgHist[m_zfgPrevHistIndex];
	ZfgTarget& curr = m_zfgHist[m_zfgCurHistIndex];
	ZfgTarget& out = m_zfgOut[m_zfgOutIndex];

	if (!m_zfgUsingLiteFallback && m_zfgInterp)
	{
		// Ensure output image is in SHADER_READ_ONLY_OPTIMAL before ZeroFG v1.3.0 Interpolate()
		if (out.layout != VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL)
		{
			const VkImageMemoryBarrier toRead = MakeBarrier(
				out.image,
				VK_ACCESS_TRANSFER_READ_BIT | VK_ACCESS_SHADER_WRITE_BIT,
				VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_SHADER_WRITE_BIT,
				out.layout,
				VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
			vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT | VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT,
				0, 0, nullptr, 0, nullptr, 1, &toRead);
			out.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
		}
		auto makeZfgImg = [](const ZfgTarget& t, VkImageUsageFlags usage, uint64 seq) {
			zerofg::Image zi{};
			zi.image = t.image;
			zi.view = t.view;
			zi.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
			zi.format = VK_FORMAT_R8G8B8A8_UNORM;
			zi.width = t.extent.width;
			zi.height = t.extent.height;
			zi.usage = usage;
			zi.tiling = VK_IMAGE_TILING_OPTIMAL;
			zi.view_type = VK_IMAGE_VIEW_TYPE_2D;
			zi.creation_facts_known = true;
			zi.sequence = seq;
			return zi;
		};
		const VkImageUsageFlags histUsage = VK_IMAGE_USAGE_SAMPLED_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT;
		const VkImageUsageFlags outUsage = histUsage | VK_IMAGE_USAGE_STORAGE_BIT;
		const zerofg::Status st = m_zfgInterp->Interpolate(
			cmd,
			m_zfgOutIndex,
			makeZfgImg(prev, histUsage, m_zfgSequence - 1),
			makeZfgImg(curr, histUsage, m_zfgSequence),
			phase,
			makeZfgImg(out, outUsage, 0));
		if (st != zerofg::Status::kSuccess)
		{
			// Graceful fallback: present curr frame cleanly instead of garbage
			const std::array b{
				MakeBarrier(curr.image, VK_ACCESS_SHADER_READ_BIT, VK_ACCESS_TRANSFER_READ_BIT, curr.layout, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL),
				MakeBarrier(swapchainImage, 0, VK_ACCESS_TRANSFER_WRITE_BIT, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL),
			};
			vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT, 0, 0, nullptr, 0, nullptr, 2, b.data());
			BlitImage(cmd, curr.image, curr.extent, swapchainImage, swapchainExtent);
			const std::array a{
				MakeBarrier(curr.image, VK_ACCESS_TRANSFER_READ_BIT, VK_ACCESS_SHADER_READ_BIT, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL),
				MakeBarrier(swapchainImage, VK_ACCESS_TRANSFER_WRITE_BIT, 0, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR),
			};
			vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT, 0, 0, nullptr, 0, nullptr, 2, a.data());
			curr.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
			m_zfgOutIndex = (m_zfgOutIndex + 1) % kZfgOutCount;
			return;
		}
		out.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
	}
	else
	{
		DispatchZfgLite(cmd, prev, curr, out, phase);
	}

	// Blit generated output -> swapchain
	const std::array before{
		MakeBarrier(out.image, VK_ACCESS_SHADER_WRITE_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_TRANSFER_READ_BIT, out.layout, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL),
		MakeBarrier(swapchainImage, 0, VK_ACCESS_TRANSFER_WRITE_BIT, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL),
	};
	vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
		0, 0, nullptr, 0, nullptr, static_cast<uint32>(before.size()), before.data());

	BlitImage(cmd, out.image, out.extent, swapchainImage, swapchainExtent);

	const VkImageLayout postOutLayout = m_zfgUsingLiteFallback ? VK_IMAGE_LAYOUT_GENERAL : VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
	const std::array after{
		MakeBarrier(out.image, VK_ACCESS_TRANSFER_READ_BIT, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_SHADER_WRITE_BIT, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, postOutLayout),
		MakeBarrier(swapchainImage, VK_ACCESS_TRANSFER_WRITE_BIT, 0, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR),
	};
	vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT,
		0, 0, nullptr, 0, nullptr, static_cast<uint32>(after.size()), after.data());
	out.layout = postOutLayout;
	m_zfgOutIndex = (m_zfgOutIndex + 1) % kZfgOutCount;
}

void FrameGenVk::PresentZeroFgReal(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D swapchainExtent)
{
	ZfgTarget& curr = m_zfgHist[m_zfgCurHistIndex];
	const std::array before{
		MakeBarrier(curr.image, VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_TRANSFER_READ_BIT, curr.layout, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL),
		MakeBarrier(swapchainImage, 0, VK_ACCESS_TRANSFER_WRITE_BIT, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL),
	};
	vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_TRANSFER_BIT,
		0, 0, nullptr, 0, nullptr, static_cast<uint32>(before.size()), before.data());

	BlitImage(cmd, curr.image, curr.extent, swapchainImage, swapchainExtent);

	const std::array after{
		MakeBarrier(curr.image, VK_ACCESS_TRANSFER_READ_BIT, VK_ACCESS_SHADER_READ_BIT, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL),
		MakeBarrier(swapchainImage, VK_ACCESS_TRANSFER_WRITE_BIT, 0, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_PRESENT_SRC_KHR),
	};
	vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT | VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT,
		0, 0, nullptr, 0, nullptr, static_cast<uint32>(after.size()), after.data());
	curr.layout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
}

bool FrameGenVk::EnsureLsfgShaders()
{
	if (m_shaders)
		return true;
	if (LosslessDll::GetInstalledStatus() != LosslessDll::Status::Ok)
	{
		SetUnavailable(FrameGenRuntimeStatus::DllUnavailable, "Frame generation disabled: Lossless.dll is missing or invalid");
		return false;
	}
	auto shaders = std::make_unique<LSFG::Shaders>(m_renderer->GetLogicalDevice());
	if (!shaders->IsValid())
	{
		SetUnavailable(FrameGenRuntimeStatus::InitFailed, "Frame generation disabled: Failed to load the Lossless.dll shaders");
		return false;
	}
	m_shaders = std::move(shaders);
	return true;
}

void FrameGenVk::RebuildLsfg(VkExtent2D extent, float flowScale)
{
	ReleaseLsfg();

	m_allocator = std::make_unique<LSFG::Allocator>(m_renderer->GetLogicalDevice(), m_renderer->GetMemoryManager(), flowScale);
	m_chain = std::make_unique<LSFG::Chain>(*m_allocator, *m_shaders, extent, flowScale);
	if (m_allocator->HasFailed())
	{
		m_chain.reset();
		m_allocator.reset();
		SetUnavailable(FrameGenRuntimeStatus::InitFailed, "Frame generation disabled: Failed to create Vulkan resources");
		return;
	}

	cemuLog_log(LogType::Force, "FrameGen (LSFG): Created chain for {}x{} with flow scale {:.2f}", extent.width, extent.height, flowScale);
	m_builtExtent = extent;
	m_builtFlowScale = flowScale;
	m_frameCount = 0;
	m_warmStreak = 0;
}

void FrameGenVk::ReleaseLsfg()
{
	if (m_chain || m_allocator)
	{
		m_renderer->WaitDeviceIdle();
		m_chain.reset();
		m_allocator.reset();
	}
	m_warmStreak = 0;
	m_peakSourceWidth = 0;
}

void FrameGenVk::Release()
{
	ReleaseZeroFg();
	ReleaseLsfg();
	m_pacer.Reset();
	if (!m_lsfgUnavailable && !m_zfgUnavailable)
		SetRuntimeStatus(FrameGenRuntimeStatus::Inactive, false);
}

size_t FrameGenVk::ProcessFrame(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D extent, uint32 sourceWidth)
{
	if (swapchainImage == VK_NULL_HANDLE || extent.width == 0 || extent.height == 0)
		return 0;

	const uint32 dllChangeCounter = LosslessDll::GetChangeCounter();
	if (dllChangeCounter != m_dllChangeCounter)
	{
		m_dllChangeCounter = dllChangeCounter;
		m_lsfgUnavailable = false;
		ReleaseLsfg();
		m_shaders.reset();
	}

	if (!IsActive())
	{
		if (HasResources())
			Release();
		return 0;
	}

	if (FrameGenSettings::ActiveEngine() == FrameGenSettings::Engine::ZeroFG)
	{
		if (m_chain || m_allocator)
			ReleaseLsfg();
		m_lastUsedZeroFg = true;
		return ProcessZeroFg(cmd, swapchainImage, extent);
	}

	// Lossless Scaling engine
	if (m_zfgAllocated)
		ReleaseZeroFg();
	m_lastUsedZeroFg = false;

	if (!EnsureLsfgShaders())
		return 0;

	m_peakSourceWidth = std::max(m_peakSourceWidth, sourceWidth);
	const float flowScale = ConfiguredFlowScale(m_peakSourceWidth, extent.width);
	if (!m_chain || m_builtExtent.width != extent.width || m_builtExtent.height != extent.height || m_builtFlowScale != flowScale)
	{
		RebuildLsfg(extent, flowScale);
		if (!m_chain)
			return 0;
	}
	SetRuntimeStatus(FrameGenRuntimeStatus::Active, false);

	const FrameGenPlan plan = m_pacer.Plan(LSFG::MAX_GENERATIONS);
	const uint64 count = m_frameCount++;
	m_lastCount = count;
	m_lastGenerations = plan.generations;

	const bool warm = plan.warm && count + 1 >= REQUIRED_FRAMES;
	m_warmStreak = warm ? m_warmStreak + 1 : 0;
	const bool generated = warm && m_warmStreak >= RECURRENCE_FRAMES && plan.generations > 0;

	CaptureFromSwapchain(cmd, swapchainImage, extent, m_chain->Input(count));
	if (warm)
		m_chain->DispatchShared(cmd, count);

	return generated ? m_lastGenerations : 0;
}

void FrameGenVk::PresentGenerated(VkCommandBuffer cmd, size_t generation, VkImage swapchainImage, VkExtent2D swapchainExtent)
{
	if (m_lastUsedZeroFg)
	{
		PresentZeroFgGenerated(cmd, generation, swapchainImage, swapchainExtent);
		return;
	}
	m_chain->DispatchGeneration(cmd, m_lastCount, m_lastGenerations, generation);
	BlitToSwapchain(cmd, m_chain->Output(generation), swapchainImage, swapchainExtent);
}

void FrameGenVk::PresentReal(VkCommandBuffer cmd, VkImage swapchainImage, VkExtent2D swapchainExtent)
{
	if (m_lastUsedZeroFg)
	{
		PresentZeroFgReal(cmd, swapchainImage, swapchainExtent);
		return;
	}
	BlitToSwapchain(cmd, m_chain->Input(m_lastCount), swapchainImage, swapchainExtent);
}
