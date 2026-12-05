package com.backroomsmod.world;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.gamerule.v1.rule.DoubleRule;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

/**
 * Server settings, as game rules (/gamerule ...):
 *   thresholdSanityDrain  (1.0)  multiplier on how fast sanity drains
 *   thresholdNoclipChance (20)   % chance per suffocation hit to fall into the Backrooms
 *   thresholdNightmares   (true) whether nightmares come for escaped players
 *   thresholdBlackouts    (true) random power cuts in lit levels
 *   thresholdHardcore     (false) 3x noclip chance, 1.5x sanity drain, more of everything
 */
public final class ThresholdRules {
    public static final GameRules.Key<DoubleRule> SANITY_DRAIN = GameRuleRegistry.register("thresholdSanityDrain",
            GameRules.Category.PLAYER, GameRuleFactory.createDoubleRule(1.0, 0.0, 10.0));
    public static final GameRules.Key<GameRules.IntRule> NOCLIP_CHANCE = GameRuleRegistry.register("thresholdNoclipChance",
            GameRules.Category.PLAYER, GameRuleFactory.createIntRule(20, 0, 100));
    public static final GameRules.Key<GameRules.BooleanRule> NIGHTMARES = GameRuleRegistry.register("thresholdNightmares",
            GameRules.Category.MOBS, GameRuleFactory.createBooleanRule(true));
    public static final GameRules.Key<GameRules.BooleanRule> BLACKOUTS = GameRuleRegistry.register("thresholdBlackouts",
            GameRules.Category.MISC, GameRuleFactory.createBooleanRule(true));
    public static final GameRules.Key<GameRules.BooleanRule> HARDCORE = GameRuleRegistry.register("thresholdHardcore",
            GameRules.Category.PLAYER, GameRuleFactory.createBooleanRule(false));

    public static boolean hardcore(World world) {
        return world.getGameRules().getBoolean(HARDCORE);
    }

    public static float sanityDrain(World world) {
        return (float) world.getGameRules().get(SANITY_DRAIN).get() * (hardcore(world) ? 1.5f : 1f);
    }

    public static float noclipChance(World world) {
        return Math.min(1f, world.getGameRules().getInt(NOCLIP_CHANCE) / 100f * (hardcore(world) ? 3f : 1f));
    }

    /** Multiplier on entity spawn chances. */
    public static float spawnRate(World world) {
        return hardcore(world) ? 1.5f : 1f;
    }

    public static void init() {}

    private ThresholdRules() {}
}
