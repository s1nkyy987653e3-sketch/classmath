package ru.classmath.classroom.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.classmath.classroom.ClassMathOptions;

/** Branded loading card over Minecraft's terrain-loading screen during ClassMath entry. */
@Mixin(DownloadingTerrainScreen.class)
public abstract class DownloadingTerrainScreenMixin {
    @Shadow @Final private MinecraftClient client;

    @Inject(method = "render", at = @At("TAIL"))
    private void classmath$renderLoadingCard(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!ClassMathOptions.startRequested && !ClassMathOptions.inWorldSession) return;
        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();
        int cardWidth = Math.min(360, sw - 32);
        int left = (sw - cardWidth) / 2;
        int top = sh / 2 - 42;
        context.fill(0, 0, sw, sh, 0x500B100E);
        context.fill(left + 4, top + 5, left + cardWidth + 4, top + 107, 0x55000000);
        context.fill(left, top, left + cardWidth, top + 102, 0xF018211E);
        context.fill(left, top, left + cardWidth, top + 3, 0xFF91B98A);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("КЛАССМАТ • 9 «Б»"), sw / 2, top + 18, 0xFFEDE7D5);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("Готовим кабинет к уроку"), sw / 2, top + 39, 0xFFBFD2B8);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("Создаём класс и расставляем парты…"), sw / 2, top + 57, 0xFFD4D9CE);
        int barLeft = left + 26, barTop = top + 79, barWidth = cardWidth - 52;
        context.fill(barLeft, barTop, barLeft + barWidth, barTop + 6, 0xFF35423A);
        int pulse = (int) ((System.currentTimeMillis() / 14L) % (barWidth + 44)) - 22;
        int fillLeft = Math.max(0, pulse), fillRight = Math.min(barWidth, pulse + 44);
        if (fillRight > fillLeft) context.fill(barLeft + fillLeft, barTop, barLeft + fillRight, barTop + 6, 0xFF91B98A);
    }
}
