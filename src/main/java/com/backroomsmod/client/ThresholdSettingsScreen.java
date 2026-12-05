package com.backroomsmod.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** In-game THRESHOLD options (press O, or Mod Menu -> THRESHOLD -> Config). */
public class ThresholdSettingsScreen extends Screen {
    private static final float[] STATIC_LEVELS = {0.3f, 0.6f, 1.0f};
    private static final String[] STATIC_NAMES = {"low", "normal", "strong"};

    private static int staticIndex() {
        for (int i = 0; i < STATIC_LEVELS.length; i++) if (ThresholdConfig.staticStrength <= STATIC_LEVELS[i] + 0.01f) return i;
        return STATIC_LEVELS.length - 1;
    }

    private static Text strengthLabel() {
        return Text.translatable("options.threshold.static_strength").append(": ")
                .append(Text.translatable("options.threshold.static_strength." + STATIC_NAMES[staticIndex()]));
    }

    private static final float[] SHAKE_LEVELS = {0f, 0.5f, 1f, 2f};
    private static final String[] SHAKE_NAMES = {"off", "low", "normal", "high"};
    private final Screen parent;

    public ThresholdSettingsScreen(Screen parent) {
        super(Text.translatable("options.threshold.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 4;
        toggle(x, y, "bodycam", () -> ThresholdConfig.bodycam, v -> ThresholdConfig.bodycam = v);
        toggle(x, y += 24, "filter", () -> ThresholdConfig.filter, v -> ThresholdConfig.filter = v);
        toggle(x, y += 24, "static", () -> ThresholdConfig.cameraStatic, v -> ThresholdConfig.cameraStatic = v);
        addDrawableChild(ButtonWidget.builder(strengthLabel(), b -> {
            ThresholdConfig.staticStrength = STATIC_LEVELS[(staticIndex() + 1) % STATIC_LEVELS.length];
            ThresholdConfig.save();
            b.setMessage(strengthLabel());
        }).dimensions(x, y += 24, 200, 20).build());
        toggle(x, y += 24, "fog", () -> ThresholdConfig.customFog, v -> ThresholdConfig.customFog = v);
        toggle(x, y += 24, "jumpscares", () -> ThresholdConfig.jumpscares, v -> ThresholdConfig.jumpscares = v);
        addDrawableChild(ButtonWidget.builder(shakeLabel(), b -> {
            ThresholdConfig.cameraShake = SHAKE_LEVELS[(shakeIndex() + 1) % SHAKE_LEVELS.length];
            ThresholdConfig.save();
            b.setMessage(shakeLabel());
        }).dimensions(x, y += 24, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("options.threshold.all_off"), b -> {
            ThresholdConfig.bodycam = ThresholdConfig.filter = ThresholdConfig.cameraStatic = ThresholdConfig.customFog = false;
            ThresholdConfig.cameraShake = 0f;
            ThresholdConfig.save();
            clearAndInit();
        }).dimensions(x, y += 30, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, b -> close()).dimensions(x, y + 30, 200, 20).build());
    }

    private void toggle(int x, int y, String key, Supplier<Boolean> get, Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(label(key, get.get()), b -> {
            set.accept(!get.get());
            ThresholdConfig.save();
            b.setMessage(label(key, get.get()));
        }).dimensions(x, y, 200, 20).tooltip(net.minecraft.client.gui.tooltip.Tooltip.of(
                Text.translatable("options.threshold." + key + ".tooltip"))).build());
    }

    private static Text label(String key, boolean on) {
        return Text.translatable("options.threshold." + key).append(": ").append(on ? ScreenTexts.ON : ScreenTexts.OFF);
    }

    private static int shakeIndex() {
        for (int i = 0; i < SHAKE_LEVELS.length; i++) if (ThresholdConfig.cameraShake <= SHAKE_LEVELS[i] + 0.01f) return i;
        return SHAKE_LEVELS.length - 1;
    }

    private static Text shakeLabel() {
        return Text.translatable("options.threshold.shake").append(": ")
                .append(Text.translatable("options.threshold.shake." + SHAKE_NAMES[shakeIndex()]));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 4 - 20, 0xFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
