// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

#include "Cafe/SaveState/SaveState.h"
#include "Cafe/CafeSystem.h"
#include "Cafe/HW/MMU/MMU.h"
#include "Cafe/HW/Espresso/Recompiler/PPCRecompiler.h"
#include "Cafe/HW/Latte/Core/Latte.h"
#include "Cafe/HW/Latte/Core/LatteBufferCache.h"
#include "Cafe/HW/Latte/Core/LatteOverlay.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/VulkanRenderer.h"
#include "Cafe/OS/libs/snd_core/ax_internal.h"
#include "config/ActiveSettings.h"

#include <zstd.h>

#include <atomic>
#include <chrono>
#include <condition_variable>
#include <cstring>
#include <ctime>
#include <fstream>
#include <mutex>

#if defined(__linux__) || defined(__ANDROID__)
#include <sys/mman.h>
#include <unistd.h>
#endif

namespace SaveState
{
namespace
{
	constexpr uint32 kFsstMagic = 0x54535346u; // "FSST"
	constexpr uint32 kFsstVersion = 1u;
	constexpr uint32 kPageSize = 4096u;

	struct FsstHeader
	{
		uint32 magic{kFsstMagic};
		uint32 version{kFsstVersion};
		uint64 titleId{0};
		uint32 rpxHash{0};
		uint32 reserved0{0};
		uint64 timestampUnix{0};
		uint32 thumbSize{0};
		uint32 stateBlobSize{0};
		uint64 memCompressedSize{0};
		uint64 memUncompressedSize{0};
		uint32 memCrc32{0};
		uint32 stateCrc32{0};
	};
	static_assert(sizeof(FsstHeader) == 64);

	struct PendingRequest
	{
		enum class Kind { None, Save, Load } kind{Kind::None};
		int slot{0};
		std::vector<uint8> thumbPng;
		Result result{Result::Ok};
		bool completed{false};
	};

	std::mutex s_reqMutex;
	std::condition_variable s_reqCv;
	PendingRequest s_pending;
	std::atomic<bool> s_hasPending{false};
	std::atomic<uint64> s_lastDurationMs{0};

	uint32 UpdateCrc32(uint32 crc, const uint8* data, size_t len)
	{
		static uint32 table[256];
		static std::once_flag once;
		std::call_once(once, []() {
			for (uint32 i = 0; i < 256; ++i)
			{
				uint32 c = i;
				for (int j = 0; j < 8; ++j)
					c = (c & 1u) ? (0xEDB88320u ^ (c >> 1)) : (c >> 1);
				table[i] = c;
			}
		});
		for (size_t i = 0; i < len; ++i)
			crc = table[(crc ^ data[i]) & 0xFFu] ^ (crc >> 8);
		return crc;
	}

	uint32 ComputeCrc32(const uint8* data, size_t len)
	{
		return UpdateCrc32(0xFFFFFFFFu, data, len) ^ 0xFFFFFFFFu;
	}

	constexpr size_t kStreamChunkBytes = 4 * 1024 * 1024; // 4 MB streaming chunks (safe on 4 GB RAM devices like Mi A3)

	fs::path GetTitleStateDir(TitleId titleId)
	{
		return ActiveSettings::GetUserDataPath(fmt::format("saveStates/{:016x}", static_cast<uint64>(titleId)));
	}

	fs::path GetSlotPath(TitleId titleId, int slot)
	{
		const fs::path dir = GetTitleStateDir(titleId);
		if (slot == kUndoSlot)
			return dir / "undo.fsst";
		return dir / fmt::format("slot_{}.fsst", slot);
	}

	bool IsPageAllZero(const uint8* page)
	{
		const uint64* p = reinterpret_cast<const uint64*>(page);
		uint64 acc = 0;
		for (size_t i = 0; i < kPageSize / sizeof(uint64); ++i)
		{
			acc |= p[i];
			if (acc != 0)
				return false;
		}
		return true;
	}

	bool ShouldIncludeRange(const MMURange* r)
	{
		if (!r || !r->isMapped() || r->getSize() == 0)
			return false;
		// Skip read-only trampoline/text areas only? No: include writable runtime areas + code cave/low0;
		// skip TEXT_AREA / TRAMPOLINE_AREA / RPLLOADER since those are immutable loaded RPX/RPL code (verified by rpxHash!)
		switch (r->areaId)
		{
		case MMU_MEM_AREA_ID::MEM2_DATA:
		case MMU_MEM_AREA_ID::MEM1:
		case MMU_MEM_AREA_ID::FGBUCKET:
		case MMU_MEM_AREA_ID::TILING_APERATURE:
		case MMU_MEM_AREA_ID::OVERLAY:
		case MMU_MEM_AREA_ID::CEMU_PRIVATE:
		case MMU_MEM_AREA_ID::IOSU_PRIVATE:
		case MMU_MEM_AREA_ID::SHAREDDATA:
		case MMU_MEM_AREA_ID::CODE_LOW0:
		case MMU_MEM_AREA_ID::CODE_CAVE:
		case MMU_MEM_AREA_ID::CPU_LC0:
		case MMU_MEM_AREA_ID::CPU_LC1:
		case MMU_MEM_AREA_ID::CPU_LC2:
		case MMU_MEM_AREA_ID::CPU_PER_CORE:
			return true;
		default:
			return false;
		}
	}

	// Compact binary blob writer/reader
	struct ByteWriter
	{
		std::vector<uint8> buf;
		template<typename T>
		void WritePod(const T& v)
		{
			const size_t pos = buf.size();
			buf.resize(pos + sizeof(T));
			std::memcpy(buf.data() + pos, &v, sizeof(T));
		}
		void WriteBytes(const void* data, size_t len)
		{
			const size_t pos = buf.size();
			buf.resize(pos + len);
			std::memcpy(buf.data() + pos, data, len);
		}
	};

	struct ByteReader
	{
		const uint8* data{nullptr};
		size_t size{0};
		size_t pos{0};
		template<typename T>
		bool ReadPod(T& out)
		{
			if (pos + sizeof(T) > size)
				return false;
			std::memcpy(&out, data + pos, sizeof(T));
			pos += sizeof(T);
			return true;
		}
		bool ReadBytes(void* out, size_t len)
		{
			if (pos + len > size)
				return false;
			std::memcpy(out, data + pos, len);
			pos += len;
			return true;
		}
	};

	void SerializeStateBlob(ByteWriter& out)
	{
		// 1. Guest clock
		const uint64 ppcTick = PPCTimer_GetTickSummary();
		out.WritePod(ppcTick);

		// 2. Latte GPU registers & state
		out.WritePod(LatteGPUState.contextControl0);
		out.WritePod(LatteGPUState.contextControl1);
		out.WritePod(LatteGPUState.frameCounter);
		out.WritePod(LatteGPUState.flipCounter);
		out.WritePod(LatteGPUState.drawCallCounter);
		const uint64 flipReq = LatteGPUState.flipRequestCount.load(std::memory_order_relaxed);
		out.WritePod(flipReq);
		out.WritePod(LatteGPUState.sharedAreaAddr);
		out.WritePod(LatteGPUState.tvBufferUsesSRGB);
		out.WritePod(LatteGPUState.drcBufferUsesSRGB);
		out.WritePod(LatteGPUState.tvGamma);
		out.WritePod(LatteGPUState.drcGamma);
		out.WriteBytes(LatteGPUState.contextRegister, sizeof(LatteGPUState.contextRegister));
		out.WriteBytes(LatteGPUState.contextRegisterShadowAddr, sizeof(LatteGPUState.contextRegisterShadowAddr));

		// 3. coreinit scheduler active threads + oneShotSleep flags
		std::vector<coreinit::SaveStateThreadMeta> threads;
		coreinit::SaveState_CaptureScheduler(threads);
		const uint32 threadCount = static_cast<uint32>(threads.size());
		out.WritePod(threadCount);
		if (threadCount > 0)
			out.WriteBytes(threads.data(), threads.size() * sizeof(coreinit::SaveStateThreadMeta));

		// 4. coreinit active alarms
		std::vector<coreinit::SaveStateAlarmMeta> alarms;
		coreinit::SaveState_CaptureAlarms(alarms);
		const uint32 alarmCount = static_cast<uint32>(alarms.size());
		out.WritePod(alarmCount);
		if (alarmCount > 0)
			out.WriteBytes(alarms.data(), alarms.size() * sizeof(coreinit::SaveStateAlarmMeta));

		// 5. GX2 command buffer host pointer state (as guest MPTRs)
		GX2::SaveStateCommandBlob gx2Cmd{};
		GX2::SaveState_CaptureCommandState(gx2Cmd);
		out.WritePod(gx2Cmd);

		// 6. TCL retire marker & pending PM4 ring words
		uint64 tclRetireMarker = 0;
		std::vector<uint32> tclRingWords;
		TCL::SaveState_CaptureState(tclRetireMarker, tclRingWords);
		out.WritePod(tclRetireMarker);
		const uint32 tclWordCount = static_cast<uint32>(tclRingWords.size());
		out.WritePod(tclWordCount);
		if (tclWordCount > 0)
			out.WriteBytes(tclRingWords.data(), tclRingWords.size() * sizeof(uint32));

		// 7. coreinit Locked Cache host state (LCIsEnabled, lcCacheMask, lcAllocatedBlocks)
		coreinit::SaveStateLockedCacheBlob lcBlob{};
		coreinit::SaveState_CaptureLockedCache(lcBlob);
		out.WritePod(lcBlob);
	}

	bool DeserializeStateBlob(const std::vector<uint8>& blob)
	{
		ByteReader in{blob.data(), blob.size(), 0};

		uint64 ppcTick = 0;
		if (!in.ReadPod(ppcTick))
			return false;
		PPCTimer_SetTickSummary(ppcTick);

		uint64 flipReq = 0;
		if (!in.ReadPod(LatteGPUState.contextControl0) ||
			!in.ReadPod(LatteGPUState.contextControl1) ||
			!in.ReadPod(LatteGPUState.frameCounter) ||
			!in.ReadPod(LatteGPUState.flipCounter) ||
			!in.ReadPod(LatteGPUState.drawCallCounter) ||
			!in.ReadPod(flipReq) ||
			!in.ReadPod(LatteGPUState.sharedAreaAddr) ||
			!in.ReadPod(LatteGPUState.tvBufferUsesSRGB) ||
			!in.ReadPod(LatteGPUState.drcBufferUsesSRGB) ||
			!in.ReadPod(LatteGPUState.tvGamma) ||
			!in.ReadPod(LatteGPUState.drcGamma) ||
			!in.ReadBytes(LatteGPUState.contextRegister, sizeof(LatteGPUState.contextRegister)) ||
			!in.ReadBytes(LatteGPUState.contextRegisterShadowAddr, sizeof(LatteGPUState.contextRegisterShadowAddr)))
			return false;
		LatteGPUState.flipRequestCount.store(flipReq, std::memory_order_relaxed);
		if (LatteGPUState.sharedAreaAddr != MPTR_NULL)
			LatteGPUState.sharedArea = reinterpret_cast<gx2GPUSharedArea_t*>(memory_getPointerFromVirtualOffsetAllowNull(LatteGPUState.sharedAreaAddr));

		uint32 threadCount = 0;
		if (!in.ReadPod(threadCount) || threadCount > 256)
			return false;
		std::vector<coreinit::SaveStateThreadMeta> threads(threadCount);
		if (threadCount > 0 && !in.ReadBytes(threads.data(), threadCount * sizeof(coreinit::SaveStateThreadMeta)))
			return false;

		uint32 alarmCount = 0;
		if (!in.ReadPod(alarmCount) || alarmCount > 4096)
			return false;
		std::vector<coreinit::SaveStateAlarmMeta> alarms(alarmCount);
		if (alarmCount > 0 && !in.ReadBytes(alarms.data(), alarmCount * sizeof(coreinit::SaveStateAlarmMeta)))
			return false;

		GX2::SaveStateCommandBlob gx2Cmd{};
		if (!in.ReadPod(gx2Cmd))
			return false;

		uint64 tclRetireMarker = 0;
		uint32 tclWordCount = 0;
		if (!in.ReadPod(tclRetireMarker) || !in.ReadPod(tclWordCount) || tclWordCount > 8192)
			return false;
		std::vector<uint32> tclRingWords(tclWordCount);
		if (tclWordCount > 0 && !in.ReadBytes(tclRingWords.data(), tclWordCount * sizeof(uint32)))
			return false;

		coreinit::SaveStateLockedCacheBlob lcBlob{};
		if (!in.ReadPod(lcBlob))
			return false;

		coreinit::SaveState_RestoreScheduler(threads);
		coreinit::SaveState_RestoreAlarms(alarms);
		coreinit::SaveState_RestoreLockedCache(lcBlob);
		GX2::SaveState_RestoreCommandState(gx2Cmd);
		TCL::SaveState_RestoreState(tclRetireMarker, tclRingWords);
		return true;
	}

	// Stream sparse non-zero 4 KB pages directly through ZSTD_CCtx into ofs in 4 MB chunks.
	// Peak extra RAM is < 10 MB (safe on 4 GB devices like Xiaomi Mi A3 without triggering Android lmkd).
	// Wire format is 100% identical to FSST v1: [uint32 totalRuns] followed by runs of [uint32 addr][uint32 pages][bytes].
	struct SparseRunDesc
	{
		uint32 guestAddr;
		uint32 pageCount;
		const uint8* hostPtr;
	};

	bool StreamCaptureGuestMemoryToZstd(std::ofstream& ofs, uint64& outCompressedSize, uint64& outUncompressedSize, uint32& outCompressedCrc32)
	{
		outCompressedSize = 0;
		outUncompressedSize = 0;
		outCompressedCrc32 = 0;

		std::vector<SparseRunDesc> runs;
		runs.reserve(4096);

		const auto ranges = memory_getMMURanges();
		std::vector<unsigned char> residency;
		for (MMURange* r : ranges)
		{
			if (!ShouldIncludeRange(r))
				continue;
			const uint32 baseAddr = r->getBase();
			const uint32 size = r->getSize();
			uint8* basePtr = r->getPtr();
			const uint32 numPages = size / kPageSize;
			if (numPages == 0)
				continue;

			bool hasMincore = false;
#if defined(__linux__) || defined(__ANDROID__)
			residency.assign(numPages, 0);
			if (mincore(basePtr, size, residency.data()) == 0)
				hasMincore = true;
#endif
			uint32 p = 0;
			while (p < numPages)
			{
				while (p < numPages)
				{
					if (hasMincore && (residency[p] & 1u) == 0)
					{
						++p;
						continue;
					}
					if (IsPageAllZero(basePtr + static_cast<size_t>(p) * kPageSize))
					{
						++p;
						continue;
					}
					break;
				}
				if (p >= numPages)
					break;

				const uint32 runStart = p;
				++p;
				while (p < numPages)
				{
					if (hasMincore && (residency[p] & 1u) == 0)
						break;
					if (IsPageAllZero(basePtr + static_cast<size_t>(p) * kPageSize))
						break;
					++p;
				}
				const uint32 runPages = p - runStart;
				runs.push_back({baseAddr + runStart * kPageSize, runPages, basePtr + static_cast<size_t>(runStart) * kPageSize});
			}
		}

		ZSTD_CCtx* cctx = ZSTD_createCCtx();
		if (!cctx)
			return false;
		ZSTD_CCtx_setParameter(cctx, ZSTD_c_compressionLevel, 1);

		std::vector<uint8> outBuf(kStreamChunkBytes);
		uint32 crcState = 0xFFFFFFFFu;
		bool ok = true;

		auto feedBytes = [&](const void* src, size_t len, ZSTD_EndDirective mode) -> bool {
			ZSTD_inBuffer input{src, len, 0};
			while (true)
			{
				ZSTD_outBuffer output{outBuf.data(), outBuf.size(), 0};
				const size_t ret = ZSTD_compressStream2(cctx, &output, &input, mode);
				if (ZSTD_isError(ret))
				{
					cemuLog_log(LogType::Force, "SaveState: zstd stream compress failed: {}", ZSTD_getErrorName(ret));
					return false;
				}
				if (output.pos > 0)
				{
					ofs.write(reinterpret_cast<const char*>(outBuf.data()), static_cast<std::streamsize>(output.pos));
					if (!ofs.good())
						return false;
					crcState = UpdateCrc32(crcState, outBuf.data(), output.pos);
					outCompressedSize += output.pos;
				}
				if (mode == ZSTD_e_continue)
				{
					if (input.pos >= input.size)
						break;
				}
				else
				{
					if (ret == 0)
						break;
				}
			}
			outUncompressedSize += len;
			return true;
		};

		const uint32 totalRuns = static_cast<uint32>(runs.size());
		ok = feedBytes(&totalRuns, sizeof(totalRuns), ZSTD_e_continue);
		for (size_t i = 0; ok && i < runs.size(); ++i)
		{
			const uint32 runHdr[2] = {runs[i].guestAddr, runs[i].pageCount};
			ok = feedBytes(runHdr, sizeof(runHdr), ZSTD_e_continue);
			if (!ok)
				break;
			const size_t totalRunBytes = static_cast<size_t>(runs[i].pageCount) * kPageSize;
			size_t off = 0;
			while (ok && off < totalRunBytes)
			{
				const size_t chunk = std::min(totalRunBytes - off, kStreamChunkBytes);
				ok = feedBytes(runs[i].hostPtr + off, chunk, ZSTD_e_continue);
				off += chunk;
			}
		}
		if (ok)
			ok = feedBytes(nullptr, 0, ZSTD_e_end);

		ZSTD_freeCCtx(cctx);
		outCompressedCrc32 = crcState ^ 0xFFFFFFFFu;
		return ok;
	}

	// Stream-decompress FSST v1 sparse memory straight from ifs into guest MMU ranges using 4 MB buffers (< 10 MB RAM).
	bool StreamRestoreGuestMemoryFromZstd(std::ifstream& ifs, uint64 compressedSize, uint64 expectedUncompressedSize)
	{
		ZSTD_DCtx* dctx = ZSTD_createDCtx();
		if (!dctx)
			return false;

		// Lazily zero all included writable ranges without faulting untouched pages
		const auto ranges = memory_getMMURanges();
		for (MMURange* r : ranges)
		{
			if (!ShouldIncludeRange(r))
				continue;
			memory_setLazy(r->getPtr(), 0, r->getSize());
		}

		std::vector<uint8> inBuf(kStreamChunkBytes);
		std::vector<uint8> outBuf(kStreamChunkBytes);
		uint64 compressedRemaining = compressedSize;
		uint64 totalDecompressed = 0;
		ZSTD_inBuffer zIn{inBuf.data(), 0, 0};
		size_t outPos = 0;
		size_t outLen = 0;
		bool zstdDone = false;

		auto readDecompressed = [&](uint8* dst, size_t need) -> bool {
			while (need > 0)
			{
				if (outPos < outLen)
				{
					const size_t avail = std::min(need, outLen - outPos);
					std::memcpy(dst, outBuf.data() + outPos, avail);
					dst += avail;
					outPos += avail;
					need -= avail;
					continue;
				}
				if (zstdDone)
					return false;
				if (zIn.pos >= zIn.size)
				{
					if (compressedRemaining == 0)
						return false;
					const size_t toRead = static_cast<size_t>(std::min<uint64>(compressedRemaining, inBuf.size()));
					ifs.read(reinterpret_cast<char*>(inBuf.data()), static_cast<std::streamsize>(toRead));
					if (!ifs.good())
						return false;
					compressedRemaining -= toRead;
					zIn = {inBuf.data(), toRead, 0};
				}
				ZSTD_outBuffer zOut{outBuf.data(), outBuf.size(), 0};
				const size_t ret = ZSTD_decompressStream(dctx, &zOut, &zIn);
				if (ZSTD_isError(ret))
				{
					cemuLog_log(LogType::Force, "SaveState: zstd stream decompress failed: {}", ZSTD_getErrorName(ret));
					return false;
				}
				outPos = 0;
				outLen = zOut.pos;
				totalDecompressed += zOut.pos;
				if (ret == 0)
					zstdDone = true;
			}
			return true;
		};

		bool ok = true;
		uint32 totalRuns = 0;
		if (!readDecompressed(reinterpret_cast<uint8*>(&totalRuns), sizeof(totalRuns)))
			ok = false;

		for (uint32 i = 0; ok && i < totalRuns; ++i)
		{
			uint32 runHdr[2]{};
			if (!readDecompressed(reinterpret_cast<uint8*>(runHdr), sizeof(runHdr)))
			{
				ok = false;
				break;
			}
			const uint32 runAddr = runHdr[0];
			const uint32 runPages = runHdr[1];
			const size_t byteLen = static_cast<size_t>(runPages) * kPageSize;
			MMURange* r = memory_getMMURangeByAddress(runAddr);
			if (!r || !r->isMapped() || (static_cast<uint64>(runAddr) + byteLen) > r->getEnd())
			{
				ok = false;
				break;
			}
			uint8* dst = memory_getPointerFromVirtualOffset(runAddr);
			if (!readDecompressed(dst, byteLen))
			{
				ok = false;
				break;
			}
			if (r->areaId == MMU_MEM_AREA_ID::CODE_LOW0 || r->areaId == MMU_MEM_AREA_ID::CODE_CAVE)
				PPCRecompiler_invalidateRange(runAddr, runAddr + static_cast<uint32>(byteLen));
		}

		ZSTD_freeDCtx(dctx);
		return ok && totalDecompressed == expectedUncompressedSize;
	}

	Result ExecuteSaveLocked(int slot, const std::vector<uint8>& thumbPng, bool notifyUser)
	{
		const auto t0 = std::chrono::steady_clock::now();
		if (!CafeSystem::IsTitleRunning())
			return Result::NotRunning;
		if (slot < kUndoSlot || slot >= kNumSlots)
			return Result::InvalidSlot;

		const TitleId titleId = CafeSystem::GetForegroundTitleId();
		const uint32 rpxHash = CafeSystem::GetRPXHashUpdated();

		if (auto* vkr = VulkanRenderer::GetInstance())
			vkr->SuspendFrameGenForStateOp();

		if (!coreinit::SaveState_FreezeCores(1500))
		{
			cemuLog_log(LogType::Force, "SaveState: timed out waiting for PPC cores to freeze");
			if (auto* vkr = VulkanRenderer::GetInstance())
				vkr->ResumeFrameGenAfterStateOp();
			return Result::FreezeTimeout;
		}

		if (auto* vkr = VulkanRenderer::GetInstance())
		{
			vkr->SubmitCommandBuffer();
			vkr->WaitDeviceIdle();
		}

		const bool wasPaused = coreinit::SaveState_IsMenuPaused();
		if (wasPaused)
			coreinit::SaveState_AdjustMenuPauseSuspend(-1);

		ByteWriter stateBlob;
		SerializeStateBlob(stateBlob);

		if (wasPaused)
			coreinit::SaveState_AdjustMenuPauseSuspend(+1);

		const fs::path finalPath = GetSlotPath(titleId, slot);
		const fs::path tmpPath = finalPath.string() + ".tmp";
		std::error_code ec;
		fs::create_directories(finalPath.parent_path(), ec);

		FsstHeader hdr{};
		hdr.titleId = static_cast<uint64>(titleId);
		hdr.rpxHash = rpxHash;
		hdr.timestampUnix = static_cast<uint64>(std::time(nullptr));
		hdr.thumbSize = static_cast<uint32>(thumbPng.size());
		hdr.stateBlobSize = static_cast<uint32>(stateBlob.buf.size());
		hdr.stateCrc32 = ComputeCrc32(stateBlob.buf.data(), stateBlob.buf.size());

		bool streamOk = false;
		{
			std::ofstream ofs(tmpPath, std::ios::binary | std::ios::trunc);
			if (ofs)
			{
				// Write placeholder header, thumbnail, stateBlob, then stream-compress guest RAM in 4 MB chunks
				ofs.write(reinterpret_cast<const char*>(&hdr), sizeof(hdr));
				if (!thumbPng.empty())
					ofs.write(reinterpret_cast<const char*>(thumbPng.data()), static_cast<std::streamsize>(thumbPng.size()));
				ofs.write(reinterpret_cast<const char*>(stateBlob.buf.data()), static_cast<std::streamsize>(stateBlob.buf.size()));
				if (ofs.good())
				{
					streamOk = StreamCaptureGuestMemoryToZstd(ofs, hdr.memCompressedSize, hdr.memUncompressedSize, hdr.memCrc32);
					if (streamOk)
					{
						ofs.seekp(0, std::ios::beg);
						ofs.write(reinterpret_cast<const char*>(&hdr), sizeof(hdr));
						ofs.flush();
						streamOk = ofs.good();
					}
				}
			}
		}

		coreinit::SaveState_ThawCores();
		if (auto* vkr = VulkanRenderer::GetInstance())
			vkr->ResumeFrameGenAfterStateOp();

		if (!streamOk)
		{
			fs::remove(tmpPath, ec);
			return Result::IoError;
		}
		fs::rename(tmpPath, finalPath, ec);
		if (ec)
		{
			fs::remove(tmpPath, ec);
			return Result::IoError;
		}

		const uint64 elapsedMs = static_cast<uint64>(
			std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now() - t0).count());
		s_lastDurationMs.store(elapsedMs, std::memory_order_relaxed);
		cemuLog_log(LogType::Force, "SaveState: saved slot {} ({:.1f} MB raw -> {:.1f} MB zstd, 4MB stream) in {} ms",
			slot, hdr.memUncompressedSize / (1024.0 * 1024.0), hdr.memCompressedSize / (1024.0 * 1024.0), elapsedMs);
		if (notifyUser && slot >= 0)
			LatteOverlay_pushNotification(fmt::format("State saved to Slot {}", slot + 1), 2500);
		return Result::Ok;
	}

	Result ExecuteLoadLocked(int slot)
	{
		const auto t0 = std::chrono::steady_clock::now();
		if (!CafeSystem::IsTitleRunning())
			return Result::NotRunning;
		if (slot < kUndoSlot || slot >= kNumSlots)
			return Result::InvalidSlot;

		const TitleId titleId = CafeSystem::GetForegroundTitleId();
		const uint32 rpxHash = CafeSystem::GetRPXHashUpdated();
		const fs::path path = GetSlotPath(titleId, slot);

		std::ifstream ifs(path, std::ios::binary);
		if (!ifs)
			return Result::FileNotFound;

		FsstHeader hdr{};
		ifs.read(reinterpret_cast<char*>(&hdr), sizeof(hdr));
		if (!ifs.good() || hdr.magic != kFsstMagic || hdr.version != kFsstVersion)
			return Result::CorruptHeader;
		if (hdr.titleId != static_cast<uint64>(titleId))
			return Result::TitleMismatch;
		if (hdr.rpxHash != rpxHash)
			return Result::RpxMismatch;

		// Skip thumbnail bytes
		if (hdr.thumbSize > 0)
			ifs.seekg(static_cast<std::streamoff>(hdr.thumbSize), std::ios::cur);

		std::vector<uint8> stateBlob(hdr.stateBlobSize);
		if (hdr.stateBlobSize > 0)
			ifs.read(reinterpret_cast<char*>(stateBlob.data()), static_cast<std::streamsize>(hdr.stateBlobSize));
		if (!ifs.good() || ComputeCrc32(stateBlob.data(), stateBlob.size()) != hdr.stateCrc32)
			return Result::CorruptHeader;

		// Stream-verify compressed payload CRC32 in 4 MB chunks (no huge allocation!)
		const std::streampos memStreamPos = ifs.tellg();
		{
			std::vector<uint8> verifyBuf(kStreamChunkBytes);
			uint64 rem = hdr.memCompressedSize;
			uint32 crcState = 0xFFFFFFFFu;
			while (rem > 0)
			{
				const size_t toRead = static_cast<size_t>(std::min<uint64>(rem, verifyBuf.size()));
				ifs.read(reinterpret_cast<char*>(verifyBuf.data()), static_cast<std::streamsize>(toRead));
				if (!ifs.good())
					return Result::IoError;
				crcState = UpdateCrc32(crcState, verifyBuf.data(), toRead);
				rem -= toRead;
			}
			if ((crcState ^ 0xFFFFFFFFu) != hdr.memCrc32)
				return Result::CorruptHeader;
		}
		ifs.seekg(memStreamPos, std::ios::beg);

		// Create automatic Undo Load snapshot before overwriting live state (uses < 10 MB streaming RAM)
		if (slot != kUndoSlot)
		{
			const Result undoRes = ExecuteSaveLocked(kUndoSlot, {}, false);
			if (undoRes != Result::Ok)
				cemuLog_log(LogType::Force, "SaveState: warning: Undo snapshot failed ({})", static_cast<int>(undoRes));
		}

		if (auto* vkr = VulkanRenderer::GetInstance())
			vkr->SuspendFrameGenForStateOp();

		if (!coreinit::SaveState_FreezeCores(1500))
		{
			cemuLog_log(LogType::Force, "SaveState: timed out waiting for PPC cores to freeze for load");
			if (auto* vkr = VulkanRenderer::GetInstance())
				vkr->ResumeFrameGenAfterStateOp();
			return Result::FreezeTimeout;
		}

		// Cleanly tear down Vulkan textures, FBOs, and buffer cache BEFORE overwriting guest RAM (zero dangling refs!)
		if (auto* vkr = VulkanRenderer::GetInstance())
		{
			vkr->SubmitCommandBuffer();
			vkr->WaitDeviceIdle();
			vkr->ProcessFinishedCommandBuffers();
			vkr->ProcessDestructionQueue();
		}
		LatteQuery_CancelActiveGPU7Queries();
		LatteTC_UnloadAllTextures();
		LatteBufferCache_UnloadAll();
		if (auto* vkr = VulkanRenderer::GetInstance())
		{
			vkr->SubmitCommandBuffer();
			vkr->WaitDeviceIdle();
			vkr->ProcessFinishedCommandBuffers();
			vkr->ProcessDestructionQueue();
		}

		const bool memOk = StreamRestoreGuestMemoryFromZstd(ifs, hdr.memCompressedSize, hdr.memUncompressedSize);
		const bool stateOk = memOk && DeserializeStateBlob(stateBlob);
		if (stateOk)
			snd_core::SaveState_OnPostLoad();
		if (stateOk && coreinit::SaveState_IsMenuPaused())
			coreinit::SaveState_AdjustMenuPauseSuspend(+1);

		coreinit::SaveState_ThawCores();
		if (auto* vkr = VulkanRenderer::GetInstance())
			vkr->ResumeFrameGenAfterStateOp();

		if (!stateOk)
			return Result::CorruptHeader;

		const uint64 elapsedMs = static_cast<uint64>(
			std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now() - t0).count());
		s_lastDurationMs.store(elapsedMs, std::memory_order_relaxed);
		cemuLog_log(LogType::Force, "SaveState: loaded slot {} ({:.1f} MB zstd, 4MB stream) in {} ms",
			slot, hdr.memCompressedSize / (1024.0 * 1024.0), elapsedMs);
		if (slot == kUndoSlot)
			LatteOverlay_pushNotification("Undo Load complete", 2500);
		else
			LatteOverlay_pushNotification(fmt::format("State loaded from Slot {}", slot + 1), 2500);
		return Result::Ok;
	}
} // namespace

Result SaveToSlot(int slot, const std::vector<uint8>& thumbnailPng)
{
	if (!CafeSystem::IsTitleRunning())
		return Result::NotRunning;
	if (slot < 0 || slot >= kNumSlots)
		return Result::InvalidSlot;

	std::unique_lock lock(s_reqMutex);
	if (s_pending.kind != PendingRequest::Kind::None)
		return Result::Busy;
	s_pending.kind = PendingRequest::Kind::Save;
	s_pending.slot = slot;
	s_pending.thumbPng = thumbnailPng;
	s_pending.completed = false;
	s_pending.result = Result::Ok;
	s_hasPending.store(true, std::memory_order_release);

	const bool done = s_reqCv.wait_for(lock, std::chrono::seconds(15), []() { return s_pending.completed; });
	const Result res = done ? s_pending.result : Result::FreezeTimeout;
	s_pending.kind = PendingRequest::Kind::None;
	s_pending.thumbPng.clear();
	s_hasPending.store(false, std::memory_order_release);
	return res;
}

Result LoadFromSlot(int slot)
{
	if (!CafeSystem::IsTitleRunning())
		return Result::NotRunning;
	if (slot < kUndoSlot || slot >= kNumSlots)
		return Result::InvalidSlot;

	std::unique_lock lock(s_reqMutex);
	if (s_pending.kind != PendingRequest::Kind::None)
		return Result::Busy;
	s_pending.kind = PendingRequest::Kind::Load;
	s_pending.slot = slot;
	s_pending.completed = false;
	s_pending.result = Result::Ok;
	s_hasPending.store(true, std::memory_order_release);

	const bool done = s_reqCv.wait_for(lock, std::chrono::seconds(15), []() { return s_pending.completed; });
	const Result res = done ? s_pending.result : Result::FreezeTimeout;
	s_pending.kind = PendingRequest::Kind::None;
	s_hasPending.store(false, std::memory_order_release);
	return res;
}

bool DeleteSlot(TitleId titleId, int slot)
{
	if (slot < kUndoSlot || slot >= kNumSlots)
		return false;
	std::error_code ec;
	return fs::remove(GetSlotPath(titleId, slot), ec);
}

SlotInfo GetSlotInfo(TitleId titleId, int slot)
{
	SlotInfo info{};
	info.slot = slot;
	if (slot < kUndoSlot || slot >= kNumSlots)
		return info;

	const fs::path path = GetSlotPath(titleId, slot);
	std::error_code ec;
	if (!fs::is_regular_file(path, ec))
		return info;

	std::ifstream ifs(path, std::ios::binary);
	if (!ifs)
		return info;

	FsstHeader hdr{};
	ifs.read(reinterpret_cast<char*>(&hdr), sizeof(hdr));
	if (!ifs.good() || hdr.magic != kFsstMagic || hdr.version != kFsstVersion)
		return info;

	info.exists = true;
	info.titleId = hdr.titleId;
	info.rpxHash = hdr.rpxHash;
	info.timestampUnix = hdr.timestampUnix;
	info.fileSizeBytes = fs::file_size(path, ec);
	if (hdr.thumbSize > 0 && hdr.thumbSize <= 4 * 1024 * 1024)
	{
		info.thumbnailPng.resize(hdr.thumbSize);
		ifs.read(reinterpret_cast<char*>(info.thumbnailPng.data()), static_cast<std::streamsize>(hdr.thumbSize));
		if (!ifs.good())
			info.thumbnailPng.clear();
	}
	return info;
}

bool HasUndoSlot(TitleId titleId)
{
	return GetSlotInfo(titleId, kUndoSlot).exists;
}

uint64 GetLastOperationMs()
{
	return s_lastDurationMs.load(std::memory_order_relaxed);
}

bool ProcessPending()
{
	if (!s_hasPending.load(std::memory_order_acquire))
		return false;
	std::unique_lock lock(s_reqMutex);
	if (s_pending.kind == PendingRequest::Kind::None || s_pending.completed)
		return false;

	const auto kind = s_pending.kind;
	const int slot = s_pending.slot;
	const std::vector<uint8> thumb = s_pending.thumbPng;
	lock.unlock();

	Result res = Result::Ok;
	if (kind == PendingRequest::Kind::Save)
		res = ExecuteSaveLocked(slot, thumb, true);
	else if (kind == PendingRequest::Kind::Load)
		res = ExecuteLoadLocked(slot);

	lock.lock();
	s_pending.result = res;
	s_pending.completed = true;
	s_hasPending.store(false, std::memory_order_release);
	s_reqCv.notify_all();
	return kind == PendingRequest::Kind::Load && res == Result::Ok;
}

} // namespace SaveState
