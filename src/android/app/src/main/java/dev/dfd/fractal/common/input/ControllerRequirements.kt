// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.common.input

import dev.dfd.fractal.nativeinterface.NativeInput.EmulatedControllerType

/** Known Wii U per-title controller requirements to protect players from unresponsive controller setups. */
object ControllerRequirements {
    enum class Requirement {
        /** Title strictly requires Wii U GamePad (VPAD) for core gameplay, screen, or gyro. */
        GAMEPAD_REQUIRED,
        /** Title requires Wii Remote (WPAD) and ignores the GamePad in gameplay. */
        WIIMOTE_REQUIRED,
        /** Title works with Pro/Classic too, but certain shrines/menus/features strongly prefer GamePad. */
        GAMEPAD_RECOMMENDED,
    }

    data class TitleRequirement(
        val requirement: Requirement,
        val recommendedControllerType: Int,
        val titleHint: String,
    )

    // Lower 32-bit unique title IDs (covers USA / EUR / JPN base titles cleanly via 0x00050000_XXXXXXXX)
    private val byTitleId: Map<Long, TitleRequirement> = buildMap {
        fun add(req: Requirement, type: Int, hint: String, vararg ids: Long) {
            val entry = TitleRequirement(req, type, hint)
            for (id in ids) put(id, entry)
        }

        // GamePad strictly required
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Star Fox Zero",
            0x00050000101b0400L, 0x00050000101b0500L, 0x00050000101b0300L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Splatoon",
            0x0005000010176900L, 0x0005000010176a00L, 0x0005000010162b00L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Captain Toad: Treasure Tracker",
            0x0005000010180600L, 0x0005000010180700L, 0x0005000010180500L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Game & Wario",
            0x0005000010102d00L, 0x0005000010102e00L, 0x0005000010102c00L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Nintendo Land",
            0x0005000010102000L, 0x0005000010102100L, 0x0005000010101f00L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Kirby and the Rainbow Curse",
            0x00050000101ab400L, 0x00050000101ab500L, 0x0005000010186f00L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Fatal Frame: Maiden of Black Water",
            0x00050000101d0300L, 0x00050000101d0400L, 0x0005000010150000L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "ZombiU",
            0x000500001010dd00L, 0x000500001010ef00L, 0x0005000010113400L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Super Mario Maker",
            0x000500001018dc00L, 0x000500001018dd00L, 0x000500001018db00L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "Paper Mario: Color Splash",
            0x00050000101f5d00L, 0x00050000101f5e00L, 0x00050000101f5c00L,
        )
        add(
            Requirement.GAMEPAD_REQUIRED, EmulatedControllerType.VPAD, "LEGO City Undercover",
            0x000500001010a600L, 0x000500001010a700L, 0x000500001010a500L,
        )

        // Wiimote strictly required
        add(
            Requirement.WIIMOTE_REQUIRED, EmulatedControllerType.WIIMOTE, "Wii Sports Club",
            0x0005000010144d00L, 0x0005000010144e00L, 0x0005000010144c00L,
        )
        add(
            Requirement.WIIMOTE_REQUIRED, EmulatedControllerType.WIIMOTE, "Just Dance 2019",
            0x0005000010214800L, 0x0005000010214900L,
        )
        add(
            Requirement.WIIMOTE_REQUIRED, EmulatedControllerType.WIIMOTE, "Wii Party U",
            0x0005000010148300L, 0x0005000010148400L, 0x0005000010148200L,
        )

        // GamePad recommended (e.g. gyro shrines, map/inventory touch)
        add(
            Requirement.GAMEPAD_RECOMMENDED, EmulatedControllerType.VPAD, "The Legend of Zelda: Breath of the Wild",
            0x00050000101c9400L, 0x00050000101c9500L, 0x00050000101c9300L,
        )
        add(
            Requirement.GAMEPAD_RECOMMENDED, EmulatedControllerType.VPAD, "Xenoblade Chronicles X",
            0x00050000101c4d00L, 0x00050000101c4e00L, 0x0005000010116100L,
        )
        add(
            Requirement.GAMEPAD_RECOMMENDED, EmulatedControllerType.VPAD, "Pikmin 3",
            0x000500001012bd00L, 0x000500001012be00L, 0x000500001012bc00L,
        )
    }

    fun lookup(titleId: Long): TitleRequirement? = byTitleId[titleId]

    fun isIncompatible(titleId: Long, currentControllerType: Int): TitleRequirement? {
        val req = byTitleId[titleId] ?: return null
        return when (req.requirement) {
            Requirement.GAMEPAD_REQUIRED ->
                if (currentControllerType != EmulatedControllerType.VPAD) req else null
            Requirement.WIIMOTE_REQUIRED ->
                if (currentControllerType != EmulatedControllerType.WIIMOTE) req else null
            Requirement.GAMEPAD_RECOMMENDED -> null
        }
    }
}
