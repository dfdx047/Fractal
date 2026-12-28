#include "CubebAPI.h"
#include <atomic>



static void state_cb(cubeb_stream* stream, void* user, cubeb_state state)
{
	if (!stream)
		return;

	/*switch (state)
	{
	case CUBEB_STATE_STARTED:
		fprintf(stderr, "stream started\n");
		break;
	case CUBEB_STATE_STOPPED:
		fprintf(stderr, "stream stopped\n");
		break;
	case CUBEB_STATE_DRAINED:
		fprintf(stderr, "stream drained\n");
		break;
	default:
		fprintf(stderr, "unknown stream state %d\n", state);
	}*/
}

// diagnostics: callbacks that found less queued audio than they had to play (heard as clicks), and blocks dropped
// because the queue was full. Logged from FeedBlock, the audio callback must not block
static std::atomic<uint32> s_underrunCallbacks{0};
static std::atomic<uint64> s_underrunBytes{0};
static std::atomic<uint32> s_droppedBlocks{0};

long CubebAPI::data_cb(cubeb_stream* stream, void* user, const void* inputbuffer, void* outputbuffer, long nframes)
{
	auto* thisptr = (CubebAPI*)user;
	const size_t bytesPerFrame = (size_t)thisptr->m_channels * (thisptr->m_bitsPerSample / 8);
	const size_t size = (size_t)nframes * bytesPerFrame;

	size_t copied = 0;
	bool recoverFadeIn = false;
	{
		std::unique_lock lock(thisptr->m_mutex);
		const size_t cap = thisptr->m_buffer.size();
		if (thisptr->m_bufferedBytes > 0 && cap > 0)
		{
			copied = std::min(thisptr->m_bufferedBytes, size);
			const size_t firstPart = std::min(copied, cap - thisptr->m_readPos);
			memcpy(outputbuffer, thisptr->m_buffer.data() + thisptr->m_readPos, firstPart);
			if (copied > firstPart)
				memcpy((uint8*)outputbuffer + firstPart, thisptr->m_buffer.data(), copied - firstPart);
			thisptr->m_readPos = (thisptr->m_readPos + copied) % cap;
			thisptr->m_bufferedBytes -= copied;
			recoverFadeIn = thisptr->m_wasUnderrun;
			thisptr->m_wasUnderrun = (copied < size);
		}
		else
		{
			thisptr->m_wasUnderrun = true;
		}
	}

	if (copied == 0)
	{
		memset(outputbuffer, 0x00, size);
		s_underrunCallbacks.fetch_add(1, std::memory_order_relaxed);
		s_underrunBytes.fetch_add(size, std::memory_order_relaxed);
	}
	else
	{
		// Smooth 32-frame anti-click ramp on underrun recovery and underrun tail (fixes #38 8-fighter Smash crackle)
		if (recoverFadeIn && thisptr->m_bitsPerSample == 16)
		{
			auto* samples = static_cast<sint16*>(outputbuffer);
			const size_t copiedFrames = copied / bytesPerFrame;
			const size_t rampFrames = std::min<size_t>(copiedFrames, 32);
			for (size_t f = 0; f < rampFrames; ++f)
			{
				const float gain = (float)f / (float)rampFrames;
				for (uint32 ch = 0; ch < thisptr->m_channels; ++ch)
					samples[f * thisptr->m_channels + ch] = static_cast<sint16>(samples[f * thisptr->m_channels + ch] * gain);
			}
		}
		if (copied < size)
		{
			if (thisptr->m_bitsPerSample == 16)
			{
				auto* samples = static_cast<sint16*>(outputbuffer);
				const size_t copiedFrames = copied / bytesPerFrame;
				const size_t rampFrames = std::min<size_t>(copiedFrames, 32);
				const size_t startFrame = copiedFrames - rampFrames;
				for (size_t f = 0; f < rampFrames; ++f)
				{
					const float gain = 1.0f - (float)(f + 1) / (float)rampFrames;
					for (uint32 ch = 0; ch < thisptr->m_channels; ++ch)
						samples[(startFrame + f) * thisptr->m_channels + ch] = static_cast<sint16>(samples[(startFrame + f) * thisptr->m_channels + ch] * gain);
				}
			}
			memset((uint8*)outputbuffer + copied, 0x00, size - copied);
			s_underrunCallbacks.fetch_add(1, std::memory_order_relaxed);
			s_underrunBytes.fetch_add(size - copied, std::memory_order_relaxed);
		}
	}

	return nframes;
}

CubebAPI::CubebAPI(cubeb_devid devid, uint32 samplerate, uint32 channels, uint32 samples_per_block,
                   uint32 bits_per_sample)
	: IAudioAPI(samplerate, channels, samples_per_block, bits_per_sample)
{
	cubeb_stream_params output_params;

	output_params.format = CUBEB_SAMPLE_S16LE;
	output_params.rate = samplerate;
	output_params.channels = channels;
	output_params.prefs = CUBEB_STREAM_PREF_NONE;

	switch (channels)
	{
	case 8:
		output_params.layout = CUBEB_LAYOUT_3F4_LFE;
		break;
	case 6:
		output_params.layout = CUBEB_LAYOUT_3F2_LFE_BACK;
		break;
	case 4:
		output_params.layout = CUBEB_LAYOUT_QUAD;
		break;
	case 2:
		output_params.layout = CUBEB_LAYOUT_STEREO;
		break;
	default:
		output_params.layout = CUBEB_LAYOUT_MONO;
		break;
	}

	uint32 latency = 1;
	cubeb_get_min_latency(s_context, &output_params, &latency);
#if BOOST_OS_ANDROID
	// Provide >= 32 ms jitter headroom on Android so heavy multi-character CPU bursts (e.g. 8-player Smash Bros #38)
	// don't starve Cubeb's real-time audio callback
	latency = std::max<uint32>(latency, samplerate / 30);
#endif

	// Allocate fixed O(1) circular ring buffer (2x headroom so brief CPU catch-up bursts never drop blocks)
	m_buffer.resize((size_t)m_bytesPerBlock * kBlockCount * 2);
	m_readPos = 0;
	m_writePos = 0;
	m_bufferedBytes = 0;
	m_wasUnderrun = false;

	if (cubeb_stream_init(s_context, &m_stream, "Cemu Cubeb output",
	                      nullptr, nullptr,
	                      devid, &output_params,
	                      latency, data_cb, state_cb, this) != CUBEB_OK)
	{
		throw std::runtime_error("can't initialize cubeb device");
	}
}

CubebAPI::~CubebAPI()
{
	if (m_stream)
	{
		Stop();
		cubeb_stream_destroy(m_stream);
	}
}

bool CubebAPI::NeedAdditionalBlocks() const
{
	std::shared_lock lock(m_mutex);
	return m_bufferedBytes < GetAudioDelay() * m_bytesPerBlock;
}

bool CubebAPI::FeedBlock(sint16* data)
{
	{
		// once every ~5 s of audio: underruns since the last report
		static uint32 s_blocks = 0;
		static uint32 s_reports = 0;
		if (++s_blocks >= std::max<uint32>(1, 5 * m_samplerate / std::max<uint32>(1, m_samplesPerBlock)) && s_reports < 200)
		{
			s_blocks = 0;
			const uint32 underruns = s_underrunCallbacks.exchange(0);
			const uint64 bytes = s_underrunBytes.exchange(0);
			const uint32 dropped = s_droppedBlocks.exchange(0);
			if (underruns || dropped)
			{
				s_reports++;
				const double bytesPerMs = (double)m_samplerate * m_channels * (m_bitsPerSample / 8) / 1000.0;
				cemuLog_log(LogType::Force, "Audio: {} underruns ({:.0f} ms of silence inserted), {} blocks dropped in the last 5 s (queue target {} blocks)",
					underruns, bytesPerMs > 0 ? bytes / bytesPerMs : 0.0, dropped, GetAudioDelay());
			}
		}
	}
	std::unique_lock lock(m_mutex);
	const size_t cap = m_buffer.size();
	if (cap < m_bufferedBytes + m_bytesPerBlock)
	{
		cemuLog_logDebug(LogType::Force, "dropped direct sound block since too many buffers are queued");
		s_droppedBlocks.fetch_add(1, std::memory_order_relaxed);
		return false;
	}

	const uint8* src = reinterpret_cast<const uint8*>(data);
	const size_t firstPart = std::min<size_t>(m_bytesPerBlock, cap - m_writePos);
	memcpy(m_buffer.data() + m_writePos, src, firstPart);
	if (m_bytesPerBlock > firstPart)
		memcpy(m_buffer.data(), src + firstPart, m_bytesPerBlock - firstPart);
	m_writePos = (m_writePos + m_bytesPerBlock) % cap;
	m_bufferedBytes += m_bytesPerBlock;
	return true;
}

bool CubebAPI::Play()
{
	if (m_is_playing)
		return true;

	if (cubeb_stream_start(m_stream) == CUBEB_OK)
	{
		m_is_playing = true;
		return true;
	}

	return false;
}

bool CubebAPI::Stop()
{
	if (!m_is_playing)
		return true;

	if (cubeb_stream_stop(m_stream) == CUBEB_OK)
	{
		m_is_playing = false;
		return true;
	}

	return false;
}

void CubebAPI::Flush()
{
	std::unique_lock lock(m_mutex);
	m_readPos = 0;
	m_writePos = 0;
	m_bufferedBytes = 0;
	m_wasUnderrun = false;
}

void CubebAPI::SetVolume(sint32 volume)
{
	IAudioAPI::SetVolume(volume);
	cubeb_stream_set_volume(m_stream, (float)volume / 100.0f);
}


bool CubebAPI::InitializeStatic()
{
	if (cubeb_init(&s_context, "Cemu Cubeb", nullptr))
	{
		cemuLog_log(LogType::Force, "can't create cubeb audio api");
		return false;
	}
	return true;
}

void CubebAPI::Destroy()
{
	if (s_context)
		cubeb_destroy(s_context);
}

std::vector<IAudioAPI::DeviceDescriptionPtr> CubebAPI::GetDevices()
{
	std::vector<DeviceDescriptionPtr> result;
	// Add the default device to the list
	auto defaultDevice = std::make_shared<CubebDeviceDescription>(nullptr, "default", L"Default Device");
	result.emplace_back(defaultDevice);

	cubeb_device_collection devices;
	if (cubeb_enumerate_devices(s_context, CUBEB_DEVICE_TYPE_OUTPUT, &devices) != CUBEB_OK)
		return result;

	result.reserve(devices.count + 1); // The default device already occupies one element

	for (size_t i = 0; i < devices.count; ++i)
	{
		// const auto& device = devices.device[i];
		if (devices.device[i].state == CUBEB_DEVICE_STATE_ENABLED)
		{
			auto device = std::make_shared<CubebDeviceDescription>(devices.device[i].devid, devices.device[i].device_id,
																   boost::nowide::widen(
																	   devices.device[i].friendly_name));
			result.emplace_back(device);
		}
	}

	cubeb_device_collection_destroy(s_context, &devices);

	return result;
}
