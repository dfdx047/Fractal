// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

#include "JNIUtils.h"
#include "Cafe/SaveState/SaveState.h"
#include "Cafe/CafeSystem.h"

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeSaveState_saveState(JNIEnv* env, [[maybe_unused]] jclass clazz, jint slot, jbyteArray thumbPng)
{
	std::vector<uint8> thumb;
	if (thumbPng != nullptr)
	{
		const jsize len = env->GetArrayLength(thumbPng);
		if (len > 0)
		{
			thumb.resize(static_cast<size_t>(len));
			env->GetByteArrayRegion(thumbPng, 0, len, reinterpret_cast<jbyte*>(thumb.data()));
		}
	}
	return static_cast<jint>(SaveState::SaveToSlot(slot, thumb));
}

extern "C" [[maybe_unused]] JNIEXPORT jint JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeSaveState_loadState([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jint slot)
{
	return static_cast<jint>(SaveState::LoadFromSlot(slot));
}

extern "C" [[maybe_unused]] JNIEXPORT jboolean JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeSaveState_deleteState([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jlong titleId, jint slot)
{
	const TitleId tid = titleId != 0 ? static_cast<TitleId>(titleId) : CafeSystem::GetForegroundTitleId();
	return SaveState::DeleteSlot(tid, slot) ? JNI_TRUE : JNI_FALSE;
}

extern "C" [[maybe_unused]] JNIEXPORT jboolean JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeSaveState_hasUndoState([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz, jlong titleId)
{
	const TitleId tid = titleId != 0 ? static_cast<TitleId>(titleId) : CafeSystem::GetForegroundTitleId();
	return SaveState::HasUndoSlot(tid) ? JNI_TRUE : JNI_FALSE;
}

extern "C" [[maybe_unused]] JNIEXPORT jlong JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeSaveState_getLastOperationMs([[maybe_unused]] JNIEnv* env, [[maybe_unused]] jclass clazz)
{
	return static_cast<jlong>(SaveState::GetLastOperationMs());
}

extern "C" [[maybe_unused]] JNIEXPORT jlongArray JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeSaveState_getSlotMeta(JNIEnv* env, [[maybe_unused]] jclass clazz, jlong titleId, jint slot)
{
	const TitleId tid = titleId != 0 ? static_cast<TitleId>(titleId) : CafeSystem::GetForegroundTitleId();
	const auto info = SaveState::GetSlotInfo(tid, slot);
	const jlong vals[4] = {
		info.exists ? 1L : 0L,
		static_cast<jlong>(info.timestampUnix),
		static_cast<jlong>(info.fileSizeBytes),
		static_cast<jlong>(info.rpxHash),
	};
	jlongArray arr = env->NewLongArray(4);
	if (arr)
		env->SetLongArrayRegion(arr, 0, 4, vals);
	return arr;
}

extern "C" [[maybe_unused]] JNIEXPORT jbyteArray JNICALL
Java_dev_dfd_fractal_nativeinterface_NativeSaveState_getSlotThumbnail(JNIEnv* env, [[maybe_unused]] jclass clazz, jlong titleId, jint slot)
{
	const TitleId tid = titleId != 0 ? static_cast<TitleId>(titleId) : CafeSystem::GetForegroundTitleId();
	const auto info = SaveState::GetSlotInfo(tid, slot);
	if (!info.exists || info.thumbnailPng.empty())
		return nullptr;
	jbyteArray arr = env->NewByteArray(static_cast<jsize>(info.thumbnailPng.size()));
	if (arr)
		env->SetByteArrayRegion(arr, 0, static_cast<jsize>(info.thumbnailPng.size()), reinterpret_cast<const jbyte*>(info.thumbnailPng.data()));
	return arr;
}
