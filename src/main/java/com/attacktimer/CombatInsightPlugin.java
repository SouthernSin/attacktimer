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

import com.google.common.collect.ImmutableMap;
import com.google.inject.Provides;
import java.awt.Color;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Actor;
import net.runelite.api.Client;
// import net.runelite.api.Player;
import net.runelite.api.Hitsplat;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.events.AnimationChanged;
// import net.runelite.api.events.ActorHealthChanged; // Not available, using HitsplatApplied instead
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GraphicChanged;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.PluginPanel;

@PluginDescriptor(
    name = "Combat Insight",
    description = "Tracks PvP combat information including attack timers, HP, freeze timers, and PID",
    tags = {"pvp", "combat", "timers", "pid", "freeze", "hp"}
)
public class CombatInsightPlugin extends Plugin
{
    // Freeze spell GFX IDs and their durations in ticks - Using your exact values
    private static final Map<Integer, Integer> FREEZE_SPELLS = new ImmutableMap.Builder<Integer, Integer>()
        .put(369, 33)    // Ice Barrage GFX - 33 ticks (19.8 seconds)
        .put(367, 25)      // Ice Blitz GFX - 25 ticks (15 seconds)
        .put(363, 17)      // Ice Burst GFX - 17 ticks (10.2 seconds)
        .put(361, 13)       // Ice Rush GFX - 13 ticks (7.8 seconds)
        .put(179, 25)       // Entangle GFX - 25 ticks (15 seconds)
        .put(180, 17)          // Snare GFX - 17 ticks (10.2 seconds)
        .put(177, 17)           // Bind GFX - 17 ticks (10.2 seconds)
        .build();

    // Weapon attack speeds in ticks
    private static final Map<Integer, Integer> WEAPON_SPEEDS = new ImmutableMap.Builder<Integer, Integer>()
        .put(4151, 4)    // Abyssal Whip
        .put(12002, 4)   // Abyssal Tentacle
        .put(13265, 4)   // Abyssal Bludgeon
        .put(4587, 5)    // Dragon Scimitar
        .put(5668, 4)    // Dragon Dagger
        .put(5698, 3)    // Dragon Dagger (p++)
        .put(11785, 4)   // Armadyl Crossbow
        .put(12926, 5)   // Toxic Blowpipe
        .put(11824, 7)   // Ballista
        .put(13652, 4)   // Dragon Claws
        .build();

    // Default attack speed if weapon not found (4 ticks = scimitar/whip speed)
    private static final int DEFAULT_ATTACK_SPEED = 4;

    // Freeze immunity duration in ticks
    private static final int FREEZE_IMMUNITY_DURATION = 5;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private CombatInsightOverlay overlay;

    @Inject
    private CombatInsightConfig config;

    @Inject
    private Client client;

    @Inject
    private CombatInsightPanel panel;

    // Tracking maps for different actors
    private Map<Actor, Integer> nextAttackTick = new java.util.HashMap<>();
    private Map<Actor, HealthTracker> healthTrackers = new java.util.HashMap<>();
    private Map<Actor, FreezeTracker> freezeTrackers = new java.util.HashMap<>();

    // PID tracking
    private PidTracker pidTracker = new PidTracker();
    private Actor currentTarget;
    private int lastSelfHitTick = -1;
    private int lastTargetHitTick = -1;

    // Health tracking class
    public static class HealthTracker
    {
        public double ratio;
        public int estimatedHp;
        public int lastUpdateTick;

        public HealthTracker(double ratio, int estimatedHp, int currentTick)
        {
            this.ratio = ratio;
            this.estimatedHp = estimatedHp;
            this.lastUpdateTick = currentTick;
        }
    }

    // Freeze tracking class
    public static class FreezeTracker
    {
        public boolean frozen;
        public boolean immune;
        public int freezeEndTick;
        public int immunityEndTick;

        public FreezeTracker()
        {
            this.frozen = false;
            this.immune = false;
            this.freezeEndTick = -1;
            this.immunityEndTick = -1;
        }
    }

    // PID tracking class
    public static class PidTracker
    {
        public int lastComparisonTick;
        public boolean youHavePid;
        public boolean comparedThisTick;

        public PidTracker()
        {
            this.lastComparisonTick = -1;
            this.youHavePid = false;
            this.comparedThisTick = false;
        }
    }

    @Provides
    CombatInsightConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(CombatInsightConfig.class);
    }

    @Subscribe
    public void onAnimationChanged(AnimationChanged event)
    {
        Actor actor = event.getActor();
        if (actor == null || !isValidCombatActor(actor))
        {
            return;
        }

        int animationId = actor.getAnimation();
        if (animationId == -1)
        {
            return;
        }

        // Detect attack animations and set next attack tick
        if (isAttackAnimation(animationId))
        {
            int attackSpeed = getAttackSpeed(actor);
            int nextTick = client.getTickCount() + attackSpeed;
            nextAttackTick.put(actor, nextTick);
        }
    }

    @Subscribe
    public void onProjectileMoved(ProjectileMoved event)
    {
        Projectile projectile = event.getProjectile();
        if (projectile == null)
        {
            return;
        }

        Actor target = projectile.getInteracting();
        if (target == null || !isValidCombatActor(target))
        {
            return;
        }

        // Use projectile movement to detect attacks (for ranged/magic)
        int attackSpeed = getAttackSpeed(projectile);
        int nextTick = client.getTickCount() + attackSpeed;
        nextAttackTick.put(target, nextTick);
    }

    // HP tracking is now handled in HitsplatApplied event since ActorHealthChanged is not available

    @Subscribe
    public void onHitsplatApplied(HitsplatApplied event)
    {
        Actor actor = event.getActor();
        if (actor == null || !isValidCombatActor(actor))
        {
            return;
        }

        Hitsplat hitsplat = event.getHitsplat();
        if (hitsplat == null)
        {
            return;
        }

        int currentTick = client.getTickCount();

        // Initialize HP tracker if not exists
        HealthTracker tracker = healthTrackers.computeIfAbsent(actor, 
            k -> new HealthTracker(1.0, 99, currentTick));

        // Reset PID comparison flag each new tick
        if (currentTick != pidTracker.lastComparisonTick)
        {
            pidTracker.lastComparisonTick = currentTick;
            pidTracker.comparedThisTick = false;
        }

        // PID detection logic
        if (actor == client.getLocalPlayer())
        {
            if (!pidTracker.comparedThisTick && lastTargetHitTick == currentTick)
            {
                pidTracker.youHavePid = false; // target's hit landed first
                pidTracker.comparedThisTick = true;
            }
            else
            {
                lastSelfHitTick = currentTick;
            }
        }
        else if (actor == currentTarget)
        {
            if (!pidTracker.comparedThisTick && lastSelfHitTick == currentTick)
            {
                pidTracker.youHavePid = true; // you hit first
                pidTracker.comparedThisTick = true;
            }
            else
            {
                lastTargetHitTick = currentTick;
            }
        }

        // Update HP based on hitsplat
        int damage = hitsplat.getAmount();
        tracker.estimatedHp = Math.max(0, tracker.estimatedHp - damage);
        tracker.lastUpdateTick = currentTick;

        // Update health ratio if possible (Actor has getHealthRatio method)
        try
        {
            int healthRatio = actor.getHealthRatio();
            if (healthRatio >= 0 && healthRatio <= 255)
            {
                tracker.ratio = healthRatio;
                // Re-estimate HP based on ratio for accuracy
                if (healthRatio == 0)
                {
                    tracker.estimatedHp = 0;
                }
                else
                {
                    tracker.estimatedHp = (int) Math.ceil(healthRatio * 99 / 255.0);
                }
            }
        }
        catch (Exception e)
        {
            // getHealthRatio might not be available, continue with hitsplat-based tracking
        }
    }

    @Subscribe
    public void onGraphicChanged(GraphicChanged event)
    {
        Actor actor = event.getActor();
        if (actor == null || !isValidCombatActor(actor))
        {
            return;
        }

        // Check for freeze spells on actor
        try
        {
            int graphicId = actor.getGraphic();
            Integer freezeDuration = FREEZE_SPELLS.get(graphicId);

            if (freezeDuration != null)
            {
                FreezeTracker tracker = freezeTrackers.computeIfAbsent(actor, k -> new FreezeTracker());
                int currentTick = client.getTickCount();

                // IMPORTANT: Ignore duplicate freezes during active freeze/immunity
                // This prevents re-applying freeze when someone is already frozen/immune
                if (tracker.frozen || tracker.immune)
                {
                    return;
                }

                tracker.frozen = true;
                tracker.immune = false;
                tracker.freezeEndTick = currentTick + freezeDuration;
                tracker.immunityEndTick = tracker.freezeEndTick + FREEZE_IMMUNITY_DURATION;
            }
        }
        catch (Exception e)
        {
            // getGraphic method not available, try alternative approach
        }

        // Also check if the actor has spot animations (for freeze spells that use spotanim)
        try
        {
            if (actor.getSpotAnimation() != -1)
            {
                int spotAnimId = actor.getSpotAnimation();
                Integer freezeDuration = FREEZE_SPELLS.get(spotAnimId);

                if (freezeDuration != null)
                {
                    FreezeTracker tracker = freezeTrackers.computeIfAbsent(actor, k -> new FreezeTracker());
                    int currentTick = client.getTickCount();

                    // Ignore duplicate freezes during active freeze/immunity
                    if (tracker.frozen || tracker.immune)
                    {
                        return;
                    }

                    tracker.frozen = true;
                    tracker.immune = false;
                    tracker.freezeEndTick = currentTick + freezeDuration;
                    tracker.immunityEndTick = tracker.freezeEndTick + FREEZE_IMMUNITY_DURATION;
                }
            }
        }
        catch (Exception e)
        {
            // getSpotAnimation method not available
        }
    }

    @Subscribe
    public void onInteractingChanged(InteractingChanged event)
    {
        Actor source = event.getSource();
        Actor target = event.getTarget();

        if (source == client.getLocalPlayer() && target != null && isValidCombatActor(target))
        {
            currentTarget = target;
        }
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        int currentTick = client.getTickCount();

        // Update freeze and immunity states
        freezeTrackers.values().forEach(tracker -> {
            if (tracker.frozen && currentTick >= tracker.freezeEndTick)
            {
                tracker.frozen = false;
                tracker.immune = true;
            }
            else if (tracker.immune && currentTick >= tracker.immunityEndTick)
            {
                tracker.immune = false;
            }
        });

        // Update panel if available
        if (panel != null)
        {
            panel.updatePanel();
        }

        // Clean up old data
        cleanupOldData(currentTick);
    }

    private boolean isValidCombatActor(Actor actor)
    {
        return actor instanceof Player || actor instanceof NPC;
    }

    private boolean isAttackAnimation(int animationId)
    {
        // Common attack animations for various weapons
        // Melee weapons
        if (animationId >= 412 && animationId <= 427) return true; // Scimitar animations
        if (animationId >= 386 && animationId <= 401) return true; // Longsword animations
        if (animationId >= 390 && animationId <= 401) return true; // 2h sword animations
        if (animationId == 451) return true; // Dragon dagger
        if (animationId == 1060 || animationId == 1061) return true; // Dragon claws
        
        // Ranged weapons
        if (animationId >= 426 && animationId <= 430) return true; // Crossbow animations
        if (animationId == 2614 || animationId == 2615) return true; // Blowpipe
        if (animationId == 1172 || animationId == 1173) return true; // Ballista
        
        // Magic casting
        if (animationId >= 711 && animationId <= 716) return true; // Modern spellbook casting
        if (animationId >= 1979 && animationId <= 1990) return true; // Ancient spellbook casting
        
        // Basic fallback range
        return animationId >= 400 && animationId <= 2000;
    }

    private int getAttackSpeed(Actor actor)
    {
        if (actor == null)
        {
            return DEFAULT_ATTACK_SPEED;
        }

        int animationId = actor.getAnimation();
        
        // Weapon-specific attack speeds based on animations
        // Scimitars and whips (4 ticks)
        if (animationId >= 412 && animationId <= 427) return 4;
        if (animationId == 1658) return 4; // Whip
        
        // Daggers (3 ticks for spec, 4 ticks normally)
        if (animationId == 451) return 3; // Dragon dagger spec
        if (animationId == 401) return 4; // Regular dagger
        
        // Crossbows (5 ticks)
        if (animationId >= 426 && animationId <= 430) return 5;
        
        // Ballista (7 ticks)
        if (animationId == 1172 || animationId == 1173) return 7;
        
        // Dragon claws (4 ticks)
        if (animationId == 1060 || animationId == 1061) return 4;
        
        // Magic (5 ticks for most spells)
        if (animationId >= 711 && animationId <= 716) return 5;
        if (animationId >= 1979 && animationId >= 1990) return 5;
        
        // Default speed
        return DEFAULT_ATTACK_SPEED;
    }

    private int getAttackSpeed(Projectile projectile)
    {
        if (projectile == null)
        {
            return DEFAULT_ATTACK_SPEED;
        }

        int projectileId = projectile.getId();
        
        // Common projectiles and their speeds
        if (projectileId == 15) return 5; // Crossbow bolt
        if (projectileId == 25) return 5; // Magic projectile
        if (projectileId == 242) return 4; // Blowpipe dart
        if (projectileId == 1281) return 7; // Ballista projectile
        
        // Ancient spell projectiles
        if (projectileId >= 363 && projectileId <= 369) return 5; // Ice spells
        if (projectileId >= 374 && projectileId <= 380) return 5; // Blood spells
        if (projectileId >= 383 && projectileId <= 389) return 5; // Shadow spells
        if (projectileId >= 393 && projectileId <= 399) return 5; // Smoke spells
        
        return DEFAULT_ATTACK_SPEED;
    }

    private void cleanupOldData(int currentTick)
    {
        // Remove data for actors that haven't been updated recently (within last 100 ticks)
        int cleanupThreshold = currentTick - 100;

        nextAttackTick.entrySet().removeIf(entry -> entry.getValue() < cleanupThreshold);
        healthTrackers.entrySet().removeIf(entry -> entry.getValue().lastUpdateTick < cleanupThreshold);
        
        freezeTrackers.entrySet().removeIf(entry -> {
            FreezeTracker tracker = entry.getValue();
            return tracker.immunityEndTick < cleanupThreshold;
        });
    }

    // Getter methods for overlay
    public Map<Actor, Integer> getNextAttackTick()
    {
        return nextAttackTick;
    }

    public Map<Actor, HealthTracker> getHealthTrackers()
    {
        return healthTrackers;
    }

    public Map<Actor, FreezeTracker> getFreezeTrackers()
    {
        return freezeTrackers;
    }

    public PidTracker getPidTracker()
    {
        return pidTracker;
    }

    public Actor getCurrentTarget()
    {
        return currentTarget;
    }

    public boolean useSeconds()
    {
        return config.useSeconds();
    }

    @Override
    protected void startUp() throws Exception
    {
        overlayManager.add(overlay);
    }

    @Override
    protected void shutDown() throws Exception
    {
        overlayManager.remove(overlay);
        
        // Clean up all tracking data
        nextAttackTick.clear();
        healthTrackers.clear();
        freezeTrackers.clear();
        
        currentTarget = null;
        pidTracker = new PidTracker();
        lastSelfHitTick = -1;
        lastTargetHitTick = -1;
    }
}