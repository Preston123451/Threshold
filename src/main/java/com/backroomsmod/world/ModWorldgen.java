package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.World;

public final class ModWorldgen {
    /** Level 0 dimension. Its JSON lives in data/backrooms/dimension/level0.json. */
    public static final RegistryKey<World> LEVEL0 = RegistryKey.of(RegistryKeys.WORLD, BackroomsMod.id("level0"));

    public static void init() {
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("level0"), Level0ChunkGenerator.CODEC);
    }

    /** Any Backrooms level (every dimension this mod adds). */
    public static boolean isBackrooms(World world) {
        return world.getRegistryKey().getValue().getNamespace().equals(BackroomsMod.MOD_ID);
    }

    private ModWorldgen() {}
}
