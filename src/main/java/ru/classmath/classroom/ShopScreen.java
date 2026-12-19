package ru.classmath.classroom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Lobby shop with server-authoritative purchases and live balance updates. */
public final class ShopScreen extends Screen {
    public ShopScreen() { super(Text.literal("Магазин перед пробником")); }

    @Override protected void init() {
        int cx = width / 2;
        int top = height / 2 - 40;
        addDrawableChild(ButtonWidget.builder(Text.literal("▣  ДОП. СНИМОК ТЕЛЕФОНА     • 20 монет"), b -> ClassMathClientNetwork.buyShopOffer(0))
                .dimensions(cx - 145, top, 290, 27).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("✎  ЗАПАСНАЯ БУМАГА             • 5 монет"), b -> ClassMathClientNetwork.buyShopOffer(1))
                .dimensions(cx - 145, top + 33, 290, 27).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("✦  ТАЛОН СПОКОЙСТВИЯ          • 25 монет"), b -> ClassMathClientNetwork.buyShopOffer(2))
                .dimensions(cx - 145, top + 66, 290, 27).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(cx - 48, top + 97, 96, 20).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int left = width / 2 - 170, top = height / 2 - 85;
        context.fill(left + 4, top + 5, left + 344, top + 195, 0x52000000);
        context.fill(left, top, left + 340, top + 190, 0xF0192420);
        context.fill(left, top, left + 340, top + 3, 0xFF8BAE86);
        context.fill(left + 10, top + 11, left + 13, top + 35, 0xFFFFD66B);
        context.fill(left + 327, top + 11, left + 330, top + 35, 0xFF62835D);
        for (int i = 0; i < 3; i++) {
            int rowY = height / 2 - 40 + i * 29;
            int color = i == 0 ? 0xFF638EAE : i == 1 ? 0xFFB7A773 : 0xFF79A277;
            context.fill(left + 14, rowY, left + 18, rowY + 22, color);
        }
        context.drawCenteredTextWithShadow(textRenderer, "МАГАЗИН • ПОДГОТОВКА К РАУНДУ", width / 2, top + 13, 0xFFF0E9D5);
        context.drawCenteredTextWithShadow(textRenderer, "Баланс: " + ClassMathClientState.shopBalance + " монет", width / 2, top + 29, 0xFFFFD66B);
        context.drawCenteredTextWithShadow(textRenderer, "Фото-пропуски: " + ClassMathClientState.bankedPhotoPasses
                        + "  •  талоны спокойствия: " + ClassMathClientState.bankedCalmVouchers,
                width / 2, top + 47, 0xFFCBD8C5);
        if (!ClassMathClientState.shopNotice.isEmpty())
            context.drawCenteredTextWithShadow(textRenderer, ClassMathClientState.shopNotice, width / 2, top + 166, 0xFFE9DED0);
        super.render(context, mouseX, mouseY, delta);
    }
}
