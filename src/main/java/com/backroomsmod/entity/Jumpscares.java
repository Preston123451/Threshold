package com.backroomsmod.entity;

import com.backroomsmod.BackroomsMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

/** Tells a client to flash a jumpscare (the client may have them turned off in its config). */
public final class Jumpscares {
    public record Payload(String kind) implements CustomPayload {
        public static final CustomPayload.Id<Payload> ID = new CustomPayload.Id<>(BackroomsMod.id("jumpscare"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC =
                PacketCodec.tuple(PacketCodecs.STRING, Payload::kind, Payload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);
    }

    public static void send(ServerPlayerEntity player, String kind) {
        if (ServerPlayNetworking.canSend(player, Payload.ID)) {
            ServerPlayNetworking.send(player, new Payload(kind));
        }
    }

    private Jumpscares() {}
}
