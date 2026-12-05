package com.backroomsmod.item;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.world.BackroomsLevel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * TRC Locator: while held in the Backrooms, it pings the nearest Exit Door every two seconds
 * and the bodycam shows an arrow. It's glitchy: it can't tell a door from a Door Mimic.
 */
public final class Locator {
    public record Payload(int dx, int dz, int distance) implements CustomPayload {
        public static final CustomPayload.Id<Payload> ID = new CustomPayload.Id<>(BackroomsMod.id("locator"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, Payload::dx, PacketCodecs.VAR_INT, Payload::dz, PacketCodecs.VAR_INT, Payload::distance, Payload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(Locator::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 40 != 0) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            boolean holding = player.getMainHandStack().isOf(ModItems.TRC_LOCATOR) || player.getOffHandStack().isOf(ModItems.TRC_LOCATOR);
            BackroomsLevel level = BackroomsLevel.of(player.getWorld());
            if (!holding || level == null || !ServerPlayNetworking.canSend(player, Payload.ID)) continue;
            ServerPlayNetworking.send(player, ping(player.getServerWorld(), player.getBlockPos()));
        }
    }

    private static Payload ping(ServerWorld world, BlockPos from) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(from.add(-40, -4, -40), from.add(40, 4, 40))) {
            var state = world.getBlockState(pos);
            if (state.getBlock() instanceof ExitDoorBlock && state.get(ExitDoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                double d = pos.getSquaredDistance(from);
                if (d < bestD) {
                    bestD = d;
                    best = pos.toImmutable();
                }
            }
        }
        if (best == null) return new Payload(0, 0, -1);
        return new Payload(best.getX() - from.getX(), best.getZ() - from.getZ(), (int) Math.sqrt(bestD));
    }

    private Locator() {}
}
