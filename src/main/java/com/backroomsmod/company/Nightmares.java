package com.backroomsmod.company;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.ModSounds;
import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.entity.NightmareEntity;
import com.backroomsmod.item.ModItems;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Once you've escaped, you're haunted. Some nights (about 1 in 5) a Nightmare comes for you;
 * trying to sleep on one of those nights brings it early. Kill it, or survive until dawn. If it grabs you three times, you wake up
 * back in the Backrooms. A Dreamcatcher in your inventory wards off one night.
 */
public final class Nightmares {
    private static final long NIGHT_START = 13000, NIGHT_END = 23000;
    /** Chance that a night is a nightmare night: rare at first, a little likelier with every escape. */
    private static float chance(ServerPlayerEntity player) {
        return Math.min(0.35f, 0.15f + 0.03f * player.getAttachedOrCreate(Ranks.ESCAPES));
    }

    public static final AttachmentType<Long> LAST_NIGHT = AttachmentRegistry.<Long>builder()
            .persistent(Codec.LONG).copyOnDeath().initializer(() -> -1L).buildAndRegister(BackroomsMod.id("last_nightmare_night"));

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Nightmares::tick);
        EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) -> {
            if (!(player instanceof ServerPlayerEntity sp) || !isHaunted(sp)) return null;
            if (!sp.getServerWorld().getGameRules().getBoolean(com.backroomsmod.world.ThresholdRules.NIGHTMARES)) return null;
            if (findNightmare(sp) != null) return PlayerEntity.SleepFailureReason.NOT_SAFE;
            if (isNight(sp.getWorld()) && !visitedTonight(sp) && rollTonight(sp)) {
                summon(sp); // closing your eyes is exactly what it was waiting for
                return PlayerEntity.SleepFailureReason.NOT_SAFE;
            }
            return null;
        });
    }

    private static boolean isHaunted(ServerPlayerEntity player) {
        return player.getAttachedOrCreate(Company.HAUNTED);
    }

    private static boolean isNight(World world) {
        long t = world.getTimeOfDay() % 24000;
        return t >= NIGHT_START && t < NIGHT_END;
    }

    private static long night(World world) {
        return world.getTimeOfDay() / 24000;
    }

    private static boolean visitedTonight(ServerPlayerEntity player) {
        return player.getAttachedOrCreate(LAST_NIGHT) == night(player.getWorld());
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!isHaunted(player) || player.isSpectator() || player.isCreative()) continue;
            if (!player.getServerWorld().getGameRules().getBoolean(com.backroomsmod.world.ThresholdRules.NIGHTMARES)) continue;
            if (player.getWorld().getRegistryKey() != World.OVERWORLD) continue;
            NightmareEntity active = findNightmare(player);
            if (!isNight(player.getWorld())) {
                if (active != null) {
                    active.discard();
                    player.sendMessage(Text.translatable("message.backrooms.dawn").formatted(Formatting.YELLOW), true);
                }
                continue;
            }
            if (active == null && !visitedTonight(player) && rollTonight(player)) summon(player);
        }
    }

    /** Decide (once per night) whether tonight is a nightmare night. Quiet nights are marked as handled. */
    private static boolean rollTonight(ServerPlayerEntity player) {
        if (player.getRandom().nextFloat() < chance(player)) return true;
        player.setAttached(LAST_NIGHT, night(player.getWorld()));
        return false;
    }

    private static void summon(ServerPlayerEntity player) {
        player.setAttached(LAST_NIGHT, night(player.getWorld()));
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(ModItems.DREAMCATCHER)) {
                player.getInventory().getStack(i).decrement(1);
                player.sendMessage(Text.translatable("message.backrooms.dreamcatcher").formatted(Formatting.AQUA), true);
                return;
            }
        }
        ServerWorld world = player.getServerWorld();
        NightmareEntity nightmare = ModEntities.NIGHTMARE.create(world);
        if (nightmare == null) return;
        double angle = world.random.nextDouble() * Math.PI * 2;
        BlockPos base = BlockPos.ofFloored(player.getX() + Math.cos(angle) * 16, player.getY(), player.getZ() + Math.sin(angle) * 16);
        BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, base);
        if (Math.abs(top.getY() - player.getY()) > 12) top = player.getBlockPos().add(base.getX() - player.getBlockX(), 0, base.getZ() - player.getBlockZ());
        nightmare.refreshPositionAndAngles(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0f, 0f);
        nightmare.initialize(world, world.getLocalDifficulty(top), SpawnReason.EVENT, null);
        nightmare.setOwner(player);
        // Every escape makes them worse (tier 0-4).
        int tier = Math.max(0, Math.min(4, player.getAttachedOrCreate(Ranks.ESCAPES) - 1));
        nightmare.setTier(tier);
        world.spawnEntity(nightmare);
        for (int i = 0; i < (tier >= 4 ? 2 : tier >= 2 ? 1 : 0); i++) { // it brings company
            var smiler = ModEntities.SMILER.create(world);
            if (smiler == null) continue;
            double a = world.random.nextDouble() * Math.PI * 2;
            smiler.refreshPositionAndAngles(player.getX() + Math.cos(a) * 14, player.getEyeY(), player.getZ() + Math.sin(a) * 14, 0f, 0f);
            world.spawnEntity(smiler);
        }
        world.playSound(null, player.getBlockPos(), ModSounds.NIGHTMARE_ARRIVE, SoundCategory.HOSTILE, 1.5f, 1.0f);
        player.sendMessage(Text.translatable(tier >= 2 ? "message.threshold.nightmare_worse" : "message.backrooms.nightmare")
                .formatted(Formatting.DARK_PURPLE, Formatting.BOLD), true);
    }

    @Nullable
    private static NightmareEntity findNightmare(ServerPlayerEntity player) {
        for (NightmareEntity n : player.getServerWorld().getEntitiesByType(ModEntities.NIGHTMARE,
                player.getBoundingBox().expand(128), e -> player.getUuid().equals(e.getOwner()))) {
            return n;
        }
        return null;
    }

    private Nightmares() {}
}
