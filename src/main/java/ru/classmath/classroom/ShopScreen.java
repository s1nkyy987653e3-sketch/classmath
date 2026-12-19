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
        addDrawableChild(ButtonWidget.builder(Text.literal("Доп. снимок телефона • 20 монет"), b -> ClassMathClientNetwork.buyShopOffer(0))
                .dimensions(cx - 145, top, 290, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Запасная смятая бумага • 5 монет"), b -> ClassMathClientNetwork.buyShopOffer(1))
                .dimensions(cx - 145, top + 29, 290, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Талон спокойствия • 25 монет"), b -> ClassMathClientNetwork.buyShopOffer(2))
                .dimensions(cx - 145, top + 58, 290, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(cx - 48, top + 97, 96, 20).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int left = width / 2 - 170, top = height / 2 - 85;
        context.fill(left, top, left + 340, top + 190, 0xF0192420);
        context.fill(left, top, left + 340, top + 3, 0xFF8BAE86);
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
