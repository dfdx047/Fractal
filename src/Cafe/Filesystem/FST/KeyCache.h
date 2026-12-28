#pragma once

void KeyCache_Prepare();
void KeyCache_Reload();
sint32 KeyCache_GetCount();

uint8* KeyCache_GetAES128(sint32 index);