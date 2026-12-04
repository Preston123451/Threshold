package com.backroomsmod.sanity;

import com.backroomsmod.BackroomsMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> client: the player's current sanity (0-100). */
public record SanityPayload(float sanity) implements CustomPayload {
    public static final CustomPayload.Id<SanityPayload> ID = new CustomPayload.Id<>(BackroomsMod.id("sanity"));
    public static final PacketCodec<RegistryByteBuf, SanityPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.FLOAT, SanityPayload::sanity, SanityPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
