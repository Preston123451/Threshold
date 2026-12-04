package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/**
 * Tall, stretched humanoid figure with glowing eyes that show up in the dark.
 * Used for the Stalker (black, white eyes) and the Hollow (pale, red eyes).
 */
public class StalkerRenderer<T extends MobEntity> extends MobEntityRenderer<T, BipedEntityModel<T>> {
    private final Identifier texture;
    private final float width, height;

    public StalkerRenderer(EntityRendererFactory.Context ctx, String name, float width, float height) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(BackroomsClient.STALKER_LAYER)), 0.3f);
        this.texture = BackroomsMod.id("textures/entity/" + name + ".png");
        this.width = width;
        this.height = height;
        RenderLayer eyes = RenderLayer.getEyes(BackroomsMod.id("textures/entity/" + name + "_eyes.png"));
        addFeature(new EyesFeatureRenderer<>(this) {
            @Override
            public RenderLayer getEyesTexture() {
                return eyes;
            }
        });
    }

    @Override
    protected void scale(T entity, MatrixStack matrices, float tickDelta) {
        matrices.scale(width, height, width);
    }

    @Override
    public Identifier getTexture(T entity) {
        return texture;
    }
}
