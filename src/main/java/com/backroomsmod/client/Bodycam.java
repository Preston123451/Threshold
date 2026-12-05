package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.entity.NightmareEntity;
import com.backroomsmod.entity.SanityDrainer;
import com.backroomsmod.entity.LurkerEntity;
import com.backroomsmod.item.FlashlightItem;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The TRC bodycam: REC overlay, timestamp, battery readout, camera static and handheld shake.
 * Active inside the Backrooms and whenever a Nightmare is near.
 */
public final class Bodycam {
    private static final Identifier[] STATIC = {
            BackroomsMod.id("textures/gui/static_0.png"), BackroomsMod.id("textures/gui/static_1.png"),
            BackroomsMod.id("textures/gui/static_2.png"), BackroomsMod.id("textures/gui/static_3.png")};
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("MMM dd yyyy  HH:mm:ss", Locale.US);

    /** Latest contract / rank info from the server. */
    public static com.backroomsmod.company.Contracts.Payload contract;

    /** 0..1: how close the nearest threat is (drives static + shake). */
    private static float threat;
    private static float glitch; // brief bursts of heavy static

    public static boolean active(MinecraftClient client) {
        return client.player != null && client.world != null
                && (Hallucinations.inBackrooms(client) || nightmareNear(client));
    }

    private static boolean nightmareNear(MinecraftClient client) {
        for (Entity e : client.world.getEntities()) {
            if (e instanceof NightmareEntity && e.squaredDistanceTo(client.player) < 48 * 48) return true;
        }
        return false;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        float nearest = 0f;
        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof SanityDrainer || e instanceof LurkerEntity || e instanceof NightmareEntity)) continue;
            double d = Math.sqrt(e.squaredDistanceTo(client.player));
            nearest = Math.max(nearest, (float) MathHelper.clamp(1 - d / 24, 0, 1));
        }
        threat = MathHelper.lerp(0.15f, threat, nearest);
        glitch = Math.max(0, glitch - 0.08f);
        if (active(client) && client.world.random.nextFloat() < 0.0015f + threat * 0.012f) glitch = 1f;
    }

    public static void kick() {
        glitch = 1f;
    }

    /** The camera is glitching right now (the Camera Man shows up only in these moments). */
    public static boolean glitching() {
        return glitch > 0.3f;
    }

    /** Latest TRC Locator ping and when it arrived. */
    public static com.backroomsmod.item.Locator.Payload locator;
    private static long locatorTime;

    public static void locatorPing(com.backroomsmod.item.Locator.Payload p) {
        locator = p;
        locatorTime = System.currentTimeMillis();
    }

    /** Teammates on the radio: "name|level|distance;..." */
    private static String roster = "";
    private static long rosterTime;

    public static void radio(String r) {
        roster = r;
        rosterTime = System.currentTimeMillis();
    }

    private static void renderRadio(DrawContext ctx, MinecraftClient client, int w, int h) {
        if (roster.isEmpty() || System.currentTimeMillis() - rosterTime > 5000) return;
        int y = h - 30 - 10 * roster.split(";").length;
        for (String entry : roster.split(";")) {
            String[] p = entry.split("\\|");
            if (p.length < 3) continue;
            Text where = p[1].isEmpty() ? Text.translatable("radio.threshold.outside")
                    : Text.translatable("level.backrooms." + p[1]);
            int dist = Integer.parseInt(p[2]);
            Text line = Text.literal("📻 " + p[0] + " — ").append(where).append(dist >= 0 ? " · " + dist + "m" : "");
            ctx.drawTextWithShadow(client.textRenderer, line, 16, y, 0x80E080);
            y += 10;
        }
    }

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private static void renderLocator(DrawContext ctx, MinecraftClient client, int w, int h) {
        var p = client.player;
        boolean holding = p.getMainHandStack().isOf(com.backroomsmod.item.ModItems.TRC_LOCATOR)
                || p.getOffHandStack().isOf(com.backroomsmod.item.ModItems.TRC_LOCATOR);
        if (!holding) return;
        Text label;
        int color = 0x60FF80;
        if (locator == null || System.currentTimeMillis() - locatorTime > 4000 || locator.distance() < 0
                || client.world.random.nextFloat() < 0.04f) { // it glitches out now and then
            label = Text.translatable("hud.threshold.locator_none");
            color = 0xA0A0A0;
        } else {
            double bearing = Math.toDegrees(Math.atan2(-locator.dx(), locator.dz())); // MC yaw convention
            double rel = MathHelper.wrapDegrees(bearing - p.getYaw());
            int idx = Math.floorMod((int) Math.round(rel / 45.0), 8);
            label = Text.translatable("hud.threshold.locator", ARROWS[idx], locator.distance());
        }
        int tw = client.textRenderer.getWidth(label);
        int jitter = client.world.random.nextInt(10) == 0 ? client.world.random.nextInt(3) - 1 : 0;
        ctx.drawTextWithShadow(client.textRenderer, label, (w - tw) / 2 + jitter, h - 70, color);
    }

    // --- camera shake (called from the GameRenderer mixin) ----------------------------------

    private static boolean finale(MinecraftClient client) {
        return client.world != null && com.backroomsmod.world.BackroomsLevel.of(client.world) == com.backroomsmod.world.BackroomsLevel.END;
    }

    public static void applyShake(MatrixStack matrices, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (ThresholdConfig.cameraShake <= 0 || !active(client)) return;
        if (finale(client)) { // a slow, calm sway at the end
            float t = (client.player.age + tickDelta) * 0.02f;
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(t) * 0.6f * ThresholdConfig.cameraShake));
            return;
        }
        float t = (client.player.age + tickDelta) * 0.05f;
        float sanityFactor = MathHelper.clamp((60f - SanityHud.sanity) / 60f, 0f, 1f);
        float amp = (0.35f + (client.player.isSprinting() ? 0.9f : 0f) + sanityFactor * 0.9f + threat * 1.4f + glitch * 1.5f)
                * ThresholdConfig.cameraShake;
        // Layered sines at odd frequencies read as natural handheld wobble.
        float pitch = (MathHelper.sin(t * 2.1f) * 0.6f + MathHelper.sin(t * 5.3f) * 0.3f + MathHelper.sin(t * 13.7f) * 0.1f) * amp;
        float yaw = (MathHelper.sin(t * 1.7f + 1.3f) * 0.6f + MathHelper.sin(t * 4.9f) * 0.3f) * amp;
        float roll = (MathHelper.sin(t * 1.3f + 2.1f) * 0.7f + MathHelper.sin(t * 6.1f) * 0.2f) * amp * 0.8f;
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
    }

    // --- HUD ---------------------------------------------------------------------------------

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || !active(client)) return;
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        long ticks = client.world.getTime();

        boolean finale = finale(client);
        if (ThresholdConfig.cameraStatic && !finale) {
            float sanityFactor = MathHelper.clamp((50f - SanityHud.sanity) / 50f, 0f, 1f);
            // Kept gentle on the eyes: faint, capped low, and scaled by the player's Static strength option.
            float alpha = MathHelper.clamp(0.02f + threat * 0.10f + sanityFactor * 0.05f + glitch * 0.15f, 0f, 0.22f)
                    * ThresholdConfig.staticStrength;
            RenderSystem.enableBlend();
            ctx.setShaderColor(1f, 1f, 1f, alpha);
            long step = ticks / 3; // change the noise pattern every 3 ticks, not every frame (much less flicker)
            Identifier frame = STATIC[(int) (step % STATIC.length)];
            int ox = (int) ((step * 37) % 64), oy = (int) ((step * 53) % 64);
            ctx.drawTexture(frame, 0, 0, w, h, ox, oy, 128, 128, 128, 128);
            ctx.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.disableBlend();
        }
        if (ThresholdConfig.filter && !finale) {
            // scanlines
            for (int y = 0; y < h; y += 3) ctx.fill(0, y, w, y + 1, 0x14000000);
            if (glitch > 0.5f) { // tracking error bar
                int barY = (int) ((ticks * 7) % Math.max(1, h));
                ctx.fill(0, barY, w, barY + 6, 0x1AFFFFFF);
            }
        }
        renderLocator(ctx, client, w, h);
        renderRadio(ctx, client, w, h);
        if (!ThresholdConfig.bodycam) return;

        int white = 0xE8E8E8;
        int m = 10, len = 14;
        // viewfinder corner brackets
        ctx.fill(m, m, m + len, m + 1, 0xCCFFFFFF);
        ctx.fill(m, m, m + 1, m + len, 0xCCFFFFFF);
        ctx.fill(w - m - len, m, w - m, m + 1, 0xCCFFFFFF);
        ctx.fill(w - m - 1, m, w - m, m + len, 0xCCFFFFFF);
        ctx.fill(m, h - m - 1, m + len, h - m, 0xCCFFFFFF);
        ctx.fill(m, h - m - len, m + 1, h - m, 0xCCFFFFFF);
        ctx.fill(w - m - len, h - m - 1, w - m, h - m, 0xCCFFFFFF);
        ctx.fill(w - m - 1, h - m - len, w - m, h - m, 0xCCFFFFFF);

        // REC
        var tr = client.textRenderer;
        int recX = w - m - 64, recY = m + 6;
        if ((ticks / 10) % 2 == 0) ctx.fill(recX, recY + 1, recX + 6, recY + 7, 0xFFE02020);
        ctx.drawTextWithShadow(tr, Text.literal("REC"), recX + 9, recY, white);
        ctx.drawTextWithShadow(tr, Text.translatable("hud.backrooms.unit"), recX - 30, recY + 11, 0xB0B0B0);
        if (contract != null) {
            Text rank = Text.translatable(com.backroomsmod.company.Ranks.titleKey(contract.rank()));
            ctx.drawTextWithShadow(tr, rank, w - m - 6 - tr.getWidth(rank), recY + 22, 0xD8C060);
            if (!contract.type().isEmpty()) {
                boolean done = contract.progress() >= contract.goal();
                Text job = Text.translatable("hud.threshold.job").append(
                        com.backroomsmod.company.Contracts.describe(contract.type(), contract.target(), contract.goal()));
                String count = contract.type().equals("survive")
                        ? (contract.progress() / 60) + ":" + String.format("%02d", contract.progress() % 60) + " / " + (contract.goal() / 60) + ":00"
                        : contract.progress() + "/" + contract.goal();
                ctx.drawTextWithShadow(tr, job, m + 8, m + 52, done ? 0x70E070 : 0xE8E8E8);
                ctx.drawTextWithShadow(tr, done ? Text.translatable("hud.threshold.job_done") : Text.literal(count),
                        m + 8, m + 63, done ? 0x70E070 : 0xA0A0A0);
            }
        }

        // timestamp
        ctx.drawTextWithShadow(tr, Text.literal(LocalDateTime.now().format(STAMP).toUpperCase(Locale.US)),
                m + 6, h - m - 14, white);

        // light / battery
        ItemStack light = findFlashlight(client);
        String battery;
        int color = white;
        if (light.isEmpty()) {
            battery = "LIGHT --";
        } else {
            int pct = Math.round(100f * (light.getMaxDamage() - light.getDamage()) / light.getMaxDamage());
            battery = (FlashlightItem.isOn(light) ? "LIGHT ON " : "LIGHT OFF ") + pct + "%";
            if (pct <= 20) color = 0xFF5050;
        }
        int bw = tr.getWidth(battery);
        ctx.drawTextWithShadow(tr, Text.literal(battery), w - m - 6 - bw, h - m - 14, color);
        ctx.drawTextWithShadow(tr, Text.translatable("hud.backrooms.light_key"), w - m - 6 - tr.getWidth(Text.translatable("hud.backrooms.light_key")),
                h - m - 25, 0x808080);
    }

    private static ItemStack findFlashlight(MinecraftClient client) {
        ItemStack best = ItemStack.EMPTY;
        var inv = client.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!(s.getItem() instanceof FlashlightItem)) continue;
            if (FlashlightItem.isOn(s)) return s;
            if (best.isEmpty() || s.getDamage() < best.getDamage()) best = s;
        }
        return best;
    }

    private Bodycam() {}
}
