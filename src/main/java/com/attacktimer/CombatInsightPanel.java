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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.inject.Inject;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.materialtabs.MaterialTab;
import net.runelite.client.ui.components.materialtabs.MaterialTabGroup;
import net.runelite.api.Player;

/**
 * Optional panel for displaying detailed combat information
 * This provides a more comprehensive view than the overlay
 */
public class CombatInsightPanel extends PluginPanel
{
    private static final int TICK_DURATION_MS = 600;

    private final Client client;
    private final CombatInsightPlugin plugin;
    private final CombatInsightConfig config;

    private JLabel ownHpLabel;
    private JLabel targetHpLabel;
    private JLabel ownAttackLabel;
    private JLabel targetAttackLabel;
    private JLabel ownFreezeLabel;
    private JLabel targetFreezeLabel;
    private JLabel pidLabel;
    private JLabel statusLabel;

    @Inject
    public CombatInsightPanel(final Client client, final CombatInsightPlugin plugin, final CombatInsightConfig config)
    {
        this.client = client;
        this.plugin = plugin;
        this.config = config;

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setBackground(ColorScheme.DARK_GRAY_COLOR);

        add(createHeaderPanel(), BorderLayout.NORTH);
        add(createMainContentPanel(), BorderLayout.CENTER);
        add(createFooterPanel(), BorderLayout.SOUTH);
    }

    private JPanel createHeaderPanel()
    {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
        headerPanel.setBorder(new EmptyBorder(0, 0, 10, 0));

        JLabel titleLabel = new JLabel("Combat Insight");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(titleLabel.getFont().deriveFont(16f));
        headerPanel.add(titleLabel, BorderLayout.CENTER);

        return headerPanel;
    }

    private JPanel createMainContentPanel()
    {
        JPanel mainPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        mainPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

        // HP Section
        JPanel hpSection = createSectionPanel("Health Points");
        ownHpLabel = createInfoLabel("Your HP: --");
        targetHpLabel = createInfoLabel("Target HP: --");
        hpSection.add(ownHpLabel);
        hpSection.add(targetHpLabel);
        mainPanel.add(hpSection);

        // Attack Timer Section
        JPanel attackSection = createSectionPanel("Attack Timers");
        ownAttackLabel = createInfoLabel("Your Attack: --");
        targetAttackLabel = createInfoLabel("Target Attack: --");
        attackSection.add(ownAttackLabel);
        attackSection.add(targetAttackLabel);
        mainPanel.add(attackSection);

        // Freeze/Immunity Section
        JPanel freezeSection = createSectionPanel("Freeze Status");
        ownFreezeLabel = createInfoLabel("Your Status: Free");
        targetFreezeLabel = createInfoLabel("Target Status: Free");
        freezeSection.add(ownFreezeLabel);
        freezeSection.add(targetFreezeLabel);
        mainPanel.add(freezeSection);

        // PID Section
        JPanel pidSection = createSectionPanel("Priority");
        pidLabel = createInfoLabel("PID: Unknown");
        pidLabel.setForeground(Color.YELLOW);
        pidSection.add(pidLabel);
        mainPanel.add(pidSection);

        return mainPanel;
    }

    private JPanel createSectionPanel(String title)
    {
        JPanel sectionPanel = new JPanel(new BorderLayout());
        sectionPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        sectionPanel.setBorder(new EmptyBorder(5, 5, 5, 5));

        JLabel sectionTitle = new JLabel(title);
        sectionTitle.setForeground(ColorScheme.BRAND_ORANGE);
        sectionTitle.setFont(sectionTitle.getFont().deriveFont(12f));
        sectionPanel.add(sectionTitle, BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new GridLayout(0, 1, 2, 2));
        contentPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        sectionPanel.add(contentPanel, BorderLayout.CENTER);

        return sectionPanel;
    }

    private JLabel createInfoLabel(String text)
    {
        JLabel label = new JLabel(text);
        label.setForeground(Color.LIGHT_GRAY);
        label.setFont(label.getFont().deriveFont(11f));
        label.setBorder(new EmptyBorder(2, 10, 2, 2));
        return label;
    }

    private JPanel createFooterPanel()
    {
        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
        footerPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        statusLabel = new JLabel("Waiting for combat...");
        statusLabel.setForeground(Color.GRAY);
        statusLabel.setFont(statusLabel.getFont().deriveFont(10f));
        footerPanel.add(statusLabel, BorderLayout.CENTER);

        return footerPanel;
    }

    /**
     * Updates the panel with current combat information
     * This should be called periodically (e.g., every game tick)
     */
    public void updatePanel()
    {
        if (!SwingUtilities.isEventDispatchThread())
        {
            SwingUtilities.invokeLater(this::updatePanel);
            return;
        }

        Actor target = plugin.getCurrentTarget();
        if (target == null)
        {
            resetLabels();
            statusLabel.setText("No target selected");
            return;
        }

        updateHpLabels();
        updateAttackLabels();
        updateFreezeLabels();
        updatePidLabel();
        updateStatusLabel();
    }

    private void updateHpLabels()
    {
        // Player HP
        CombatInsightPlugin.HealthTracker playerTracker = plugin.getHealthTrackers().get(client.getLocalPlayer());
        if (playerTracker != null)
        {
            int currentTick = client.getTickCount();
            if (currentTick - playerTracker.lastUpdateTick <= 10) // Recent data
            {
                int percentage = (int) (playerTracker.ratio * 100 / 255.0);
                Color hpColor = getHpColor(percentage);
                ownHpLabel.setText(String.format("Your HP: %d%% (%d/99)", percentage, playerTracker.estimatedHp));
                ownHpLabel.setForeground(hpColor);
            }
            else
            {
                ownHpLabel.setText("Your HP: Stale");
                ownHpLabel.setForeground(Color.GRAY);
            }
        }
        else
        {
            ownHpLabel.setText("Your HP: Unknown");
            ownHpLabel.setForeground(Color.GRAY);
        }

        // Target HP
        Actor target = plugin.getCurrentTarget();
        CombatInsightPlugin.HealthTracker targetTracker = plugin.getHealthTrackers().get(target);
        if (targetTracker != null)
        {
            int currentTick = client.getTickCount();
            if (currentTick - targetTracker.lastUpdateTick <= 10) // Recent data
            {
                int percentage = (int) (targetTracker.ratio * 100 / 255.0);
                Color hpColor = getHpColor(percentage);
                targetHpLabel.setText(String.format("Target HP: %d%% (%d/99)", percentage, targetTracker.estimatedHp));
                targetHpLabel.setForeground(hpColor);
            }
            else
            {
                targetHpLabel.setText("Target HP: Stale");
                targetHpLabel.setForeground(Color.GRAY);
            }
        }
        else
        {
            targetHpLabel.setText("Target HP: Unknown");
            targetHpLabel.setForeground(Color.GRAY);
        }
    }

    private void updateAttackLabels()
    {
        // Player Attack Timer
        Integer playerNextAttack = plugin.getNextAttackTick().get(client.getLocalPlayer());
        if (playerNextAttack != null)
        {
            int currentTick = client.getTickCount();
            int ticksUntilAttack = playerNextAttack - currentTick;
            String timeString = formatTime(ticksUntilAttack);
            Color timerColor = getAttackTimerColor(ticksUntilAttack);
            ownAttackLabel.setText(String.format("Your Attack: %s", timeString));
            ownAttackLabel.setForeground(timerColor);
        }
        else
        {
            ownAttackLabel.setText("Your Attack: --");
            ownAttackLabel.setForeground(Color.GRAY);
        }

        // Target Attack Timer
        Actor target = plugin.getCurrentTarget();
        Integer targetNextAttack = plugin.getNextAttackTick().get(target);
        if (targetNextAttack != null)
        {
            int currentTick = client.getTickCount();
            int ticksUntilAttack = targetNextAttack - currentTick;
            String timeString = formatTime(ticksUntilAttack);
            Color timerColor = getAttackTimerColor(ticksUntilAttack);
            targetAttackLabel.setText(String.format("Target Attack: %s", timeString));
            targetAttackLabel.setForeground(timerColor);
        }
        else
        {
            targetAttackLabel.setText("Target Attack: --");
            targetAttackLabel.setForeground(Color.GRAY);
        }
    }

    private void updateFreezeLabels()
    {
        // Player Freeze Status
        CombatInsightPlugin.FreezeTracker playerTracker = plugin.getFreezeTrackers().get(client.getLocalPlayer());
        if (playerTracker != null)
        {
            int currentTick = client.getTickCount();
            if (playerTracker.frozen)
            {
                int ticksRemaining = playerTracker.freezeEndTick - currentTick;
                if (ticksRemaining > 0)
                {
                    String timeString = formatTime(ticksRemaining);
                    ownFreezeLabel.setText(String.format("Your Status: Frozen (%s)", timeString));
                    ownFreezeLabel.setForeground(config.frozenColor());
                }
            }
            else if (playerTracker.immune)
            {
                int ticksRemaining = playerTracker.immunityEndTick - currentTick;
                if (ticksRemaining > 0)
                {
                    String timeString = formatTime(ticksRemaining);
                    ownFreezeLabel.setText(String.format("Your Status: Immune (%s)", timeString));
                    ownFreezeLabel.setForeground(config.immuneColor());
                }
            }
            else
            {
                ownFreezeLabel.setText("Your Status: Free");
                ownFreezeLabel.setForeground(Color.GREEN);
            }
        }
        else
        {
            ownFreezeLabel.setText("Your Status: Free");
            ownFreezeLabel.setForeground(Color.GREEN);
        }

        // Target Freeze Status
        Actor target = plugin.getCurrentTarget();
        CombatInsightPlugin.FreezeTracker targetTracker = plugin.getFreezeTrackers().get(target);
        if (targetTracker != null)
        {
            int currentTick = client.getTickCount();
            if (targetTracker.frozen)
            {
                int ticksRemaining = targetTracker.freezeEndTick - currentTick;
                if (ticksRemaining > 0)
                {
                    String timeString = formatTime(ticksRemaining);
                    targetFreezeLabel.setText(String.format("Target Status: Frozen (%s)", timeString));
                    targetFreezeLabel.setForeground(config.frozenColor());
                }
            }
            else if (targetTracker.immune)
            {
                int ticksRemaining = targetTracker.immunityEndTick - currentTick;
                if (ticksRemaining > 0)
                {
                    String timeString = formatTime(ticksRemaining);
                    targetFreezeLabel.setText(String.format("Target Status: Immune (%s)", timeString));
                    targetFreezeLabel.setForeground(config.immuneColor());
                }
            }
            else
            {
                targetFreezeLabel.setText("Target Status: Free");
                targetFreezeLabel.setForeground(Color.GREEN);
            }
        }
        else
        {
            targetFreezeLabel.setText("Target Status: Free");
            targetFreezeLabel.setForeground(Color.GREEN);
        }
    }

    private void updatePidLabel()
    {
        CombatInsightPlugin.PidTracker tracker = plugin.getPidTracker();
        if (tracker == null)
        {
            pidLabel.setText("PID: Unknown");
            pidLabel.setForeground(Color.GRAY);
            return;
        }

        int currentTick = client.getTickCount();
        
        // Check if PID data is recent (within fade ticks)
        if (currentTick - tracker.lastComparisonTick > config.pidFadeTicks())
        {
            pidLabel.setText("PID: Stale");
            pidLabel.setForeground(Color.GRAY);
            return;
        }

        if (tracker.comparedThisTick)
        {
            if (tracker.youHavePid)
            {
                pidLabel.setText("PID: You have priority");
                pidLabel.setForeground(config.pidYouColor());
            }
            else
            {
                pidLabel.setText("PID: Opponent has priority");
                pidLabel.setForeground(config.pidOpponentColor());
            }
        }
        else
        {
            pidLabel.setText("PID: Waiting for comparison");
            pidLabel.setForeground(Color.YELLOW);
        }
    }

    private void updateStatusLabel()
    {
        Actor target = plugin.getCurrentTarget();
        if (target instanceof Player)
        {
            statusLabel.setText("In combat with: " + ((Player) target).getName());
        }
        else if (target instanceof net.runelite.api.NPC)
        {
            statusLabel.setText("In combat with: " + ((net.runelite.api.NPC) target).getName());
        }
        else
        {
            statusLabel.setText("In combat with: Unknown target");
        }
    }

    private void resetLabels()
    {
        ownHpLabel.setText("Your HP: --");
        ownHpLabel.setForeground(Color.GRAY);
        targetHpLabel.setText("Target HP: --");
        targetHpLabel.setForeground(Color.GRAY);
        ownAttackLabel.setText("Your Attack: --");
        ownAttackLabel.setForeground(Color.GRAY);
        targetAttackLabel.setText("Target Attack: --");
        targetAttackLabel.setForeground(Color.GRAY);
        ownFreezeLabel.setText("Your Status: Free");
        ownFreezeLabel.setForeground(Color.GREEN);
        targetFreezeLabel.setText("Target Status: Free");
        targetFreezeLabel.setForeground(Color.GREEN);
        pidLabel.setText("PID: Unknown");
        pidLabel.setForeground(Color.GRAY);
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
}