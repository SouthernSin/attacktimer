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

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.BackgroundComponent;
import net.runelite.client.ui.overlay.components.ComponentConstants;
import net.runelite.client.ui.overlay.components.TextComponent;

@Singleton
class CombatInsightOverlay extends Overlay
{
    private static final int TICK_DURATION_MS = 600; // 1 tick = 0.6 seconds
    private static final int LINE_HEIGHT = 16;
    private static final int PADDING = 4;
    private static final int MIN_WIDTH = 180;

    private final Client client;
    private final CombatInsightPlugin plugin;
    private final CombatInsightConfig config;

    @Inject
    private CombatInsightOverlay(final Client client, final CombatInsightPlugin plugin, final CombatInsightConfig config)
    {
        this.client = client;
        this.plugin = plugin;
        this.config = config;

        setPriority(OverlayPriority.HIGH);
        setLayer(OverlayLayer.UNDER_WIDGETS);
        setPosition(OverlayPosition.DYNAMIC);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!config.enablePlugin())
        {
            return null;
        }

        // Get current target
        Actor target = plugin.getCurrentTarget();
        if (target == null)
        {
            return null;
        }

        // Build overlay content
        StringBuilder content = new StringBuilder();
        int lines = 0;

        // Add HP tracking
        if (config.showHpTracking())
        {
            content.append(getHpDisplay(client.getLocalPlayer(), true));
            lines++;

            content.append(getHpDisplay(target, false));
            lines++;
        }

        // Add attack timers
        if (config.showOwnAttackTimer())
        {
            content.append(getAttackTimerDisplay(client.getLocalPlayer(), true));
            lines++;
        }

        if (config.showTargetAttackTimer())
        {
            content.append(getAttackTimerDisplay(target, false));
            lines++;
        }

        // Add freeze/immunity timers
        if (config.showFreezeTimers())
        {
            String ownFreezeDisplay = getFreezeDisplay(client.getLocalPlayer(), true);
            if (ownFreezeDisplay != null)
            {
                content.append(ownFreezeDisplay);
                lines++;
            }

            String targetFreezeDisplay = getFreezeDisplay(target, false);
            if (targetFreezeDisplay != null)
            {
                content.append(targetFreezeDisplay);
                lines++;
            }
        }

        // Add PID tracking
        if (config.showPidTracking())
        {
            String pidDisplay = getPidDisplay();
            if (pidDisplay != null)
            {
                content.append(pidDisplay);
                lines++;
            }
        }

        if (lines == 0)
        {
            return null;
        }

        // Calculate dimensions and position
        int height = lines * LINE_HEIGHT + (lines + 1) * PADDING;
        int width = MIN_WIDTH;
        
        // Get position based on config
        Point position = getOverlayPosition(width, height);
        
        // Draw background
        drawBackground(graphics, position, width, height);
        
        // Draw text content
        drawTextContent(graphics, content.toString(), position);

        return new Dimension(width, height);
    }

    private String getHpDisplay(Actor actor, boolean isPlayer)
    {
        if (actor == null)
        {
            return "";
        }

        CombatInsightPlugin.HealthTracker tracker = plugin.getHealthTrackers().get(actor);
        if (tracker == null)
        {
            return isPlayer ? "[HP: Unknown]" : "[Target HP: Unknown]";
        }

        int currentTick = client.getTickCount();
        
        // Check if data is recent (within last 10 ticks)
        if (currentTick - tracker.lastUpdateTick > 10)
        {
            return isPlayer ? "[HP: Stale]" : "[Target HP: Stale]";
        }

        int percentage = (int) (tracker.ratio * 100 / 255.0);
        Color color = getHpColor(percentage);
        
        String prefix = isPlayer ? "HP" : "Target HP";
        
        if (config.showEstimatedHp())
        {
            return String.format("[%s: %d%% (%d/99)]", prefix, percentage, tracker.estimatedHp);
        }
        else
        {
            return String.format("[%s: %d%%]", prefix, percentage);
        }
    }

    private String getAttackTimerDisplay(Actor actor, boolean isPlayer)
    {
        if (actor == null)
        {
            return "";
        }

        Integer nextAttackTick = plugin.getNextAttackTick().get(actor);
        if (nextAttackTick == null)
        {
            return "";
        }

        int currentTick = client.getTickCount();
        int ticksUntilAttack = nextAttackTick - currentTick;

        if (ticksUntilAttack <= 0)
        {
            return isPlayer ? "[Next Attack: Now!]" : "[Target Attack: Now!]";
        }

        String prefix = isPlayer ? "Next Attack" : "Target Attack";
        String timeString = formatTime(ticksUntilAttack);
        Color color = getAttackTimerColor(ticksUntilAttack);
        
        return String.format("[%s: %s]", prefix, timeString);
    }

    private String getFreezeDisplay(Actor actor, boolean isPlayer)
    {
        if (actor == null)
        {
            return null;
        }

        CombatInsightPlugin.FreezeTracker tracker = plugin.getFreezeTrackers().get(actor);
        if (tracker == null)
        {
            return null;
        }

        int currentTick = client.getTickCount();
        String prefix = isPlayer ? "" : "Target ";

        if (tracker.frozen)
        {
            int ticksRemaining = tracker.freezeEndTick - currentTick;
            if (ticksRemaining > 0)
            {
                String timeString = formatTime(ticksRemaining);
                return String.format("[%sFrozen: %s]", prefix, timeString);
            }
        }
        else if (tracker.immune)
        {
            int ticksRemaining = tracker.immunityEndTick - currentTick;
            if (ticksRemaining > 0)
            {
                String timeString = formatTime(ticksRemaining);
                return String.format("[%sImmune: %s]", prefix, timeString);
            }
        }

        return null;
    }

    private String getPidDisplay()
    {
        CombatInsightPlugin.PidTracker tracker = plugin.getPidTracker();
        if (tracker == null)
        {
            return null;
        }

        int currentTick = client.getTickCount();
        
        // Check if PID data is recent (within fade ticks)
        if (currentTick - tracker.lastComparisonTick > config.pidFadeTicks())
        {
            return null;
        }

        if (tracker.comparedThisTick)
        {
            if (tracker.youHavePid)
            {
                return "[PID: You]";
            }
            else
            {
                return "[PID: Opponent]";
            }
        }

        return null;
    }

    private Color getHpColor(int percentage)
    {
        if (percentage > 75)
        {
            return config.hpColorHigh();
        }
        else if (percentage >= 25)
        {
            return config.hpColorMedium();
        }
        else
        {
            return config.hpColorLow();
        }
    }

    private Color getAttackTimerColor(int ticksUntilAttack)
    {
        if (ticksUntilAttack <= 1)
        {
            return Color.RED; // Imminent
        }
        else if (ticksUntilAttack <= 2)
        {
            return Color.YELLOW; // Soon
        }
        else
        {
            return Color.GREEN; // Safe
        }
    }

    private String formatTime(int ticks)
    {
        if (config.useSeconds())
        {
            double seconds = ticks * TICK_DURATION_MS / 1000.0;
            return String.format("%.1fs", seconds);
        }
        else
        {
            return String.format("%dt", ticks);
        }
    }

    private Point getOverlayPosition(int width, int height)
    {
        Rectangle canvasBounds = client.getCanvas().getBounds();
        int x, y;

        switch (config.overlayPosition())
        {
            case TOP_RIGHT:
                x = (int) canvasBounds.getMaxX() - width - PADDING;
                y = PADDING;
                break;
            case BOTTOM_LEFT:
                x = PADDING;
                y = (int) canvasBounds.getMaxY() - height - PADDING;
                break;
            case BOTTOM_RIGHT:
                x = (int) canvasBounds.getMaxX() - width - PADDING;
                y = (int) canvasBounds.getMaxY() - height - PADDING;
                break;
            case TOP_LEFT:
            default:
                x = PADDING;
                y = PADDING;
                break;
        }

        return new Point(x, y);
    }

    private void drawBackground(Graphics2D graphics, Point position, int width, int height)
    {
        BackgroundComponent backgroundComponent = new BackgroundComponent();
        backgroundComponent.setBackgroundColor(new Color(0, 0, 0, config.overlayOpacity()));
        backgroundComponent.setRectangle(new Rectangle(position.x, position.y, width, height));
        backgroundComponent.render(graphics);
    }

    private void drawTextContent(Graphics2D graphics, String content, Point position)
    {
        String[] lines = content.split("\n");
        
        for (int i = 0; i < lines.length; i++)
        {
            String line = lines[i];
            if (line.isEmpty()) continue;

            int y = position.y + PADDING + (i + 1) * LINE_HEIGHT;
            
            // Determine color based on content
            Color textColor = Color.WHITE;
            
            if (line.contains("[HP:"))
            {
                // Extract percentage for HP coloring
                int percentIndex = line.indexOf("%");
                if (percentIndex > 0)
                {
                    int start = line.lastIndexOf(" ", percentIndex - 3) + 1;
                    String percentStr = line.substring(start, percentIndex);
                    try
                    {
                        int percentage = Integer.parseInt(percentStr);
                        textColor = getHpColor(percentage);
                    }
                    catch (NumberFormatException e)
                    {
                        textColor = Color.WHITE;
                    }
                }
            }
            else if (line.contains("[Next Attack:") || line.contains("[Target Attack:"))
            {
                // Extract ticks for attack timer coloring
                int ticksIndex = line.indexOf("t)");
                if (ticksIndex > 0)
                {
                    int start = line.lastIndexOf(" ", ticksIndex - 2) + 1;
                    String ticksStr = line.substring(start, ticksIndex);
                    try
                    {
                        int ticks = Integer.parseInt(ticksStr);
                        textColor = getAttackTimerColor(ticks);
                    }
                    catch (NumberFormatException e)
                    {
                        textColor = config.attackTimerColor();
                    }
                }
                else
                {
                    textColor = config.attackTimerColor();
                }
            }
            else if (line.contains("[Frozen:"))
            {
                textColor = config.frozenColor();
            }
            else if (line.contains("[Immune:"))
            {
                textColor = config.immuneColor();
            }
            else if (line.contains("[PID: You]"))
            {
                textColor = config.pidYouColor();
            }
            else if (line.contains("[PID: Opponent]"))
            {
                textColor = config.pidOpponentColor();
            }
            else if (line.contains("[Target"))
            {
                textColor = Color.CYAN; // Slightly different color for target info
            }

            TextComponent textComponent = new TextComponent();
            textComponent.setText(line);
            textComponent.setColor(textColor);
            textComponent.setPosition(new Point(position.x + PADDING, y));
            textComponent.render(graphics);
        }
    }
}