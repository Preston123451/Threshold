package com.backroomsmod.mixin.client;

import com.backroomsmod.client.Bodycam;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Handheld bodycam shake, applied to the world camera. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("TAIL"))
    private void backrooms$bodycamShake(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        Bodycam.applyShake(matrices, tickDelta);
    }
}
