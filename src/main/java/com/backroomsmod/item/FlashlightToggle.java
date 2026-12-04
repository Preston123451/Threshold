package com.backroomsmod.item;

import com.backroomsmod.BackroomsMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** The G key: toggles the bodycam-mounted flashlight (any flashlight in your inventory). */
public final class FlashlightToggle {
    public record Payload() implements CustomPayload {
        public static final Payload INSTANCE = new Payload();
        public static final CustomPayload.Id<Payload> ID = new CustomPayload.Id<>(BackroomsMod.id("toggle_flashlight"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.unit(INSTANCE);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(Payload.ID, Payload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payload.ID, (payload, context) -> toggle(context.player()));
    }

    private static void toggle(ServerPlayerEntity player) {
        ItemStack lit = FlashlightItem.litStack(player);
        if (!lit.isEmpty()) {
            FlashlightItem.setOn(player, lit, false);
            return;
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.getItem() instanceof FlashlightItem && stack.getDamage() < stack.getMaxDamage()) {
                FlashlightItem.setOn(player, stack, true);
                return;
            }
        }
        player.sendMessage(Text.translatable("message.backrooms.no_flashlight").formatted(Formatting.GRAY), true);
    }

    private FlashlightToggle() {}
}
