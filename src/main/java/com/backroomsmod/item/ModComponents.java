package com.backroomsmod.item;

import com.backroomsmod.BackroomsMod;
import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModComponents {
    /** Whether a flashlight is switched on. */
    public static final ComponentType<Boolean> FLASHLIGHT_ON = Registry.register(Registries.DATA_COMPONENT_TYPE,
            BackroomsMod.id("flashlight_on"),
            ComponentType.<Boolean>builder().codec(Codec.BOOL).packetCodec(PacketCodecs.BOOL).build());

    /** Which lore note a torn note shows (assigned the first time it's read). */
    public static final ComponentType<Integer> NOTE_ID = Registry.register(Registries.DATA_COMPONENT_TYPE,
            BackroomsMod.id("note_id"),
            ComponentType.<Integer>builder().codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT).build());

    /** Which VHS tape this is (assigned when first played). */
    public static final ComponentType<Integer> TAPE_ID = Registry.register(Registries.DATA_COMPONENT_TYPE,
            BackroomsMod.id("tape_id"),
            ComponentType.<Integer>builder().codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT).build());

    public static void init() {}

    private ModComponents() {}
}
