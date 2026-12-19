package ru.classmath.classroom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Dedicated ClassMath hub instead of dropping directly into vanilla world selection. */
public final class ClassMathMainMenuScreen extends Screen {
    private final Screen parent;

    public ClassMathMainMenuScreen(Screen parent) {
        super(Text.literal("КласcМат"));
        this.parent = parent;
    }

    @Override protected void init() {
        int cx = width / 2;
        int top = height / 2 - 12;
        int buttonWidth = Math.min(280, width - 40);
        int left = cx - buttonWidth / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("НОВАЯ ИГРА  →"), b ->
                        client.setScreen(new ClassMathSetupScreen(this)))
                .dimensions(left, top, buttonWidth, 26).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("МОИ МИРЫ"), b ->
                        client.setScreen(new SelectWorldScreen(this)))
                .dimensions(left, top + 36, buttonWidth, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("ВЕРНУТЬСЯ"), b -> client.setScreen(parent))
                .dimensions(left, top + 70, buttonWidth, 22).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int w = width, h = height;
        context.fill(0, 0, w, h, 0xFF111A17);
        for (int x = 0; x < w; x += 32) context.fill(x, 0, x + 1, h, 0x142B4839);
        for (int y = 0; y < h; y += 32) context.fill(0, y, w, y + 1, 0x142B4839);
        int cardWidth = Math.min(360, w - 24);
        int left = (w - cardWidth) / 2;
        int top = h / 2 - 112;
        context.fill(left + 5, top + 6, left + cardWidth + 5, top + 224, 0x55000000);
        context.fill(left, top, left + cardWidth, top + 218, 0xF01B2823);
        context.fill(left, top, left + cardWidth, top + 4, 0xFF8EB48A);
        context.fill(left + 18, top + 20, left + 22, top + 71, 0xFFFFD66B);
        context.drawTextWithShadow(textRenderer, "КЛАССМАТ", left + 34, top + 22, 0xFFF2EBDD);
        context.drawTextWithShadow(textRenderer, "МАТЕМАТИЧЕСКИЙ КЛАСС • 9 «Б»", left + 34, top + 43, 0xFFB7CCB0);
        context.fill(left + 20, top + 84, left + cardWidth - 20, top + 85, 0xFF46584B);
        context.drawCenteredTextWithShadow(textRenderer, "Выбери, куда отправиться", w / 2, top + 98, 0xFFD8E0D3);
        context.drawCenteredTextWithShadow(textRenderer, "Настрой пробник или открой сохранённый мир", w / 2, top + 119, 0xFF9FAB9C);
        super.render(context, mouseX, mouseY, delta);
    }
}
