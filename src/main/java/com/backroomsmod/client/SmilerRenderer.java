package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.entity.SmilerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** A floating, glowing grin that always faces you. Black parts are invisible (additive). */
public class SmilerRenderer extends EntityRenderer<SmilerEntity> {
    private static final Identifier TEXTURE = BackroomsMod.id("textures/entity/smiler.png");

    public SmilerRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SmilerEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light) {
        matrices.push();
        matrices.translate(0, entity.getHeight() / 2, 0);
        matrices.multiply(dispatcher.getRotation());
        float pulse = 1.0f + 0.04f * (float) Math.sin((entity.age + tickDelta) * 0.3);
        matrices.scale(1.3f * pulse, 1.3f * pulse, 1.3f * pulse);
        MatrixStack.Entry entry = matrices.peek();
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEyes(TEXTURE));
        vertex(vc, entry, -0.5f, -0.5f, 0f, 1f);
        vertex(vc, entry, 0.5f, -0.5f, 1f, 1f);
        vertex(vc, entry, 0.5f, 0.5f, 1f, 0f);
        vertex(vc, entry, -0.5f, 0.5f, 0f, 0f);
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, consumers, light);
    }

    private static void vertex(VertexConsumer vc, MatrixStack.Entry entry, float x, float y, float u, float v) {
        vc.vertex(entry, x, y, 0f).color(255, 255, 255, 255).texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(entry, 0f, 1f, 0f);
    }

    @Override
    public Identifier getTexture(SmilerEntity entity) {
        return TEXTURE;
    }
}
