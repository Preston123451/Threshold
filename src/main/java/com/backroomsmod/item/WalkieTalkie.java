package com.backroomsmod.item;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.ModSounds;
import com.backroomsmod.world.BackroomsLevel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * Co-op radio. Carry one and your bodycam lists every other player with a radio: which level
 * they're on and how far away. Right-click to call out your position to all of them.
 */
public class WalkieTalkie extends Item {
    /** "name|level|distance;name|level|distance;..." (level "" = outside, distance -1 = another level). */
    public record Payload(String roster) implements CustomPayload {
        public static final CustomPayload.Id<Payload> ID = new CustomPayload.Id<>(BackroomsMod.id("radio"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.tuple(PacketCodecs.STRING, Payload::roster, Payload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public WalkieTalkie(Settings settings) {
        super(settings);
    }

    public static boolean carries(PlayerEntity player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).getItem() instanceof WalkieTalkie) return true;
        return false;
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(WalkieTalkie::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 40 != 0) return;
        var players = server.getPlayerManager().getPlayerList();
        for (ServerPlayerEntity me : players) {
            if (!carries(me) || !ServerPlayNetworking.canSend(me, Payload.ID)) continue;
            StringBuilder roster = new StringBuilder();
            for (ServerPlayerEntity other : players) {
                if (other == me || !carries(other)) continue;
                BackroomsLevel level = BackroomsLevel.of(other.getWorld());
                int dist = other.getWorld() == me.getWorld() ? (int) Math.sqrt(other.squaredDistanceTo(me)) : -1;
                if (!roster.isEmpty()) roster.append(';');
                roster.append(other.getGameProfile().getName()).append('|').append(level == null ? "" : level.id).append('|').append(dist);
            }
            ServerPlayNetworking.send(me, new Payload(roster.toString()));
        }
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity me) {
            BackroomsLevel level = BackroomsLevel.of(world);
            Text where = level == null ? Text.translatable("radio.threshold.outside")
                    : Text.translatable("level.backrooms.title", level.number()).append(" — ").append(Text.translatable("level.backrooms." + level.id));
            Text msg = Text.translatable("radio.threshold.call", me.getGameProfile().getName(), where,
                    me.getBlockX(), me.getBlockZ()).formatted(Formatting.GREEN);
            for (ServerPlayerEntity other : me.getServer().getPlayerManager().getPlayerList()) {
                if (!carries(other)) continue;
                other.sendMessage(msg, false);
                other.getServerWorld().playSound(null, other.getBlockPos(), ModSounds.PAGER, SoundCategory.PLAYERS, 0.6f, 0.6f);
            }
            user.getItemCooldownManager().set(this, 60);
        }
        return TypedActionResult.success(user.getStackInHand(hand), world.isClient());
    }
}
