package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;

public class BackroomsClient implements ClientModInitializer {
    public static final EntityModelLayer STALKER_LAYER = new EntityModelLayer(BackroomsMod.id("stalker"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(STALKER_LAYER,
                () -> TexturedModelData.of(BipedEntityModel.getModelData(Dilation.NONE, 0f), 64, 64));
        EntityRendererRegistry.register(ModEntities.STALKER, StalkerRenderer::new);
    }
}
