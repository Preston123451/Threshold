package com.backroomsmod.mixin.client;

import com.backroomsmod.BackroomsMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.HeightLimitView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla darkens the lower half of the sky when the camera is below y=63 (it assumes you're
 * underground), which drew a black band along the horizon at THE THRESHOLD and in Blue Hour's
 * courtyards. In THRESHOLD's levels the "underground" line is the bottom of the world instead.
 */
@Mixin(ClientWorld.Properties.class)
public abstract class ClientWorldPropertiesMixin {
    @Inject(method = "getSkyDarknessHeight", at = @At("HEAD"), cancellable = true)
    private void backrooms$noHorizonBand(HeightLimitView world, CallbackInfoReturnable<Double> cir) {
        ClientWorld clientWorld = MinecraftClient.getInstance().world;
        if (clientWorld != null && clientWorld.getRegistryKey().getValue().getNamespace().equals(BackroomsMod.MOD_ID)) {
            cir.setReturnValue((double) world.getBottomY() - 64);
        }
    }
}
