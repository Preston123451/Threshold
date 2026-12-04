package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Sanity bar (top-left) and a dark vignette that closes in as sanity drops. */
public final class SanityHud {
    private static final Identifier VIGNETTE = BackroomsMod.id("textures/gui/insanity_vignette.png");

    /** Latest value from the server. */
    public static float sanity = 100f;
    private static float shown = 100f;

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        boolean inBackrooms = Hallucinations.inBackrooms(client);
        shown = MathHelper.lerp(0.1f, shown, sanity);
        if (!inBackrooms && sanity >= 99.5f) return;

        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        float intensity = MathHelper.clamp((70f - shown) / 70f, 0f, 1f);
        if (inBackrooms && intensity > 0f && ThresholdConfig.filter) {
            // Pulse a little when it gets bad.
            float pulse = shown < 25f ? 0.08f * MathHelper.sin((client.world.getTime() + tickCounter.getTickDelta(false)) * 0.35f) : 0f;
            RenderSystem.enableBlend();
            ctx.setShaderColor(1f, 1f, 1f, MathHelper.clamp(intensity * 0.95f + pulse, 0f, 1f));
            ctx.drawTexture(VIGNETTE, 0, 0, w, h, 0, 0, 256, 256, 256, 256);
            ctx.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.disableBlend();
        }

        int x = 18, y = 30;
        if (shown < 25f) { // the bar itself gets jittery
            x += client.world.random.nextInt(3) - 1;
            y += client.world.random.nextInt(3) - 1;
        }
        ctx.drawTextWithShadow(client.textRenderer, Text.translatable("hud.backrooms.sanity"), x, y, 0xE8E2C8);
        int barW = 82, barY = y + 11;
        ctx.fill(x - 1, barY - 1, x + barW + 1, barY + 5, 0xAA000000);
        int fill = Math.round(barW * shown / 100f);
        ctx.fill(x, barY, x + fill, barY + 4, colorFor(shown));
    }

    private static int colorFor(float s) {
        if (s > 60f) return 0xFFD8C978;  // calm: Backrooms yellow
        if (s > 30f) return 0xFFD88A3A;  // uneasy: orange
        return 0xFFB52A2A;               // breaking: red
    }

    private SanityHud() {}
}
