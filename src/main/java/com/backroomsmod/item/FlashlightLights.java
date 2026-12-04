package com.backroomsmod.item;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Makes flashlights actually light things up: puts an invisible light block where the beam lands
 * and moves it as the player looks around. Also drains the battery.
 */
public final class FlashlightLights {
    private static final double RANGE = 14.0;
    private static final BlockState LIGHT = Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 13);

    private record Placed(RegistryKey<World> world, BlockPos pos) {}

    private static final Map<UUID, Placed> PLACED = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(FlashlightLights::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clear(server, handler.getPlayer().getUuid()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (UUID id : PLACED.keySet().toArray(new UUID[0])) clear(server, id);
        });
    }

    private static void tick(MinecraftServer server) {
        boolean drainTick = server.getTicks() % 20 == 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ItemStack lit = FlashlightItem.litStack(player);
            if (lit.isEmpty() || player.isSpectator()) {
                clear(server, player.getUuid());
                continue;
            }
            if (drainTick && !player.isCreative()) {
                lit.setDamage(lit.getDamage() + 1);
                if (lit.getDamage() >= lit.getMaxDamage()) {
                    lit.set(ModComponents.FLASHLIGHT_ON, false);
                    player.sendMessage(Text.translatable("message.backrooms.flashlight_dead").formatted(Formatting.GRAY), true);
                    clear(server, player.getUuid());
                    continue;
                }
            }

            HitResult hit = player.raycast(RANGE, 1.0f, false);
            BlockPos target = hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK
                    ? bh.getBlockPos().offset(bh.getSide())
                    : BlockPos.ofFloored(hit.getPos());
            ServerWorld world = player.getServerWorld();
            Placed current = PLACED.get(player.getUuid());
            if (current != null && current.world().equals(world.getRegistryKey()) && current.pos().equals(target)) continue;

            clear(server, player.getUuid());
            if (world.getBlockState(target).isAir()) {
                world.setBlockState(target, LIGHT, 3);
                PLACED.put(player.getUuid(), new Placed(world.getRegistryKey(), target.toImmutable()));
            }
        }
    }

    private static void clear(MinecraftServer server, UUID player) {
        Placed placed = PLACED.remove(player);
        if (placed == null) return;
        ServerWorld world = server.getWorld(placed.world());
        if (world != null && world.getBlockState(placed.pos()).isOf(Blocks.LIGHT)) {
            world.setBlockState(placed.pos(), Blocks.AIR.getDefaultState(), 3);
        }
    }

    private FlashlightLights() {}
}
