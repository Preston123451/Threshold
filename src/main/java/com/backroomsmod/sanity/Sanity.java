package com.backroomsmod.sanity;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.entity.SanityDrainer;
import com.backroomsmod.entity.SeatEntity;
import com.backroomsmod.item.FlashlightItem;
import com.backroomsmod.world.BackroomsLevel;
import com.backroomsmod.world.ModWorldgen;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.LightType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sanity (0-100). Drains in the Backrooms: faster in the dark and near the Stalker, slower with
 * company. Recovers outside, while sitting in a chair, and with Almond Water.
 * Low sanity: nausea and darkness spells (server), hallucinations (client). At 0 you take damage.
 */
public final class Sanity {
    public static final float MAX = 100f;

    public static final AttachmentType<Float> SANITY = AttachmentRegistry.<Float>builder()
            .persistent(Codec.FLOAT)
            .initializer(() -> MAX)
            .buildAndRegister(BackroomsMod.id("sanity"));

    public static final RegistryKey<DamageType> INSANITY =
            RegistryKey.of(RegistryKeys.DAMAGE_TYPE, BackroomsMod.id("insanity"));

    private static final Map<UUID, Float> LAST_SENT = new HashMap<>();

    public static void init() {
        PayloadTypeRegistry.playS2C().register(SanityPayload.ID, SanityPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) tick(player);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> LAST_SENT.remove(handler.getPlayer().getUuid()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_SENT.remove(handler.getPlayer().getUuid()));
    }

    public static float get(PlayerEntity player) {
        return player.getAttachedOrCreate(SANITY);
    }

    public static void set(ServerPlayerEntity player, float value) {
        player.setAttached(SANITY, MathHelper.clamp(value, 0f, MAX));
        sync(player);
    }

    public static void add(ServerPlayerEntity player, float amount) {
        set(player, get(player) + amount);
    }

    /** Runs once per second per player. */
    private static void tick(ServerPlayerEntity player) {
        if (player.isSpectator() || player.isCreative()) {
            sync(player);
            return;
        }
        ServerWorld world = player.getServerWorld();
        boolean inBackrooms = ModWorldgen.isBackrooms(world);
        float delta;
        BackroomsLevel level = BackroomsLevel.of(world);
        if (!inBackrooms) {
            delta = 1.0f;
        } else if (level == BackroomsLevel.END) {
            delta = 3.0f; // the light at the end
        } else if (level == BackroomsLevel.POOLROOMS) {
            delta = 0.4f; // the only calm place down here
        } else {
            delta = -0.15f;
            int light = world.getLightLevel(LightType.BLOCK, BlockPos.ofFloored(player.getEyePos()));
            boolean flashlight = !FlashlightItem.litStack(player).isEmpty();
            if (light < 5 && !flashlight) delta -= 0.6f;
            else if (light >= 12) delta += 0.05f;
            for (var entity : world.getOtherEntities(player, player.getBoundingBox().expand(24),
                    e -> e instanceof SanityDrainer)) {
                SanityDrainer drainer = (SanityDrainer) entity;
                if (entity.squaredDistanceTo(player) <= drainer.drainRadius() * drainer.drainRadius()) {
                    delta -= drainer.sanityDrain();
                }
            }
            if (level == BackroomsLevel.LEVEL2) delta -= 0.1f; // heat, noise, no room to breathe
            if (player.getVehicle() instanceof SeatEntity) delta += 0.5f;
            boolean company = world.getPlayers().stream().anyMatch(other -> other != player
                    && !other.isSpectator() && other.squaredDistanceTo(player) < 12 * 12);
            if (company) delta += 0.1f;
        }

        if (delta < 0) delta *= com.backroomsmod.world.ThresholdRules.sanityDrain(world);
        float sanity = MathHelper.clamp(get(player) + delta, 0f, MAX);
        player.setAttached(SANITY, sanity);
        if (inBackrooms) applyEffects(player, world, sanity);
        sync(player);
    }

    private static void applyEffects(ServerPlayerEntity player, ServerWorld world, float sanity) {
        var random = world.random;
        if (sanity < 30 && random.nextFloat() < 0.04f) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 120, 0, false, false));
        }
        if (sanity < 15 && random.nextFloat() < 0.05f) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 80, 0, false, false));
        }
        if (sanity <= 0f) {
            var type = world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(INSANITY);
            player.damage(new DamageSource(type), 1.0f);
        }
    }

    private static void sync(ServerPlayerEntity player) {
        float value = get(player);
        Float last = LAST_SENT.get(player.getUuid());
        if (last != null && Math.abs(last - value) < 0.05f) return;
        LAST_SENT.put(player.getUuid(), value);
        if (ServerPlayNetworking.canSend(player, SanityPayload.ID)) {
            ServerPlayNetworking.send(player, new SanityPayload(value));
        }
    }

    private Sanity() {}
}
