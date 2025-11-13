package com.attacktimer;

/*
 * Copyright (c) 2024, VitaLite Client
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import java.awt.Color;

@ConfigGroup("combatinsight")
public interface CombatInsightConfig extends Config
{
    @ConfigItem(
        position = 0,
        keyName = "enablePlugin",
        name = "Enable Combat Insight",
        description = "Enable the Combat Insight plugin"
    )
    default boolean enablePlugin()
    {
        return true;
    }

    @ConfigSection(
        name = "Attack Timer Settings",
        description = "Configure attack timer display options",
        position = 1
    )
    String attackTimerSection = "Attack Timer Settings";

    @ConfigItem(
        position = 1,
        keyName = "showOwnAttackTimer",
        name = "Show Own Attack Timer",
        description = "Display your own attack countdown timer",
        section = attackTimerSection
    )
    default boolean showOwnAttackTimer()
    {
        return true;
    }

    @ConfigItem(
        position = 2,
        keyName = "showTargetAttackTimer",
        name = "Show Target Attack Timer",
        description = "Display your target's attack countdown timer",
        section = attackTimerSection
    )
    default boolean showTargetAttackTimer()
    {
        return true;
    }

    @ConfigItem(
        position = 3,
        keyName = "attackTimerColor",
        name = "Attack Timer Color",
        description = "Color for attack timer text",
        section = attackTimerSection
    )
    default Color attackTimerColor()
    {
        return Color.YELLOW;
    }

    @ConfigSection(
        name = "HP Tracking Settings",
        description = "Configure health point display options",
        position = 2
    )
    String hpTrackingSection = "HP Tracking Settings";

    @ConfigItem(
        position = 1,
        keyName = "showHpTracking",
        name = "Show HP Tracking",
        description = "Display HP information for you and your target",
        section = hpTrackingSection
    )
    default boolean showHpTracking()
    {
        return true;
    }

    @ConfigItem(
        position = 2,
        keyName = "showEstimatedHp",
        name = "Show Estimated HP",
        description = "Show estimated HP values in addition to percentages",
        section = hpTrackingSection
    )
    default boolean showEstimatedHp()
    {
        return true;
    }

    @ConfigItem(
        position = 3,
        keyName = "hpColorHigh",
        name = "High HP Color",
        description = "Color for high HP (>75%)",
        section = hpTrackingSection
    )
    default Color hpColorHigh()
    {
        return Color.GREEN;
    }

    @ConfigItem(
        position = 4,
        keyName = "hpColorMedium",
        name = "Medium HP Color",
        description = "Color for medium HP (25-75%)",
        section = hpTrackingSection
    )
    default Color hpColorMedium()
    {
        return Color.YELLOW;
    }

    @ConfigItem(
        position = 5,
        keyName = "hpColorLow",
        name = "Low HP Color",
        description = "Color for low HP (<25%)",
        section = hpTrackingSection
    )
    default Color hpColorLow()
    {
        return Color.RED;
    }

    @ConfigSection(
        name = "Freeze & Immunity Settings",
        description = "Configure freeze and immunity timer display options",
        position = 3
    )
    String freezeSection = "Freeze & Immunity Settings";

    @ConfigItem(
        position = 1,
        keyName = "showFreezeTimers",
        name = "Show Freeze Timers",
        description = "Display freeze and immunity timers",
        section = freezeSection
    )
    default boolean showFreezeTimers()
    {
        return true;
    }

    @ConfigItem(
        position = 2,
        keyName = "frozenColor",
        name = "Frozen Color",
        description = "Color for frozen status",
        section = freezeSection
    )
    default Color frozenColor()
    {
        return new Color(100, 149, 237); // Cornflower blue
    }

    @ConfigItem(
        position = 3,
        keyName = "immuneColor",
        name = "Immunity Color",
        description = "Color for immunity status",
        section = freezeSection
    )
    default Color immuneColor()
    {
        return Color.ORANGE;
    }

    @ConfigSection(
        name = "PID Tracking Settings",
        description = "Configure PID (Priority) display options",
        position = 4
    )
    String pidSection = "PID Tracking Settings";

    @ConfigItem(
        position = 1,
        keyName = "showPidTracking",
        name = "Show PID Tracking",
        description = "Display PID (Priority) status between you and your target",
        section = pidSection
    )
    default boolean showPidTracking()
    {
        return true;
    }

    @ConfigItem(
        position = 2,
        keyName = "pidYouColor",
        name = "PID You Color",
        description = "Color when you have PID",
        section = pidSection
    )
    default Color pidYouColor()
    {
        return Color.GREEN;
    }

    @ConfigItem(
        position = 3,
        keyName = "pidOpponentColor",
        name = "PID Opponent Color",
        description = "Color when opponent has PID",
        section = pidSection
    )
    default Color pidOpponentColor()
    {
        return Color.RED;
    }

    @ConfigItem(
        position = 4,
        keyName = "pidFadeTicks",
        name = "PID Fade Ticks",
        description = "Number of ticks before PID status fades",
        section = pidSection
    )
    default int pidFadeTicks()
    {
        return 5;
    }

    @ConfigSection(
        name = "General Settings",
        description = "General plugin configuration options",
        position = 5
    )
    String generalSection = "General Settings";

    @ConfigItem(
        position = 1,
        keyName = "useSeconds",
        name = "Display in Seconds",
        description = "Show time in seconds instead of ticks (1 tick = 0.6 seconds)",
        section = generalSection
    )
    default boolean useSeconds()
    {
        return false;
    }

    @ConfigItem(
        position = 2,
        keyName = "overlayOpacity",
        name = "Overlay Background Opacity",
        description = "Opacity of the overlay background (0-255)",
        section = generalSection
    )
    default int overlayOpacity()
    {
        return 120;
    }

    @ConfigItem(
        position = 3,
        keyName = "overlayPosition",
        name = "Overlay Position",
        description = "Position of the combat insight overlay",
        section = generalSection
    )
    default OverlayPosition overlayPosition()
    {
        return OverlayPosition.TOP_LEFT;
    }

    enum OverlayPosition
    {
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT
    }
}