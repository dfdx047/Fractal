#include "Cafe/OS/libs/snd_core/ax.h"
#include "Cafe/OS/libs/snd_core/ax_internal.h"
#include "audio/IAudioAPI.h"
#include "config/CemuConfig.h"
#include "Common/CafeStaticVar.h"
#include "Cafe/HW/Latte/Core/LattePerfLog.h"
#include "config/ActiveSettings.h"

#include <cmath>
#include <chrono>

namespace snd_core
{
	uint32 numProcessedFrames = 0;

	void resetNumProcessedFrames()
	{
		numProcessedFrames = 0;
	}

	uint32 getNumProcessedFrames()
	{
		return numProcessedFrames;
	}

	sint32 __AXMode[AX_DEV_COUNT]; // audio mode (AX_MODE_*) per device


	bool AVMGetTVAudioMode(uint32be* tvAudioMode)
	{
		// 0 -> mono
		// 1,2 -> stereo
		// 3 -> surround
		// 4 -> unknown mode
		switch (GetConfig().tv_channels)
		{
		case kMono:
			*tvAudioMode = 0;
			break;
		case kSurround:
			*tvAudioMode = 3;
			break;
		default:
			*tvAudioMode = 2;
			break;
		}

		return true;
	}

	bool AVMGetDRCSystemAudioMode(uint32be* drcAudioMode)
	{
		*drcAudioMode = 1; // apparently the default is Stereo(?), MH3U exits if AXGetDeviceMode doesn't return 0 (DRCSystemAudioMode must return 1 to set DRC mode to 0)
		return true;
	}

	sint32 __AXOutTVOutputChannelCount;
	sint32 __AXOutDRCOutputChannelCount;

	void __AXSetTVMode(sint32 mode)
	{
		cemu_assert(mode == AX_MODE_STEREO || mode == AX_MODE_6CH || mode == AX_MODE_MONO);
		__AXMode[AX_DEV_TV] = mode;
	}

	void __AXSetDeviceMode(sint32 device, sint32 mode)
	{
		if (device == AX_DEV_TV)
			__AXMode[AX_DEV_TV] = mode;
		else if (device == AX_DEV_DRC)
			__AXMode[AX_DEV_DRC] = mode;
		else if (device == AX_DEV_RMT)
			__AXMode[AX_DEV_RMT] = mode;
		else
		{
			cemu_assert_debug(false);
		}
	}

	sint32 AXGetDeviceMode(sint32 device)
	{
		if (device == AX_DEV_TV || device == AX_DEV_DRC || device == AX_DEV_RMT)
			return __AXMode[device];
		cemu_assert_debug(false);
		return 0;
	}

	void _AXOutInitDeviceModes()
	{
		// TV mode
		uint32be tvAudioMode;
		AVMGetTVAudioMode(&tvAudioMode);
		if (tvAudioMode == 0)
		{
			// mono
			__AXSetTVMode(AX_MODE_MONO);
			__AXOutTVOutputChannelCount = 1;
		}
		else if (tvAudioMode == 1 || tvAudioMode == 2)
		{
			// stereo
			__AXSetTVMode(AX_MODE_STEREO);
			__AXOutTVOutputChannelCount = 2;
		}
		else if (tvAudioMode == 3)
		{
			// surround (6ch)
			__AXSetTVMode(AX_MODE_6CH);
			__AXOutTVOutputChannelCount = 6;
		}
		else
		{
			assert_dbg();
		}
		// DRC mode
		uint32be drcAudioMode;
		AVMGetDRCSystemAudioMode(&drcAudioMode);
		if (drcAudioMode == 0)
		{
			// mono
			__AXSetDeviceMode(1, AX_MODE_MONO);
			__AXOutDRCOutputChannelCount = 1;
		}
		else if (drcAudioMode == 2)
		{
			// surround
			__AXSetDeviceMode(1, AX_MODE_SURROUND);
			__AXOutDRCOutputChannelCount = 2; // output channel count still 2 for DRC 'surround'
		}
		else if (drcAudioMode == 1)
		{
			// stereo
			__AXSetDeviceMode(1, AX_MODE_STEREO);
			__AXOutDRCOutputChannelCount = 2;
		}
		else
		{
			assert_dbg();
		}
	}

	void AXOut_Init()
	{
		_AXOutInitDeviceModes();
	}

	extern CafeStaticVar<sint32, AX_SAMPLES_MAX * AX_TV_CHANNEL_COUNT> __AXTVBuffer48;
	extern CafeStaticVar<sint32, AX_SAMPLES_MAX* AX_DRC_CHANNEL_COUNT * 2> __AXDRCBuffer48;

	sint16 __buf_AXTVDMABuffers_0[AX_SAMPLES_MAX * AX_TV_CHANNEL_COUNT];
	sint16 __buf_AXTVDMABuffers_1[AX_SAMPLES_MAX * AX_TV_CHANNEL_COUNT];
	sint16 __buf_AXTVDMABuffers_2[AX_SAMPLES_MAX * AX_TV_CHANNEL_COUNT];
	sint16* __AXTVDMABuffers[3] = {__buf_AXTVDMABuffers_0, __buf_AXTVDMABuffers_1, __buf_AXTVDMABuffers_2};

	#define AX_FRAMES_PER_GROUP		(4)

	sint16 tempTVChannelData[AX_SAMPLES_MAX * AX_TV_CHANNEL_COUNT * AX_FRAMES_PER_GROUP] = {};
	sint32 tempAudioBlockCounter = 0;

	// Mix GamePad (DRC) audio into TV output when separate pad audio is disabled (fixes #36 Star Fox Zero radio voices)
	// Mode 0 = Off, 1 = Auto (Smart orthogonal residual extraction: zero distortion on mirrored games like SM3DW), 2 = Force
	sint16 s_mixedDrcBlock[AX_SAMPLES_MAX * 6 * AX_FRAMES_PER_GROUP] = {};
	uint32 s_mixedDrcChannels = 2;
	std::atomic<bool> s_hasMixedDrcBlock{false};
	float s_smartDrcGain = 0.0f;

	inline sint32 GetEffectiveMixPadMode()
	{
		static const sint64 s_tunable = PerfLog::Tunable("mix_pad_audio_to_tv", -1);
		if (s_tunable >= 0 && s_tunable <= 2)
			return static_cast<sint32>(s_tunable);
		return std::clamp<sint32>(GetConfig().mix_pad_audio_to_tv.GetValue(), 0, 2);
	}

	inline sint16 SoftLimitS16(float x, uint32& clipCounter)
	{
		constexpr float kKnee = 28000.0f;
		constexpr float kHeadroom = 4767.0f; // 32767 - 28000
		const float ax = std::fabs(x);
		if (ax <= kKnee)
			return static_cast<sint16>(std::lrintf(x));
		if (ax > 32767.0f)
			++clipCounter;
		const float shaped = kKnee + kHeadroom * std::tanh((ax - kKnee) / kHeadroom);
		const sint32 v = static_cast<sint32>(std::lrintf(x < 0.0f ? -shaped : shaped));
		return static_cast<sint16>(std::clamp<sint32>(v, -32768, 32767));
	}


	sint16 __buf_AXDRCDMABuffers_0[AX_SAMPLES_MAX * 6];
	sint16 __buf_AXDRCDMABuffers_1[AX_SAMPLES_MAX * 6];
	sint16 __buf_AXDRCDMABuffers_2[AX_SAMPLES_MAX * 6];
	sint16* __AXDRCDMABuffers[3] = { __buf_AXDRCDMABuffers_0, __buf_AXDRCDMABuffers_1, __buf_AXDRCDMABuffers_2 };

	sint16 tempDRCChannelData[AX_SAMPLES_MAX * 6 * AX_FRAMES_PER_GROUP] = {};
	sint32 tempDRCAudioBlockCounter = 0;

	void SaveState_OnPostLoad()
	{
		std::unique_lock lock(g_audioMutex);
		std::memset(tempTVChannelData, 0, sizeof(tempTVChannelData));
		std::memset(tempDRCChannelData, 0, sizeof(tempDRCChannelData));
		std::memset(s_mixedDrcBlock, 0, sizeof(s_mixedDrcBlock));
		std::memset(__buf_AXTVDMABuffers_0, 0, sizeof(__buf_AXTVDMABuffers_0));
		std::memset(__buf_AXTVDMABuffers_1, 0, sizeof(__buf_AXTVDMABuffers_1));
		std::memset(__buf_AXTVDMABuffers_2, 0, sizeof(__buf_AXTVDMABuffers_2));
		std::memset(__buf_AXDRCDMABuffers_0, 0, sizeof(__buf_AXDRCDMABuffers_0));
		std::memset(__buf_AXDRCDMABuffers_1, 0, sizeof(__buf_AXDRCDMABuffers_1));
		std::memset(__buf_AXDRCDMABuffers_2, 0, sizeof(__buf_AXDRCDMABuffers_2));
		tempAudioBlockCounter = 0;
		tempDRCAudioBlockCounter = 0;
		s_hasMixedDrcBlock.store(false, std::memory_order_release);
		s_smartDrcGain = 0.0f;
		if (g_tvAudio)
			g_tvAudio->Flush();
		if (g_padAudio)
			g_padAudio->Flush();
		cemuLog_log(LogType::Force, "Audio: flushed DMA staging & Cubeb buffers post-LoadState");
	}

	void AIInitDMA(sint16* sampleData, sint32 size)
	{
		sint32 sampleCount = size / sizeof(sint16); // sample count in total (summed up for all channels)

		if (sndGeneric.initParam.frameLength != 0)
		{
			cemu_assert(false);
		}

		std::shared_lock lock(g_audioMutex);

		const uint32 actualChannels = (AX_SAMPLES_PER_3MS_48KHZ > 0 && sampleCount >= AX_SAMPLES_PER_3MS_48KHZ)
			? static_cast<uint32>(sampleCount / AX_SAMPLES_PER_3MS_48KHZ)
			: AX_TV_CHANNEL_COUNT;
		const uint32 channels = g_tvAudio ? static_cast<uint32>(g_tvAudio->GetChannels()) : actualChannels;
		if (tempAudioBlockCounter < 0 || tempAudioBlockCounter >= AX_FRAMES_PER_GROUP)
			tempAudioBlockCounter = 0;
		const size_t tvWriteOffset = static_cast<size_t>(AX_SAMPLES_PER_3MS_48KHZ) * tempAudioBlockCounter * channels;
		sint16* outputChannel = tempTVChannelData + tvWriteOffset;
		const sint32 safeCount = static_cast<sint32>(std::min<size_t>(sampleCount, std::size(tempTVChannelData) - tvWriteOffset));
		for (sint32 i = 0; i < safeCount; ++i)
		{
			outputChannel[i] = _swapEndianS16(sampleData[i]);
		}
		// diagnostics: perf/tuning.txt audio_dump=<seconds> writes the emulated TV output (before the host audio queue) to
		// files/audio_tv.raw, signed 16 bit little endian, 48 kHz, interleaved, channel count in the log
		static const sint64 s_dumpSeconds = PerfLog::Tunable("audio_dump", 0);
		if (s_dumpSeconds > 0)
		{
			static FILE* s_dumpFile = nullptr;
			static uint64 s_dumpedSamples = 0;
			static bool s_dumpOpened = false;
			if (!s_dumpOpened)
			{
				s_dumpOpened = true;
				s_dumpFile = fopen(_pathToUtf8(ActiveSettings::GetUserDataPath("audio_tv.raw")).c_str(), "wb");
				cemuLog_log(LogType::Force, "Audio dump: {} channels per frame ({} samples), 48000 Hz, s16le, {} s", sampleCount / AX_SAMPLES_PER_3MS_48KHZ, sampleCount, s_dumpSeconds);
			}
			if (s_dumpFile)
			{
				fwrite(outputChannel, sizeof(sint16), sampleCount, s_dumpFile);
				s_dumpedSamples += sampleCount;
				if (s_dumpedSamples >= (uint64)s_dumpSeconds * 48000 * (sampleCount / AX_SAMPLES_PER_3MS_48KHZ))
				{
					fclose(s_dumpFile);
					s_dumpFile = nullptr;
					cemuLog_log(LogType::Force, "Audio dump: done");
				}
				else if ((s_dumpedSamples / sampleCount) % 333 == 0)
					fflush(s_dumpFile);
			}
		}

		tempAudioBlockCounter++;
		if (tempAudioBlockCounter == AX_FRAMES_PER_GROUP)
		{
			if (g_tvAudio)
			{
				const sint32 mixMode = GetEffectiveMixPadMode();
				static uint32 s_diagBlocks = 0;
				static uint32 s_diagClipped = 0;
				static sint32 s_diagPeak = 0;
				static auto s_diagWindowStart = std::chrono::steady_clock::now();

				if (!g_padAudio && mixMode != 0 &&
					s_hasMixedDrcBlock.exchange(false, std::memory_order_acquire))
				{
					const uint32 totalFrames = AX_SAMPLES_PER_3MS_48KHZ * AX_FRAMES_PER_GROUP;
					const uint32 drcCh = std::max<uint32>(1u, s_mixedDrcChannels);

					if (mixMode == 1)
					{
						// Smart Auto mode: project DRC onto TV per channel (alpha * TV) and extract the orthogonal
						// residual (DRC - alpha * TV). Games that mirror TV audio to the GamePad (e.g. SM3DW) have
						// near-zero residual -> gain ramps smoothly to 0.0 -> 100% untouched bit-exact TV PCM.
						// Games with exclusive GamePad speaker audio (e.g. Star Fox Zero radio) have strong residual
						// -> gain ramps smoothly to 1.0 -> clean residual mixed through soft-knee limiter.
						double dotTT_L = 0.0, dotDT_L = 0.0, dotDD_L = 0.0;
						double dotTT_R = 0.0, dotDT_R = 0.0, dotDD_R = 0.0;
						for (uint32 f = 0; f < totalFrames; ++f)
						{
							const double dL = static_cast<double>(s_mixedDrcBlock[f * drcCh]);
							const double dR = static_cast<double>((drcCh >= 2) ? s_mixedDrcBlock[f * drcCh + 1] : s_mixedDrcBlock[f * drcCh]);
							const double tL = static_cast<double>(tempTVChannelData[f * channels]);
							const double tR = static_cast<double>((channels >= 2) ? tempTVChannelData[f * channels + 1] : tempTVChannelData[f * channels]);
							dotTT_L += tL * tL;
							dotDT_L += dL * tL;
							dotDD_L += dL * dL;
							dotTT_R += tR * tR;
							dotDT_R += dR * tR;
							dotDD_R += dR * dR;
						}
						const float alphaL = (dotTT_L > 1.0e5) ? std::clamp(static_cast<float>(dotDT_L / dotTT_L), 0.0f, 1.35f) : 0.0f;
						const float alphaR = (dotTT_R > 1.0e5) ? std::clamp(static_cast<float>(dotDT_R / dotTT_R), 0.0f, 1.35f) : 0.0f;

						double eResL = 0.0, eResR = 0.0;
						for (uint32 f = 0; f < totalFrames; ++f)
						{
							const float dL = static_cast<float>(s_mixedDrcBlock[f * drcCh]);
							const float dR = static_cast<float>((drcCh >= 2) ? s_mixedDrcBlock[f * drcCh + 1] : s_mixedDrcBlock[f * drcCh]);
							const float tL = static_cast<float>(tempTVChannelData[f * channels]);
							const float tR = static_cast<float>((channels >= 2) ? tempTVChannelData[f * channels + 1] : tempTVChannelData[f * channels]);
							const float rL = dL - alphaL * tL;
							const float rR = dR - alphaR * tR;
							eResL += static_cast<double>(rL) * rL;
							eResR += static_cast<double>(rR) * rR;
						}
						const double eDrc = dotDD_L + dotDD_R;
						const double eRes = eResL + eResR;
						const float resRatio = static_cast<float>(eRes / (eDrc + 1.0));
						const float resRms = static_cast<float>(std::sqrt(eRes / static_cast<double>(totalFrames * 2u)));

						// Hysteresis gate to avoid chattering near threshold
						float targetGain = s_smartDrcGain > 0.5f ? 1.0f : 0.0f;
						if (resRatio > 0.14f && resRms > 90.0f)
							targetGain = 1.0f;
						else if (resRatio < 0.08f || resRms < 60.0f)
							targetGain = 0.0f;

						const float prevGain = s_smartDrcGain;
						const float coeff = (targetGain > prevGain) ? 0.35f : 0.12f;
						const float nextGain = prevGain + (targetGain - prevGain) * coeff;
						s_smartDrcGain = (nextGain < 0.001f && targetGain == 0.0f) ? 0.0f : nextGain;

						if (prevGain > 0.001f || s_smartDrcGain > 0.001f)
						{
							const float invFrames = 1.0f / static_cast<float>(totalFrames);
							for (uint32 f = 0; f < totalFrames; ++f)
							{
								const float g = prevGain + (s_smartDrcGain - prevGain) * (static_cast<float>(f) * invFrames);
								const float dL = static_cast<float>(s_mixedDrcBlock[f * drcCh]);
								const float dR = static_cast<float>((drcCh >= 2) ? s_mixedDrcBlock[f * drcCh + 1] : s_mixedDrcBlock[f * drcCh]);
								if (channels == 1)
								{
									const float t = static_cast<float>(tempTVChannelData[f]);
									const float res = 0.5f * ((dL - alphaL * t) + (dR - alphaR * t));
									tempTVChannelData[f] = SoftLimitS16(t + res * g, s_diagClipped);
								}
								else
								{
									const uint32 tvIdx = f * channels;
									const float tL = static_cast<float>(tempTVChannelData[tvIdx]);
									const float tR = static_cast<float>(tempTVChannelData[tvIdx + 1]);
									const float rL = dL - alphaL * tL;
									const float rR = dR - alphaR * tR;
									tempTVChannelData[tvIdx] = SoftLimitS16(tL + rL * g, s_diagClipped);
									tempTVChannelData[tvIdx + 1] = SoftLimitS16(tR + rR * g, s_diagClipped);
								}
							}
						}
					}
					else
					{
						// Mode 2 (Force): mix full DRC into TV with smooth soft-knee limiting (zero hard clipping)
						if (channels == 1)
						{
							for (uint32 f = 0; f < totalFrames; ++f)
							{
								const float drcL = static_cast<float>(s_mixedDrcBlock[f * drcCh]);
								const float drcR = static_cast<float>((drcCh >= 2) ? s_mixedDrcBlock[f * drcCh + 1] : drcL);
								const float mixed = static_cast<float>(tempTVChannelData[f]) + 0.5f * (drcL + drcR);
								tempTVChannelData[f] = SoftLimitS16(mixed, s_diagClipped);
							}
						}
						else if (channels >= 2)
						{
							for (uint32 f = 0; f < totalFrames; ++f)
							{
								const float drcL = static_cast<float>(s_mixedDrcBlock[f * drcCh]);
								const float drcR = static_cast<float>((drcCh >= 2) ? s_mixedDrcBlock[f * drcCh + 1] : drcL);
								const uint32 tvIdx = f * channels;
								tempTVChannelData[tvIdx] = SoftLimitS16(static_cast<float>(tempTVChannelData[tvIdx]) + drcL, s_diagClipped);
								tempTVChannelData[tvIdx + 1] = SoftLimitS16(static_cast<float>(tempTVChannelData[tvIdx + 1]) + drcR, s_diagClipped);
							}
						}
					}
				}

				static const sint64 s_audioStats = PerfLog::Tunable("audio_stats", 0);
				++s_diagBlocks;
				if (s_audioStats != 0)
				{
					const size_t totalS = static_cast<size_t>(AX_SAMPLES_PER_3MS_48KHZ) * AX_FRAMES_PER_GROUP * channels;
					for (size_t i = 0; i < totalS; ++i)
					{
						const sint32 a = std::abs(static_cast<sint32>(tempTVChannelData[i]));
						if (a > s_diagPeak) s_diagPeak = a;
					}
				}
				if (s_diagBlocks >= 416) // ~5.0 seconds at 12 ms per block
				{
					const auto now = std::chrono::steady_clock::now();
					const double sec = std::chrono::duration<double>(now - s_diagWindowStart).count();
					const double cbHz = (sec > 0.01) ? (static_cast<double>(s_diagBlocks * AX_FRAMES_PER_GROUP) / sec) : 0.0;
					if (s_audioStats != 0 || s_diagClipped > 0)
					{
						cemuLog_log(LogType::Force, "AudioDiag: cb_hz={:.1f} mode={} smart_gain={:.2f} soft_limited={} peak={} tv_ch={} drc_ch={}",
							cbHz, mixMode, s_smartDrcGain, s_diagClipped, s_diagPeak, channels, s_mixedDrcChannels);
					}
					s_diagBlocks = 0;
					s_diagClipped = 0;
					s_diagPeak = 0;
					s_diagWindowStart = now;
				}
				g_tvAudio->FeedBlock(tempTVChannelData);
			}

			tempAudioBlockCounter = 0;
		}
	}

	sint32 AIGetSamplesPerChannel(uint32 device)
	{
		// TV and DRC output the same number of samples
		return AX_SAMPLES_PER_3MS_48KHZ;
	}

	sint32 AIGetChannelCount(uint32 device)
	{
		if (__AXMode[device] == AX_MODE_6CH)
			return 6;
		if (__AXMode[device] == AX_MODE_STEREO)
			return 2;
		// default to mono
		return 1;
	}

	sint16* AIGetCurrentDMABuffer(uint32 device)
	{
		if (device == AX_DEV_TV)
			return __AXTVDMABuffers[0];
		else if (device == AX_DEV_DRC)
			return __AXDRCDMABuffers[0];
		cemu_assert_debug(false);
		return nullptr;
	}

	void AXOut_SubmitTVFrame(sint32 frameIndex)
	{
		sint32 numSamples = AIGetSamplesPerChannel(AX_DEV_TV);
		if (__AXMode[AX_DEV_TV] == AX_MODE_6CH)
		{
			sint32* inputChannel0 = __AXTVBuffer48.GetPtr() + numSamples * 0;
			sint32* inputChannel1 = __AXTVBuffer48.GetPtr() + numSamples * 1;
			sint32* inputChannel2 = __AXTVBuffer48.GetPtr() + numSamples * 2;
			sint32* inputChannel3 = __AXTVBuffer48.GetPtr() + numSamples * 3;
			sint32* inputChannel4 = __AXTVBuffer48.GetPtr() + numSamples * 4;
			sint32* inputChannel5 = __AXTVBuffer48.GetPtr() + numSamples * 5;
			sint16* dmaOutputBuffer = AIGetCurrentDMABuffer(AX_DEV_TV);
			for (sint32 i = 0; i < numSamples; i++)
			{
				/*
				* DirectSound surround order
				LEFT				0
				RIGHT				1
				SUR_LEFT			2
				SUR_RIGHT			3
				CH_FC				4
				CH_LFE				5
				=>
				Front Left - FL			0
				Front Right - FR		1
				Front Center - FC		2
				Low Frequency - LF		3
				Back Left - BL			4
				Back Right - BR			5
				*/
				dmaOutputBuffer[0] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel0), -32768), 32767));
				dmaOutputBuffer[1] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel1), -32768), 32767));

				dmaOutputBuffer[4] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel2), -32768), 32767));
				dmaOutputBuffer[5] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel3), -32768), 32767));

				dmaOutputBuffer[2] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel4), -32768), 32767));
				dmaOutputBuffer[3] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel5), -32768), 32767));
				dmaOutputBuffer += 6;
				// next sample
				inputChannel0++;
				inputChannel1++;
				inputChannel2++;
				inputChannel3++;
				inputChannel4++;
				inputChannel5++;
			}
			AIInitDMA(__AXTVDMABuffers[frameIndex], numSamples * 6 * sizeof(sint16)); // 6ch output
		}
		else if (__AXMode[AX_DEV_TV] == AX_MODE_STEREO)
		{
			sint32* inputChannel0 = __AXTVBuffer48.GetPtr() + numSamples * 0;
			sint32* inputChannel1 = __AXTVBuffer48.GetPtr() + numSamples * 1;
			sint16* dmaOutputBuffer = __AXTVDMABuffers[frameIndex];
			for (sint32 i = 0; i < numSamples; i++)
			{
				dmaOutputBuffer[0] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel0), -32768), 32767));
				dmaOutputBuffer[1] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel1), -32768), 32767));
				dmaOutputBuffer += 2;
				// next sample
				inputChannel0++;
				inputChannel1++;
			}
			AIInitDMA(__AXTVDMABuffers[frameIndex], numSamples * 2 * sizeof(sint16)); // 2ch output
		}
		else if (__AXMode[AX_DEV_TV] == AX_MODE_MONO)
		{
			sint32* inputChannel0 = __AXTVBuffer48.GetPtr() + numSamples * 0;
			sint16* dmaOutputBuffer = __AXTVDMABuffers[frameIndex];
			for (sint32 i = 0; i < numSamples; i++)
			{
				dmaOutputBuffer[0] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel0), -32768), 32767));
				dmaOutputBuffer++;
				// next sample
				inputChannel0++;
			}
			AIInitDMA(__AXTVDMABuffers[frameIndex], numSamples * 1 * sizeof(sint16)); // 1ch (output as stereo)
		}
		else
			assert_dbg();
	}

	void AIInitDRCDMA(sint16* sampleData, sint32 size)
	{
		sint32 sampleCount = size / sizeof(sint16); // sample count in total (summed up for all channels)

		if (sndGeneric.initParam.frameLength != 0)
		{
			cemu_assert(false);
		}

		std::shared_lock lock(g_audioMutex);

		// Derive the actual submitted DRC channel count from sampleCount (AXOut_SubmitDRCFrame submits 2ch stereo,
		// NOT AX_DRC_CHANNEL_COUNT=4! Using 4 caused a 2x stride mismatch -> zero-interleaved aliased distortion on SM3DW!)
		const uint32 submittedChannels = (AX_SAMPLES_PER_3MS_48KHZ > 0 && sampleCount >= AX_SAMPLES_PER_3MS_48KHZ)
			? static_cast<uint32>(sampleCount / AX_SAMPLES_PER_3MS_48KHZ)
			: 2u;
		const uint32 channels = g_padAudio ? static_cast<uint32>(g_padAudio->GetChannels()) : submittedChannels;
		if (tempDRCAudioBlockCounter < 0 || tempDRCAudioBlockCounter >= AX_FRAMES_PER_GROUP)
			tempDRCAudioBlockCounter = 0;
		const size_t drcWriteOffset = static_cast<size_t>(AX_SAMPLES_PER_3MS_48KHZ) * tempDRCAudioBlockCounter * channels;
		sint16* outputChannel = tempDRCChannelData + drcWriteOffset;
		const sint32 safeCount = static_cast<sint32>(std::min<size_t>(sampleCount, std::size(tempDRCChannelData) - drcWriteOffset));
		for (sint32 i = 0; i < safeCount; ++i)
		{
			outputChannel[i] = _swapEndianS16(sampleData[i]);
		}

		tempDRCAudioBlockCounter++;
		if (tempDRCAudioBlockCounter == AX_FRAMES_PER_GROUP)
		{
			if (g_padAudio)
			{
				g_padAudio->FeedBlock(tempDRCChannelData);
			}
			else if (GetEffectiveMixPadMode() != 0)
			{
				const size_t totalSamples = static_cast<size_t>(AX_SAMPLES_PER_3MS_48KHZ) * AX_FRAMES_PER_GROUP * channels;
				if (totalSamples <= std::size(s_mixedDrcBlock))
				{
					std::memcpy(s_mixedDrcBlock, tempDRCChannelData, totalSamples * sizeof(sint16));
					s_mixedDrcChannels = channels;
					s_hasMixedDrcBlock.store(true, std::memory_order_release);
				}
			}

			tempDRCAudioBlockCounter = 0;
		}
	}

	void AXOut_SubmitDRCFrame(sint32 frameIndex)
	{
		sint32 numSamples = AIGetSamplesPerChannel(AX_DEV_DRC);
		if (__AXMode[AX_DEV_DRC] == AX_MODE_6CH)
		{
			sint32* inputChannel0 = __AXDRCBuffer48.GetPtr() + numSamples * 0;
			sint32* inputChannel1 = __AXDRCBuffer48.GetPtr() + numSamples * 1;
			sint32* inputChannel2 = __AXDRCBuffer48.GetPtr() + numSamples * 2;
			sint32* inputChannel3 = __AXDRCBuffer48.GetPtr() + numSamples * 3;
			sint16* dmaOutputBuffer = AIGetCurrentDMABuffer(AX_DEV_DRC);
			for (sint32 i = 0; i < numSamples; i++)
			{
				dmaOutputBuffer[0] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel0), -32768), 32767));
				dmaOutputBuffer[1] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel1), -32768), 32767));

				dmaOutputBuffer[4] = 0;
				dmaOutputBuffer[5] = 0;

				dmaOutputBuffer[2] = 0;
				dmaOutputBuffer[3] = 0;
				dmaOutputBuffer += 6;
				// next sample
				inputChannel0++;
				inputChannel1++;
				inputChannel2++;
				inputChannel3++;
			}
			AIInitDRCDMA(__AXDRCDMABuffers[frameIndex], numSamples * 6 * sizeof(sint16)); // 6ch output
		}
		else if (__AXMode[AX_DEV_DRC] == AX_MODE_STEREO)
		{
			sint32* inputChannel0 = __AXDRCBuffer48.GetPtr() + numSamples * 0;
			sint32* inputChannel1 = __AXDRCBuffer48.GetPtr() + numSamples * 1;
			sint16* dmaOutputBuffer = __AXDRCDMABuffers[frameIndex];
			for (sint32 i = 0; i < numSamples; i++)
			{
				dmaOutputBuffer[0] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel0), -32768), 32767));
				dmaOutputBuffer[1] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel1), -32768), 32767));
				dmaOutputBuffer += 2;
				// next sample
				inputChannel0++;
				inputChannel1++;
			}

			AIInitDRCDMA(__AXDRCDMABuffers[frameIndex], numSamples * 2 * sizeof(sint16)); // 2ch output
		}
		else if (__AXMode[AX_DEV_DRC] == AX_MODE_MONO)
		{
			sint32* inputChannel0 = __AXDRCBuffer48.GetPtr() + numSamples * 0;
			sint16* dmaOutputBuffer = __AXDRCDMABuffers[frameIndex];
			for (sint32 i = 0; i < numSamples; i++)
			{
				// write mono input as stereo output
				dmaOutputBuffer[1] = dmaOutputBuffer[0] = _swapEndianS16((sint16)std::min(std::max(_swapEndianS32(*inputChannel0), -32768), 32767));
				dmaOutputBuffer += 2;
				// next sample
				inputChannel0++;
			}
			AIInitDRCDMA(__AXDRCDMABuffers[frameIndex], numSamples * 2 * sizeof(sint16)); // 1ch (output as stereo)
		}
		else
			assert_dbg();
	}

	/* AX output */

	uint32 numQueuedFramesSndGeneric = 0;

	void AXOut_init()
	{

		numQueuedFramesSndGeneric = 0;

		std::unique_lock lock(g_audioMutex);
		if (!g_tvAudio)
		{
			try
			{
				g_tvAudio = IAudioAPI::CreateDeviceFromConfig(IAudioAPI::AudioType::TV, 48000, snd_core::AX_SAMPLES_PER_3MS_48KHZ * AX_FRAMES_PER_GROUP, 16);
			}
			catch (std::runtime_error& ex)
			{
				cemuLog_log(LogType::Force, "can't initialize tv audio: {}", ex.what());
			}
		}

		g_padVolume = GetConfig().pad_volume;
		if (!g_padAudio)
		{
			try
			{
				g_padAudio = IAudioAPI::CreateDeviceFromConfig(IAudioAPI::AudioType::Gamepad, 48000, snd_core::AX_SAMPLES_PER_3MS_48KHZ * AX_FRAMES_PER_GROUP, 16);
			}
			catch (std::runtime_error& ex)
			{
				cemuLog_log(LogType::Force, "can't initialize pad audio: {}", ex.what());
			}
		}
	}

	void AXOut_reset()
	{
		std::unique_lock lock(g_audioMutex);
		tempAudioBlockCounter = 0;
		tempDRCAudioBlockCounter = 0;
		if (g_tvAudio)
		{
			g_tvAudio->Stop();
			g_tvAudio.reset();
		}
		if (g_padAudio)
		{
			g_padAudio->Stop();
			g_padAudio.reset();
		}
		if (g_portalAudio)
		{
			g_portalAudio->Stop();
			g_portalAudio.reset();
		}
	}

	void AXOut_updateDevicePlayState(bool isPlaying)
	{
		std::shared_lock lock(g_audioMutex);
		if (g_tvAudio)
		{
			if (isPlaying)
				g_tvAudio->Play();
			else
				g_tvAudio->Stop();
		}

		if (g_padAudio)
		{
			if (isPlaying)
				g_padAudio->Play();
			else
				g_padAudio->Stop();
		}

		if (g_portalAudio)
		{
			if (isPlaying)
				g_portalAudio->Play();
			else
				g_portalAudio->Stop();
		}
	}

	// called periodically to check for AX updates
	void AXOut_update()
	{
		constexpr static auto kTimeout = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::milliseconds(((IAudioAPI::kBlockCount * 3) / 4) * (AX_FRAMES_PER_GROUP * 3)));
		constexpr static auto kWaitDuration = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::milliseconds(3));
		constexpr static auto kWaitDurationFast = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::microseconds(2900));
		constexpr static auto kWaitDurationMinimum = std::chrono::duration_cast<std::chrono::nanoseconds>(std::chrono::microseconds(1700));

		// if we haven't buffered any blocks, we will wait less time than usual
		bool additional_blocks_required = false;
		{
			const std::shared_lock lock(g_audioMutex, std::try_to_lock);
			if (lock)
				additional_blocks_required = (g_tvAudio && g_tvAudio->NeedAdditionalBlocks()) || (g_padAudio && g_padAudio->NeedAdditionalBlocks());
		}

		const auto wait_duration = additional_blocks_required ? kWaitDurationFast : kWaitDuration;

		// s_ax_interval_timer increases by the wait period
		// it can lag behind by multiple periods (up to kTimeout) if there is minor stutter in the CPU thread
		// s_last_check is always set to the timestamp at the time of firing
		// it's used to enforce the minimum wait delay (we want to avoid calling AX update in quick succession because other threads may need to do work first) 

		static auto s_ax_interval_timer = now_cached() - kWaitDuration;
		static auto s_last_check = now_cached();

		const auto now = now_cached();
		const auto diff = (now - s_ax_interval_timer);

		if (diff < wait_duration)
			return;

		// handle minimum wait time (1.7MS)
		if ((now - s_last_check) < kWaitDurationMinimum)
			return;
		s_last_check = now;

		// if we're too far behind, skip forward
		if (diff >= kTimeout)
			s_ax_interval_timer = (now - wait_duration);
		else
			s_ax_interval_timer += wait_duration;


		if (snd_core::isInitialized())
		{
			if (numQueuedFramesSndGeneric == snd_core::getNumProcessedFrames())
			{
				AXOut_updateDevicePlayState(true);
				snd_core::AXIst_QueueFrame();
				numQueuedFramesSndGeneric++;
			}
		}
	}

}
