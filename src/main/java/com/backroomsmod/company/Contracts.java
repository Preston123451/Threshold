package com.backroomsmod.company;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.world.BackroomsLevel;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * TRC contracts: one job per deployment, picked for your rank. Progress shows on the bodycam.
 * Complete it and extract to earn bonus chits and XP.
 *
 * Stored as "type:target:goal:reward:progress":
 *   film:hound:1        get bodycam footage of an entity
 *   reach:parking:1     reach a level
 *   collect:almond_water:3   bring items back (TRC keeps them)
 *   survive:level1:180  spend this many seconds in a level
 *   levels:any:4        survey this many different levels
 */
public final class Contracts {
    public static final AttachmentType<String> CONTRACT = AttachmentRegistry.<String>builder()
            .persistent(Codec.STRING).copyOnDeath().initializer(() -> "").buildAndRegister(BackroomsMod.id("contract"));

    private record Template(String type, String target, int goal, int difficulty, int minRank) {}

    private static final List<Template> TEMPLATES = List.of(
            new Template("film", "stalker", 1, 1, 0),
            new Template("reach", "level1", 1, 1, 0),
            new Template("collect", "torn_note", 2, 1, 0),
            new Template("survive", "level0", 120, 1, 0),
            new Template("levels", "any", 2, 1, 0),
            new Template("film", "smiler", 1, 2, 1),
            new Template("film", "hound", 1, 2, 1),
            new Template("reach", "level2", 1, 2, 1),
            new Template("collect", "almond_water", 3, 2, 1),
            new Template("survive", "level1", 180, 2, 1),
            new Template("film", "lurker", 1, 3, 2),
            new Template("film", "party_guest", 1, 3, 2),
            new Template("reach", "parking", 1, 3, 2),
            new Template("reach", "hotel", 1, 3, 2),
            new Template("levels", "any", 4, 3, 2),
            new Template("survive", "level2", 180, 3, 2),
            new Template("film", "wanderer", 1, 3, 3),
            new Template("reach", "poolrooms", 1, 4, 3),
            new Template("collect", "battery", 4, 3, 3),
            new Template("film", "hollow", 1, 5, 3),
            new Template("reach", "office", 1, 3, 2),
            new Template("reach", "subway", 1, 3, 1),
            new Template("reach", "greenhouse", 1, 4, 3),
            new Template("film", "swimmer", 1, 3, 2),
            new Template("film", "bellhop", 1, 3, 2),
            new Template("reach", "facility", 1, 4, 3),
            new Template("reach", "mall", 1, 4, 3),
            new Template("reach", "school", 1, 4, 3),
            new Template("survive", "mall", 180, 4, 3),
            new Template("reach", "run", 1, 5, 4),
            new Template("reach", "the_threshold", 1, 6, 4),
            new Template("levels", "any", 6, 5, 4));

    private static final Map<UUID, String> LAST_SENT = new HashMap<>();

    // --- state ---------------------------------------------------------------------------------

    record Contract(String type, String target, int goal, int reward, int progress) {
        static Contract parse(String s) {
            String[] p = s.split(":");
            if (p.length != 5) return null;
            try {
                return new Contract(p[0], p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4]));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        String encode() {
            return type + ":" + target + ":" + goal + ":" + reward + ":" + progress;
        }

        Text describe() {
            return Contracts.describe(type, target, goal);
        }
    }

    /** Human-readable job description, e.g. "Film a Hound". Used on both server and client. */
    public static Text describe(String type, String target, int goal) {
        Text what = switch (type) {
            case "film" -> Text.translatable("entity.threshold." + target);
            case "reach", "survive" -> Text.translatable("level.backrooms." + target);
            case "collect" -> Text.translatable("item.threshold." + target);
            default -> Text.empty();
        };
        String amount = type.equals("survive") ? Integer.toString(goal / 60) : Integer.toString(goal);
        return Text.translatable("contract.threshold." + type, what, amount);
    }

    static Contract get(ServerPlayerEntity player) {
        return Contract.parse(player.getAttachedOrCreate(CONTRACT));
    }

    private static void set(ServerPlayerEntity player, Contract c) {
        player.setAttached(CONTRACT, c == null ? "" : c.encode());
        sync(player);
    }

    /** Give the player a new contract for their rank (on deployment). */
    public static void assign(ServerPlayerEntity player) {
        int rank = Ranks.rank(player);
        List<Template> pool = new ArrayList<>();
        for (Template t : TEMPLATES) if (t.minRank <= rank) pool.add(t);
        // Lean toward contracts near your rank so they stay interesting.
        Random random = player.getRandom();
        Template pick = pool.get(random.nextInt(pool.size()));
        Template second = pool.get(random.nextInt(pool.size()));
        if (second.minRank > pick.minRank) pick = second;
        Contract c = new Contract(pick.type, pick.target, pick.goal, 2 + pick.difficulty * 2 + rank, 0);
        set(player, c);
        player.sendMessage(Text.translatable("company.threshold.contract", c.describe(), c.reward)
                .formatted(Formatting.GOLD), false);
    }

    /** Current progress toward the goal (0..goal). */
    static int progress(ServerPlayerEntity player, Contract c) {
        List<String> log = player.getAttachedOrCreate(Company.LOG);
        return switch (c.type) {
            case "film" -> log.contains("film:" + c.target) ? 1 : 0;
            case "reach" -> log.contains("level:" + c.target) ? 1 : 0;
            case "levels" -> Math.min(c.goal, (int) log.stream().filter(e -> e.startsWith("level:")).count());
            case "collect" -> Math.min(c.goal, countItem(player, c.target));
            case "survive" -> Math.min(c.goal, c.progress);
            default -> 0;
        };
    }

    private static Item item(String id) {
        return Registries.ITEM.get(BackroomsMod.id(id));
    }

    private static int countItem(ServerPlayerEntity player, String id) {
        Item item = item(id);
        int n = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(item)) n += inv.getStack(i).getCount();
        return n;
    }

    /** Called once per second for every player. */
    static void tick(ServerPlayerEntity player) {
        Contract c = get(player);
        if (c != null && c.type.equals("survive")) {
            BackroomsLevel level = BackroomsLevel.of(player.getWorld());
            if (level != null && level.id.equals(c.target) && c.progress < c.goal) {
                c = new Contract(c.type, c.target, c.goal, c.reward, c.progress + 1);
                player.setAttached(CONTRACT, c.encode());
            }
        }
        sync(player);
    }

    /**
     * At debrief: pay out a finished contract (collect contracts hand the items over).
     * Returns {bonus chits, bonus xp}.
     */
    static int[] settle(ServerPlayerEntity player) {
        Contract c = get(player);
        if (c == null) return new int[]{0, 0};
        set(player, null);
        if (progress(player, c) < c.goal) {
            player.sendMessage(Text.translatable("company.threshold.contract_failed", c.describe()).formatted(Formatting.RED), false);
            return new int[]{0, 0};
        }
        if (c.type.equals("collect")) {
            int left = c.goal;
            var inv = player.getInventory();
            for (int i = 0; i < inv.size() && left > 0; i++) {
                if (inv.getStack(i).isOf(item(c.target))) {
                    int take = Math.min(left, inv.getStack(i).getCount());
                    inv.getStack(i).decrement(take);
                    left -= take;
                }
            }
        }
        Advancements.grant(player, "job_done");
        player.sendMessage(Text.translatable("company.threshold.contract_done", c.describe(), c.reward).formatted(Formatting.GREEN), false);
        return new int[]{c.reward, 2 + c.reward / 2};
    }

    /** Drop the contract without paying (e.g. dragged in by a nightmare mid-job doesn't count). */
    static void clear(ServerPlayerEntity player) {
        set(player, null);
    }

    // --- client sync ---------------------------------------------------------------------------

    public record Payload(String type, String target, int goal, int progress, int xp, int rank) implements CustomPayload {
        public static final CustomPayload.Id<Payload> ID = new CustomPayload.Id<>(BackroomsMod.id("contract"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, Payload::type, PacketCodecs.STRING, Payload::target,
                PacketCodecs.VAR_INT, Payload::goal, PacketCodecs.VAR_INT, Payload::progress,
                PacketCodecs.VAR_INT, Payload::xp, PacketCodecs.VAR_INT, Payload::rank, Payload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);
    }

    static void sync(ServerPlayerEntity player) {
        Contract c = get(player);
        int xp = player.getAttachedOrCreate(Ranks.XP);
        Payload p = c == null ? new Payload("", "", 0, 0, xp, Ranks.rankFor(xp))
                : new Payload(c.type, c.target, c.goal, progress(player, c), xp, Ranks.rankFor(xp));
        String key = p.toString();
        if (key.equals(LAST_SENT.get(player.getUuid()))) return;
        LAST_SENT.put(player.getUuid(), key);
        if (ServerPlayNetworking.canSend(player, Payload.ID)) ServerPlayNetworking.send(player, p);
    }

    static void forget(UUID player) {
        LAST_SENT.remove(player);
    }

    private Contracts() {}
}
