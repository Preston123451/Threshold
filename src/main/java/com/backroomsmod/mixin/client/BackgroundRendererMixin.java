package com.backroomsmod.mixin.client;

import com.backroomsmod.client.ThresholdConfig;
import com.backroomsmod.world.BackroomsLevel;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.FogShape;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Per-level fog: yellow haze in Level 0, cold grey in Level 1, steam in Level 2, bright mist in the Poolrooms, red in Level !. */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {
    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void backrooms$level0Fog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance,
                                           boolean thickFog, float tickDelta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || !ThresholdConfig.customFog) return;
        BackroomsLevel level = BackroomsLevel.of(client.world);
        if (level == null) return;
        if (camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        if (camera.getFocusedEntity() instanceof LivingEntity living
                && (living.hasStatusEffect(StatusEffects.BLINDNESS) || living.hasStatusEffect(StatusEffects.DARKNESS))) {
            return; // let vanilla handle those effects
        }
        RenderSystem.setShaderFogStart(fogType == BackgroundRenderer.FogType.FOG_SKY ? 0f : level.fogStart);
        RenderSystem.setShaderFogEnd(level.fogEnd);
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
        RenderSystem.setShaderFogColor(level.fogR, level.fogG, level.fogB);
        RenderSystem.clearColor(level.fogR, level.fogG, level.fogB, 0f);
    }
}
