package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.ModSounds;
import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.entity.StalkerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/**
 * Client-only hallucinations. Nothing here is real: other players can't hear or see it.
 * Below 60 sanity: footsteps behind you, whispers, distant noises.
 * Below 40: fake flickers and stalker shrieks, unsettling messages.
 * Below 25: a Stalker that isn't there, and your heartbeat.
 */
public final class Hallucinations {
    private static final int MESSAGE_COUNT = 8;
    private static int cooldown = 200;
    private static int footstepsLeft;
    private static int footstepTimer;
    private static Vec3d footstepOrigin = Vec3d.ZERO;
    private static int heartbeatTimer;

    private static StalkerEntity fake;
    private static int fakeAge;
    private static int fakeSeenTicks;
    private static int nextFakeId = -7_000_000;

    public static boolean inBackrooms(MinecraftClient client) {
        return client.world != null
                && client.world.getRegistryKey().getValue().getNamespace().equals(BackroomsMod.MOD_ID);
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null || client.isPaused()) return;

        tickFake(client, player, world);
        if (!inBackrooms(client) || player.isCreative() || player.isSpectator()) {
            footstepsLeft = 0;
            return;
        }
        float sanity = SanityHud.sanity;
        Random random = world.random;

        if (footstepsLeft > 0 && --footstepTimer <= 0) {
            footstepTimer = 7;
            footstepsLeft--;
            play(client, SoundEvents.BLOCK_WOOL_STEP, footstepOrigin, 0.6f, 0.8f + random.nextFloat() * 0.2f);
        }

        if (sanity < 25f && --heartbeatTimer <= 0) {
            heartbeatTimer = sanity < 10f ? 13 : 18;
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.HEARTBEAT, 1.0f, 0.7f));
        }

        if (sanity >= 60f || --cooldown > 0) return;
        // The lower your sanity, the more often things happen (~50s at 60, ~10-20s near 0).
        cooldown = (int) (200 + sanity * 12) + random.nextInt(200);

        int options = sanity < 25f ? 7 : sanity < 40f ? 6 : 4;
        switch (random.nextInt(options)) {
            case 0 -> { // someone walking right behind you
                footstepOrigin = behind(player, 3.0);
                footstepsLeft = 3 + random.nextInt(4);
                footstepTimer = 0;
            }
            case 1 -> play(client, ModSounds.WHISPER, behind(player, 1.5), 0.8f, 0.9f + random.nextFloat() * 0.2f);
            case 2 -> play(client, ModSounds.LEVEL0_MOOD, behind(player, 12.0), 1.0f, 0.8f);
            case 3 -> echo(client, player, random); // your own sounds, from the wrong direction
            case 4 -> play(client, ModSounds.LIGHT_FLICKER, player.getEyePos().add(0, 2, 0), 0.8f, 1.0f);
            case 5 -> {
                play(client, ModSounds.STALKER_ATTACK, behind(player, 20.0), 0.35f, 0.7f);
                client.inGameHud.setOverlayMessage(
                        Text.translatable("hallucination.backrooms." + random.nextInt(MESSAGE_COUNT))
                                .formatted(Formatting.DARK_RED, Formatting.ITALIC), false);
            }
            default -> spawnFake(player, world, random);
        }
    }

    // --- voice mimic: replays sounds you recently made, from behind you ------------------------
    private static final java.util.ArrayDeque<net.minecraft.util.Identifier> HEARD = new java.util.ArrayDeque<>();
    private static boolean echoing;

    /** Called for every sound the client plays; remembers the player's own nearby sounds. */
    public static void heard(net.minecraft.client.sound.SoundInstance sound) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (echoing || client.player == null) return;
        var cat = sound.getCategory();
        if (cat != SoundCategory.PLAYERS && cat != SoundCategory.BLOCKS && cat != SoundCategory.NEUTRAL) return;
        if (client.player.squaredDistanceTo(sound.getX(), sound.getY(), sound.getZ()) > 25) return;
        HEARD.addLast(sound.getId());
        while (HEARD.size() > 12) HEARD.removeFirst();
    }

    private static void echo(MinecraftClient client, ClientPlayerEntity player, Random random) {
        if (HEARD.isEmpty()) {
            play(client, ModSounds.WHISPER, behind(player, 2.0), 0.7f, 0.85f);
            return;
        }
        var id = HEARD.stream().skip(random.nextInt(HEARD.size())).findFirst().orElse(HEARD.getLast());
        Vec3d pos = behind(player, 6 + random.nextInt(5));
        echoing = true;
        client.getSoundManager().play(new PositionedSoundInstance(id, SoundCategory.AMBIENT, 0.9f, 0.85f + random.nextFloat() * 0.1f,
                Random.create(), false, 0, net.minecraft.client.sound.SoundInstance.AttenuationType.LINEAR, pos.x, pos.y, pos.z, false));
        echoing = false;
    }

    private static void play(MinecraftClient client, SoundEvent sound, Vec3d pos, float volume, float pitch) {
        client.getSoundManager().play(new PositionedSoundInstance(sound, SoundCategory.AMBIENT, volume, pitch,
                Random.create(), pos.x, pos.y, pos.z));
    }

    private static Vec3d behind(ClientPlayerEntity player, double distance) {
        Vec3d look = player.getRotationVec(1f);
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        return player.getEyePos().subtract(flat.multiply(distance));
    }

    // --- the Stalker that isn't there --------------------------------------------------------

    private static void spawnFake(ClientPlayerEntity player, ClientWorld world, Random random) {
        if (fake != null) return;
        Vec3d look = player.getRotationVec(1f);
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        // Off to one side, at the edge of your vision, so you catch it as you turn.
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = Math.toRadians((random.nextBoolean() ? 1 : -1) * (60 + random.nextInt(60)));
            Vec3d dir = new Vec3d(flat.x * Math.cos(angle) - flat.z * Math.sin(angle), 0,
                    flat.x * Math.sin(angle) + flat.z * Math.cos(angle));
            Vec3d spot = player.getPos().add(dir.multiply(8 + random.nextInt(8)));
            BlockPos pos = BlockPos.ofFloored(spot.x, player.getY(), spot.z);
            if (!world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()) continue;
            StalkerEntity entity = ModEntities.STALKER.create(world);
            if (entity == null) return;
            entity.setId(nextFakeId--);
            entity.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0f, 0f);
            entity.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, player.getEyePos());
            world.addEntity(entity);
            fake = entity;
            fakeAge = 0;
            fakeSeenTicks = 0;
            return;
        }
    }

    private static void tickFake(MinecraftClient client, ClientPlayerEntity player, ClientWorld world) {
        if (fake == null) return;
        if (fake.getWorld() != world) { // changed dimension / left the world
            fake = null;
            return;
        }
        fakeAge++;
        Vec3d toFake = fake.getEyePos().subtract(player.getEyePos());
        boolean looking = player.getRotationVec(1f).dotProduct(toFake.normalize()) > 0.85;
        if (looking) fakeSeenTicks++;
        // It's gone the moment you really look at it (or after 10 seconds).
        if (fakeSeenTicks > 6 || fakeAge > 200 || toFake.lengthSquared() < 9) {
            world.removeEntity(fake.getId(), Entity.RemovalReason.DISCARDED);
            fake = null;
        }
    }

    private Hallucinations() {}
}
