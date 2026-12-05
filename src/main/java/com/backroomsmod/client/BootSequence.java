package com.backroomsmod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

/** First deployment: the bodycam powers on — black screen, green boot text, then static clears. */
public final class BootSequence {
    private static final int LENGTH = 90;
    private static int ticks = -1;

    public static void start() {
        ticks = 0;
    }

    public static void tick() {
        if (ticks >= 0 && ++ticks > LENGTH) ticks = -1;
    }

    public static void render(DrawContext ctx, RenderTickCounter counter) {
        if (ticks < 0) return;
        MinecraftClient client = MinecraftClient.getInstance();
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        float fade = ticks < 70 ? 1f : 1f - (ticks - 70) / 20f;
        ctx.fill(0, 0, w, h, ((int) (fade * 255) << 24));
        int lines = Math.min(6, ticks / 10);
        int y = h / 2 - 40;
        for (int i = 0; i < lines; i++) {
            Text line = Text.translatable("boot.threshold." + i);
            int color = i == 5 ? 0xFF3030 : 0x60FF80;
            ctx.drawTextWithShadow(client.textRenderer, line, w / 2 - 90, y + i * 12, (Math.round(fade * 255) << 24) | color);
        }
        if (ticks % 10 < 5 && ticks < 70) ctx.fill(w / 2 - 90 + 6 * Math.min(30, ticks), y + lines * 12, w / 2 - 84 + 6 * Math.min(30, ticks), y + lines * 12 + 9, 0xFF60FF80);
    }

    private BootSequence() {}
}
