package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.util.Identifier;

/** Full-screen face flash with a scream. Can be turned off with jumpscares=false. */
public final class JumpscareOverlay {
    private static final int DURATION = 14;
    private static Identifier image;
    private static int ticksLeft;

    public static void trigger(String kind) {
        if (kind.equals("boot")) {
            BootSequence.start();
            return;
        }
        Bodycam.kick();
        MinecraftClient client = MinecraftClient.getInstance();
        client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.JUMPSCARE, 1.0f, 1.0f));
        if (!ThresholdConfig.jumpscares) return;
        image = BackroomsMod.id("textures/gui/jumpscare_" + kind + ".png");
        ticksLeft = DURATION;
    }

    public static void tick() {
        if (ticksLeft > 0) ticksLeft--;
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        if (ticksLeft <= 0 || image == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        float alpha = Math.min(1f, ticksLeft / 6f);
        int size = (int) (Math.min(w, h) * (1.3f + (DURATION - ticksLeft) * 0.04f));
        int jx = client.world == null ? 0 : client.world.random.nextInt(9) - 4;
        int jy = client.world == null ? 0 : client.world.random.nextInt(9) - 4;
        ctx.fill(0, 0, w, h, ((int) (alpha * 230) << 24));
        RenderSystem.enableBlend();
        ctx.setShaderColor(1f, 1f, 1f, alpha);
        ctx.drawTexture(image, (w - size) / 2 + jx, (h - size) / 2 + jy, size, size, 0, 0, 256, 256, 256, 256);
        ctx.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    private JumpscareOverlay() {}
}
