package com.backroomsmod.company;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.ModSounds;
import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.entity.Vision;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.world.BackroomsLevel;
import com.backroomsmod.world.LevelTransitions;
import com.backroomsmod.world.ModWorldgen;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Threshold Recovery Corp.: your employer. They hand you a kit, send you in with a pager,
 * and pay you in chits when you get out, for every level you survey and every entity you
 * get on bodycam footage. Getting out has a cost: something follows you home.
 */
public final class Company {
    public static final AttachmentType<Boolean> KIT_GIVEN = AttachmentRegistry.<Boolean>builder()
            .persistent(Codec.BOOL).copyOnDeath().initializer(() -> false).buildAndRegister(BackroomsMod.id("kit_given"));
    public static final AttachmentType<Boolean> HAUNTED = AttachmentRegistry.<Boolean>builder()
            .persistent(Codec.BOOL).copyOnDeath().initializer(() -> false).buildAndRegister(BackroomsMod.id("haunted"));
    /** Things recorded this deployment: "level:<id>" and "film:<entity>". */
    public static final AttachmentType<Boolean> BOOTED = AttachmentRegistry.<Boolean>builder()
            .persistent(Codec.BOOL).copyOnDeath().initializer(() -> false).buildAndRegister(BackroomsMod.id("bodycam_booted"));
    public static final AttachmentType<List<String>> LOG = AttachmentRegistry.<List<String>>builder()
            .persistent(Codec.STRING.listOf()).copyOnDeath().initializer(List::of).buildAndRegister(BackroomsMod.id("deployment_log"));

    private static final Map<UUID, Long> PENDING_DEPLOY = new HashMap<>();
    private static final Map<UUID, Long> PENDING_EXTRACT = new HashMap<>();
    private static final int EXTRACT_DELAY = 20 * 30;
    private static final int DEPLOY_DELAY = 80;

    public static void init() {
        Contracts.init();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            Contracts.forget(handler.getPlayer().getUuid());
            server.execute(() -> giveKitIfNew(handler.getPlayer()));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Contracts.forget(handler.getPlayer().getUuid());
            PENDING_EXTRACT.remove(handler.getPlayer().getUuid());
        });
        ServerTickEvents.END_SERVER_TICK.register(Company::tick);
    }

    // --- kit ---------------------------------------------------------------------------------

    private static void giveKitIfNew(ServerPlayerEntity player) {
        if (player.getAttachedOrCreate(KIT_GIVEN)) return;
        player.setAttached(KIT_GIVEN, true);
        give(player, new ItemStack(ModItems.MISSION_BRIEFING));
        give(player, new ItemStack(ModItems.DEPLOYMENT_PAGER));
        give(player, new ItemStack(ModItems.FLASHLIGHT));
        give(player, new ItemStack(ModItems.BATTERY, 2));
        give(player, new ItemStack(ModItems.ALMOND_WATER, 2));
        give(player, new ItemStack(ModBlocks.SUPPLY_TERMINAL));
        give(player, new ItemStack(ModItems.WALKIE_TALKIE));
        player.sendMessage(Text.translatable("company.backrooms.welcome").formatted(Formatting.GOLD), false);
    }

    private static void give(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) player.dropItem(stack, false);
    }

    // --- deployment --------------------------------------------------------------------------

    /** Pager pressed: a short countdown, then insertion into Level 0. */
    public static void requestDeployment(ServerPlayerEntity player) {
        if (ModWorldgen.isBackrooms(player.getWorld())) {
            player.sendMessage(Text.translatable("company.backrooms.no_signal").formatted(Formatting.GRAY), true);
            return;
        }
        if (PENDING_DEPLOY.containsKey(player.getUuid())) return;
        PENDING_DEPLOY.put(player.getUuid(), player.getServerWorld().getTime() + DEPLOY_DELAY);
        player.sendMessage(Text.translatable("company.backrooms.deploying").formatted(Formatting.GOLD), true);
        player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.PAGER, SoundCategory.PLAYERS, 1f, 1f);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, DEPLOY_DELAY + 40, 0, false, false));
    }

    /** A new deployment begins: clear the log and hand out a contract. */
    public static void startDeployment(ServerPlayerEntity player) {
        player.setAttached(LOG, List.of());
        Contracts.assign(player);
    }

    /** Extraction Beacon: survive 30 seconds and TRC pulls you out. */
    public static boolean requestExtraction(ServerPlayerEntity player) {
        if (!ModWorldgen.isBackrooms(player.getWorld())) {
            player.sendMessage(Text.translatable("company.threshold.beacon_outside").formatted(Formatting.GRAY), true);
            return false;
        }
        if (PENDING_EXTRACT.containsKey(player.getUuid())) return false;
        PENDING_EXTRACT.put(player.getUuid(), player.getServerWorld().getTime() + EXTRACT_DELAY);
        player.sendMessage(Text.translatable("company.threshold.beacon_started").formatted(Formatting.GOLD), false);
        player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.PAGER, SoundCategory.PLAYERS, 2f, 0.7f);
        return true;
    }

    /** Record something for the debrief. Returns true if it's new this deployment. */
    public static boolean record(ServerPlayerEntity player, String entry) {
        List<String> log = player.getAttachedOrCreate(LOG);
        if (log.contains(entry)) return false;
        List<String> updated = new ArrayList<>(log);
        updated.add(entry);
        player.setAttached(LOG, updated);
        return true;
    }

    /** Out of the Backrooms: pay for the deployment, and something follows you home. */
    public static void debrief(ServerPlayerEntity player) {
        List<String> log = player.getAttachedOrCreate(LOG);
        int levels = 0, footage = 0, pay = 0;
        for (String entry : log) {
            if (entry.startsWith("level:")) {
                levels++;
                String id = entry.substring(6);
                pay += id.equals("run") ? 5 : id.equals("level0") ? 1 : 3;
            } else if (entry.startsWith("tape:")) {
                pay += 3; // TRC pays a bounty for recovered tapes
            } else if (entry.startsWith("film:")) {
                footage++;
                pay += 2;
            }
        }
        pay = Math.max(1, pay);
        int[] bonus = Contracts.settle(player);
        pay += bonus[0];
        give(player, new ItemStack(ModItems.PAY_CHIT, pay));
        player.sendMessage(Text.translatable("company.backrooms.debrief", levels, footage, pay).formatted(Formatting.GOLD), false);
        player.setAttached(LOG, List.of());
        player.setAttached(Ranks.ESCAPES, player.getAttachedOrCreate(Ranks.ESCAPES) + 1);
        Ranks.addXp(player, levels + footage + bonus[1]);
        int xp = player.getAttachedOrCreate(Ranks.XP);
        int toNext = Ranks.xpToNext(xp);
        player.sendMessage((toNext < 0
                ? Text.translatable("company.threshold.rank_max", Text.translatable(Ranks.titleKey(Ranks.rankFor(xp))))
                : Text.translatable("company.threshold.rank", Text.translatable(Ranks.titleKey(Ranks.rankFor(xp))), toNext))
                .formatted(Formatting.GRAY), false);
        Contracts.sync(player);
        Advancements.grant(player, "clocked_out");
        if (!player.getAttachedOrCreate(HAUNTED)) {
            player.setAttached(HAUNTED, true);
            player.sendMessage(Text.translatable("company.backrooms.haunted").formatted(Formatting.DARK_PURPLE, Formatting.ITALIC), false);
        }
    }

    // --- ticking -----------------------------------------------------------------------------

    private static void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList().toArray(new ServerPlayerEntity[0])) {
            Long at = PENDING_DEPLOY.get(player.getUuid());
            if (at != null && player.getServerWorld().getTime() >= at) {
                PENDING_DEPLOY.remove(player.getUuid());
                startDeployment(player);
                LevelTransitions.send(player, BackroomsLevel.LEVEL0, "company.backrooms.inserted");
                if (!player.getAttachedOrCreate(BOOTED)) { // first deployment: the bodycam boots up
                    player.setAttached(BOOTED, true);
                    com.backroomsmod.entity.Jumpscares.send(player, "boot");
                }
            }
            if (server.getTicks() % 20 == 0) {
                if (ModWorldgen.isBackrooms(player.getWorld())) filmEntities(player);
                Contracts.tick(player);
                tickExtraction(player);
            }
        }
    }

    private static void tickExtraction(ServerPlayerEntity player) {
        Long at = PENDING_EXTRACT.get(player.getUuid());
        if (at == null) return;
        if (!player.isAlive() || !ModWorldgen.isBackrooms(player.getWorld())) {
            PENDING_EXTRACT.remove(player.getUuid());
            return;
        }
        long left = (at - player.getServerWorld().getTime()) / 20;
        if (left <= 0) {
            PENDING_EXTRACT.remove(player.getUuid());
            LevelTransitions.escape(player);
            return;
        }
        player.sendMessage(Text.translatable("company.threshold.beacon_countdown", left).formatted(Formatting.GOLD), true);
        if (left % 5 == 0) {
            player.getServerWorld().playSound(null, player.getBlockPos(), ModSounds.PAGER, SoundCategory.PLAYERS, 1.2f, 1.2f);
        }
    }

    /** Bodycam footage: any Backrooms entity you get a good look at counts, once per deployment. */
    private static void filmEntities(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        for (Entity entity : world.getOtherEntities(player, player.getBoundingBox().expand(32), e ->
                Registries.ENTITY_TYPE.getId(e.getType()).getNamespace().equals(BackroomsMod.MOD_ID) && e.isAlive())) {
            Identifier id = Registries.ENTITY_TYPE.getId(entity.getType());
            if (id.getPath().equals("seat") || !Vision.isLookingAt(player, entity, 0.9, 32)) continue;
            if (record(player, "film:" + id.getPath())) {
                player.sendMessage(Text.translatable("company.backrooms.footage", entity.getType().getName())
                        .formatted(Formatting.RED), true);
                world.playSound(null, player.getBlockPos(), ModSounds.PAGER, SoundCategory.PLAYERS, 0.4f, 1.6f);
            }
        }
    }

    private Company() {}
}
