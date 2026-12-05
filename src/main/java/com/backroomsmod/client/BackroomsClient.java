package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.entity.HoundEntity;
import com.backroomsmod.entity.Jumpscares;
import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.entity.WandererEntity;
import com.backroomsmod.item.FlashlightItem;
import com.backroomsmod.item.FlashlightToggle;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.sanity.SanityPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PigEntityModel;
import net.minecraft.client.render.entity.model.QuadrupedEntityModel;
import net.minecraft.client.render.entity.model.VillagerResemblingModel;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class BackroomsClient implements ClientModInitializer {
    public static final EntityModelLayer STALKER_LAYER = new EntityModelLayer(BackroomsMod.id("stalker"), "main");
    public static final EntityModelLayer HOUND_LAYER = new EntityModelLayer(BackroomsMod.id("hound"), "main");

    private static KeyBinding flashlightKey;
    private static KeyBinding staticKey;
    private static KeyBinding settingsKey;

    @Override
    public void onInitializeClient() {
        ThresholdConfig.load();

        EntityModelLayerRegistry.registerModelLayer(STALKER_LAYER,
                () -> TexturedModelData.of(BipedEntityModel.getModelData(Dilation.NONE, 0f), 64, 64));
        EntityModelLayerRegistry.registerModelLayer(HOUND_LAYER,
                () -> TexturedModelData.of(QuadrupedEntityModel.getModelData(8, Dilation.NONE), 64, 32));

        EntityRendererRegistry.register(ModEntities.STALKER, ctx -> new StalkerRenderer<>(ctx, "stalker", 0.85f, 1.3f));
        EntityRendererRegistry.register(ModEntities.HOLLOW, ctx -> new StalkerRenderer<>(ctx, "hollow", 0.75f, 1.12f));
        EntityRendererRegistry.register(ModEntities.LURKER, ctx -> new StalkerRenderer<>(ctx, "lurker", 0.65f, 1.4f));
        EntityRendererRegistry.register(ModEntities.PARTY_GUEST, ctx -> new StalkerRenderer<>(ctx, "party_guest", 1.0f, 1.0f));
        EntityRendererRegistry.register(ModEntities.NIGHTMARE, ctx -> new StalkerRenderer<>(ctx, "nightmare", 0.95f, 1.25f));
        EntityRendererRegistry.register(ModEntities.SMILER, SmilerRenderer::new);
        EntityRendererRegistry.register(ModEntities.HOUND, HoundRenderer::new);
        EntityRendererRegistry.register(ModEntities.WANDERER, WandererRenderer::new);
        EntityRendererRegistry.register(ModEntities.SEAT, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.PLAYER_MIMIC, PlayerMimicRenderer::new);
        EntityRendererRegistry.register(ModEntities.SWIMMER, ctx -> new StalkerRenderer<com.backroomsmod.entity.SwimmerEntity>(ctx, "swimmer", 0.9f, 1.2f) {
            @Override
            protected void scale(com.backroomsmod.entity.SwimmerEntity e, MatrixStack m, float td) {
                super.scale(e, m, td);
                m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(-90f)); // lying flat, face up
                m.translate(0, -0.6, -0.4);
            }
        });
        EntityRendererRegistry.register(ModEntities.BELLHOP, ctx -> new StalkerRenderer<>(ctx, "bellhop", 0.95f, 1.0f));
        EntityRendererRegistry.register(ModEntities.LIVING_MANNEQUIN, ctx -> new StalkerRenderer<>(ctx, "living_mannequin", 0.95f, 1.0f));
        EntityRendererRegistry.register(ModEntities.FLICKER, ctx -> new StalkerRenderer<>(ctx, "flicker", 0.8f, 1.1f));
        EntityRendererRegistry.register(ModEntities.CARPET_CRAWLER, CarpetCrawlerRenderer::new);
        EntityRendererRegistry.register(ModEntities.FACELING, ctx -> new StalkerRenderer<>(ctx, "faceling", 0.95f, 1.05f));
        EntityRendererRegistry.register(ModEntities.CEILING_WATCHER, ctx -> new StalkerRenderer<com.backroomsmod.entity.CeilingWatcherEntity>(
                ctx, "ceiling_watcher", 0.8f, 1.15f) {
            @Override
            protected void scale(com.backroomsmod.entity.CeilingWatcherEntity e, MatrixStack m, float td) {
                super.scale(e, m, td);
                if (e.isHanging()) { // head-down from the ceiling
                    m.translate(0, e.getHeight() / 1.15f + 0.1f, 0);
                    m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(180f));
                }
            }
        });
        EntityRendererRegistry.register(ModEntities.CAMERA_MAN, ctx -> new StalkerRenderer<com.backroomsmod.entity.CameraManEntity>(
                ctx, "camera_man", 1.0f, 1.0f) {
            @Override
            public boolean shouldRender(com.backroomsmod.entity.CameraManEntity e, net.minecraft.client.render.Frustum f,
                                        double x, double y, double z) {
                return Bodycam.glitching() && super.shouldRender(e, f, x, y, z); // only visible in the glitches
            }
        });
        EntityRendererRegistry.register(ModEntities.WANDERER_MIMIC, WandererMimicRenderer::new);

        for (var item : new net.minecraft.item.Item[]{ModItems.FLASHLIGHT, ModItems.PRO_FLASHLIGHT}) {
            net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
                com.backroomsmod.block.ModBlocks.THRESHOLD_PORTAL, net.minecraft.client.render.RenderLayer.getTranslucent());
        ModelPredicateProviderRegistry.register(item, BackroomsMod.id("on"),
                    (stack, world, entity, seed) -> FlashlightItem.isOn(stack) ? 1f : 0f);
        }
        ClientPlayNetworking.registerGlobalReceiver(com.backroomsmod.company.Contracts.Payload.ID,
                (payload, context) -> Bodycam.contract = payload);

        flashlightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.backrooms.flashlight",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.backrooms"));
        staticKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.backrooms.toggle_static",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.backrooms"));
        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.backrooms.settings",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "category.backrooms"));

        ClientPlayNetworking.registerGlobalReceiver(SanityPayload.ID,
                (payload, context) -> SanityHud.sanity = payload.sanity());
        ClientPlayNetworking.registerGlobalReceiver(com.backroomsmod.item.WalkieTalkie.Payload.ID,
                (payload, context) -> Bodycam.radio(payload.roster()));
        ClientPlayNetworking.registerGlobalReceiver(com.backroomsmod.item.Locator.Payload.ID,
                (payload, context) -> Bodycam.locatorPing(payload));
        ClientPlayNetworking.registerGlobalReceiver(Jumpscares.Payload.ID,
                (payload, context) -> JumpscareOverlay.trigger(payload.kind()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SanityHud.sanity = 100f);

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                client.getSoundManager().registerListener((sound, soundSet, range) -> Hallucinations.heard(sound)));
        HudRenderCallback.EVENT.register(Bodycam::render);
        HudRenderCallback.EVENT.register(SanityHud::render);
        HudRenderCallback.EVENT.register(JumpscareOverlay::render);
        HudRenderCallback.EVENT.register(BootSequence::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (flashlightKey.wasPressed()) {
                if (client.player != null) ClientPlayNetworking.send(FlashlightToggle.Payload.INSTANCE);
            }
            while (staticKey.wasPressed()) {
                ThresholdConfig.cameraStatic = !ThresholdConfig.cameraStatic;
                ThresholdConfig.save();
                if (client.player != null) {
                    client.player.sendMessage(Text.translatable(ThresholdConfig.cameraStatic
                            ? "message.backrooms.static_on" : "message.backrooms.static_off").formatted(Formatting.GRAY), true);
                }
            }
            while (settingsKey.wasPressed()) {
                client.setScreen(new ThresholdSettingsScreen(client.currentScreen));
            }
            Hallucinations.tick(client);
            Ambience.tick(client);
            Bodycam.tick(client);
            JumpscareOverlay.tick();
            BootSequence.tick();
        });
    }

    /** Low, long-bodied hound built on the quadruped model. */
    static class HoundRenderer extends MobEntityRenderer<HoundEntity, PigEntityModel<HoundEntity>> {
        private static final Identifier TEXTURE = BackroomsMod.id("textures/entity/hound.png");

        HoundRenderer(EntityRendererFactory.Context ctx) {
            super(ctx, new PigEntityModel<>(ctx.getPart(HOUND_LAYER)), 0.6f);
        }

        @Override
        protected void scale(HoundEntity entity, MatrixStack matrices, float tickDelta) {
            matrices.scale(1.1f, 1.0f, 1.5f);
        }

        @Override
        public Identifier getTexture(HoundEntity entity) {
            return TEXTURE;
        }
    }

    /** Wears a copied player's skin. Gets taller and thinner once it stops pretending. */
    static class PlayerMimicRenderer extends MobEntityRenderer<com.backroomsmod.entity.PlayerMimicEntity,
            net.minecraft.client.render.entity.model.PlayerEntityModel<com.backroomsmod.entity.PlayerMimicEntity>> {
        PlayerMimicRenderer(EntityRendererFactory.Context ctx) {
            super(ctx, new net.minecraft.client.render.entity.model.PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.5f);
        }

        @Override
        protected void scale(com.backroomsmod.entity.PlayerMimicEntity entity, MatrixStack matrices, float tickDelta) {
            if (entity.isRevealed()) matrices.scale(0.85f, 1.25f, 0.85f);
        }

        @Override
        public Identifier getTexture(com.backroomsmod.entity.PlayerMimicEntity entity) {
            var copied = entity.getCopied();
            if (copied.isEmpty()) return net.minecraft.client.util.DefaultSkinHelper.getTexture();
            var handler = net.minecraft.client.MinecraftClient.getInstance().getNetworkHandler();
            var entry = handler == null ? null : handler.getPlayerListEntry(copied.get());
            return entry != null ? entry.getSkinTextures().texture()
                    : net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(copied.get()).texture();
        }
    }

    /** Looks like the Wanderer — but look at its eyes. */
    static class WandererMimicRenderer extends MobEntityRenderer<com.backroomsmod.entity.WandererMimicEntity,
            VillagerResemblingModel<com.backroomsmod.entity.WandererMimicEntity>> {
        private static final Identifier TEXTURE = BackroomsMod.id("textures/entity/wanderer_mimic.png");

        WandererMimicRenderer(EntityRendererFactory.Context ctx) {
            super(ctx, new VillagerResemblingModel<>(ctx.getPart(EntityModelLayers.WANDERING_TRADER)), 0.5f);
        }

        @Override
        public Identifier getTexture(com.backroomsmod.entity.WandererMimicEntity entity) {
            return TEXTURE;
        }
    }

    /**
     * Under the carpet it's just a moving lump of carpet; when it surfaces it's a low, mangy
     * hound-shaped thing.
     */
    static class CarpetCrawlerRenderer extends MobEntityRenderer<com.backroomsmod.entity.CarpetCrawlerEntity,
            PigEntityModel<com.backroomsmod.entity.CarpetCrawlerEntity>> {
        private static final Identifier TEXTURE = BackroomsMod.id("textures/entity/carpet_crawler.png");
        private final net.minecraft.client.render.block.BlockRenderManager blocks;

        CarpetCrawlerRenderer(EntityRendererFactory.Context ctx) {
            super(ctx, new PigEntityModel<>(ctx.getPart(HOUND_LAYER)), 0.4f);
            this.blocks = ctx.getBlockRenderManager();
        }

        @Override
        public void render(com.backroomsmod.entity.CarpetCrawlerEntity e, float yaw, float td, MatrixStack m,
                           net.minecraft.client.render.VertexConsumerProvider vcp, int light) {
            if (!e.isBurrowed()) {
                super.render(e, yaw, td, m, vcp, light);
                return;
            }
            float t = e.age + td;
            m.push();
            m.translate(-0.45, 0.0, -0.45);
            m.scale(0.9f, 0.18f + 0.06f * net.minecraft.util.math.MathHelper.sin(t * 0.4f), 0.9f); // a breathing lump
            blocks.renderBlockAsEntity(com.backroomsmod.block.ModBlocks.MOIST_CARPET.getDefaultState(), m, vcp, light,
                    net.minecraft.client.render.OverlayTexture.DEFAULT_UV);
            m.pop();
        }

        @Override
        protected void scale(com.backroomsmod.entity.CarpetCrawlerEntity e, MatrixStack m, float td) {
            m.scale(0.9f, 0.7f, 1.4f);
        }

        @Override
        public Identifier getTexture(com.backroomsmod.entity.CarpetCrawlerEntity e) {
            return TEXTURE;
        }
    }

    /** Hooded survivor, villager-shaped. */
    static class WandererRenderer extends MobEntityRenderer<WandererEntity, VillagerResemblingModel<WandererEntity>> {
        private static final Identifier TEXTURE = BackroomsMod.id("textures/entity/wanderer.png");

        WandererRenderer(EntityRendererFactory.Context ctx) {
            super(ctx, new VillagerResemblingModel<>(ctx.getPart(EntityModelLayers.WANDERING_TRADER)), 0.5f);
        }

        @Override
        public Identifier getTexture(WandererEntity entity) {
            return TEXTURE;
        }
    }
}
