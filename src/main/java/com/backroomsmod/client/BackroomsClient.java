package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.item.FlashlightItem;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.sanity.SanityPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;

public class BackroomsClient implements ClientModInitializer {
    public static final EntityModelLayer STALKER_LAYER = new EntityModelLayer(BackroomsMod.id("stalker"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(STALKER_LAYER,
                () -> TexturedModelData.of(BipedEntityModel.getModelData(Dilation.NONE, 0f), 64, 64));
        EntityRendererRegistry.register(ModEntities.STALKER, ctx -> new StalkerRenderer<>(ctx, "stalker", 0.85f, 1.3f));
        EntityRendererRegistry.register(ModEntities.HOLLOW, ctx -> new StalkerRenderer<>(ctx, "hollow", 0.75f, 1.12f));
        EntityRendererRegistry.register(ModEntities.SEAT, EmptyEntityRenderer::new);

        ModelPredicateProviderRegistry.register(ModItems.FLASHLIGHT, BackroomsMod.id("on"),
                (stack, world, entity, seed) -> FlashlightItem.isOn(stack) ? 1f : 0f);

        ClientPlayNetworking.registerGlobalReceiver(SanityPayload.ID,
                (payload, context) -> SanityHud.sanity = payload.sanity());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SanityHud.sanity = 100f);
        HudRenderCallback.EVENT.register(SanityHud::render);
        ClientTickEvents.END_CLIENT_TICK.register(Hallucinations::tick);
    }
}
