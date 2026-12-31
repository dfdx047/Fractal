// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

#include "JNIUtils.h"
#include "config/CemuConfig.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/FrameGenPacer.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/FrameGenVk.h"
#include "Cafe/HW/Latte/Renderer/Vulkan/FrameGen/LosslessDll.h"

extern "C" [[maybe_unused]] JNIEXPORT jstring JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getLosslessDllPath(JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return JNIUtils::ToJString(env, LosslessDll::GetInstalledPath().string());
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_validateLosslessDll(JNIEnv* env, [[maybe_unused]] jclass clazz, jstring path)
{
	return static_cast<jint>(LosslessDll::Validate(JNIUtils::FromJString(env, path)));
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getInstalledLosslessDllStatus([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jint>(LosslessDll::GetInstalledStatus());
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_notifyLosslessDllChanged([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	LosslessDll::NotifyChanged();
}

extern "C" [[maybe_unused]] JNIEXPORT jboolean JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_removeLosslessDll([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return LosslessDll::RemoveInstalled();
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getRuntimeStatus([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jint>(FrameGenVk::GetRuntimeStatus());
}

extern "C" [[maybe_unused]] JNIEXPORT jboolean JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_isEnabled([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return FrameGenSettings::IsEnabled() ? JNI_TRUE : JNI_FALSE;
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setEnabled([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jboolean enabled)
{
	GetConfig().frame_gen.enabled = enabled;
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getMultiplier([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jint>(FrameGenSettings::Multiplier());
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setMultiplier([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint multiplier)
{
	GetConfig().frame_gen.multiplier = std::clamp<sint32>(multiplier, FrameGenSettings::MIN_MULTIPLIER, FrameGenSettings::MAX_MULTIPLIER);
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getTargetRate([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jint>(FrameGenSettings::TargetRate());
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setTargetRate([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint targetRate)
{
	GetConfig().frame_gen.target_rate = std::max<sint32>(0, targetRate);
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getFlowScale([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return FrameGenSettings::FlowScalePercentage();
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setFlowScale([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint flowScale)
{
	GetConfig().frame_gen.flow_scale = flowScale <= 0 ? 0 : std::clamp<sint32>(flowScale, 25, 100);
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getEngine([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jint>(FrameGenSettings::ActiveEngine());
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setEngine([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint engine)
{
	GetConfig().frame_gen.engine = std::clamp<sint32>(engine, 0, 1);
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getZeroFgMode([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jint>(FrameGenSettings::ZeroFgMode());
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setZeroFgMode([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint mode)
{
	GetConfig().frame_gen.zerofg_mode = std::clamp<sint32>(mode, 1, 3);
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getZeroFgMaxHeight([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return FrameGenSettings::ZeroFgMaxHeight();
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setZeroFgMaxHeight([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint maxHeight)
{
	GetConfig().frame_gen.zerofg_max_height = std::max<sint32>(0, maxHeight);
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getZeroFgBackend([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jint>(FrameGenSettings::ZeroFgBackendMode());
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setZeroFgBackend([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint backend)
{
	GetConfig().frame_gen.zerofg_backend = std::clamp<sint32>(backend, 0, 2);
}

extern "C" [[maybe_unused]] JNIEXPORT void JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_setDisplayRefreshRate([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jfloat hz)
{
	FrameGenSettings::SetDisplayRefreshRate(hz);
}

extern "C" [[maybe_unused]] JNIEXPORT jfloat JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeFrameGen_getPresentedFps([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return FrameGenVk::GetPresentedFps();
}
