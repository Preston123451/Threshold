package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.entity.StalkerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Tall, stretched-out black figure with glowing eyes that show up in the dark. */
public class StalkerRenderer extends MobEntityRenderer<StalkerEntity, BipedEntityModel<StalkerEntity>> {
    private static final Identifier TEXTURE = BackroomsMod.id("textures/entity/stalker.png");
    private static final RenderLayer EYES = RenderLayer.getEyes(BackroomsMod.id("textures/entity/stalker_eyes.png"));

    public StalkerRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(BackroomsClient.STALKER_LAYER)), 0.3f);
        addFeature(new EyesFeatureRenderer<>(this) {
            @Override
            public RenderLayer getEyesTexture() {
                return EYES;
            }
        });
    }

    @Override
    protected void scale(StalkerEntity entity, MatrixStack matrices, float tickDelta) {
        matrices.scale(0.85f, 1.3f, 0.85f);
    }

    @Override
    public Identifier getTexture(StalkerEntity entity) {
        return TEXTURE;
    }
}
