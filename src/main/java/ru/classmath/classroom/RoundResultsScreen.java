package ru.classmath.classroom;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** End-of-round standings and rewards, delivered from the authoritative server. */
public final class RoundResultsScreen extends Screen {
    private final String title;
    private final List<String> lines;

    public RoundResultsScreen(String title, List<String> lines) {
        super(Text.literal("Итоги раунда"));
        this.title = title;
        this.lines = List.copyOf(lines);
    }

    @Override protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("В лобби"), button -> close())
                .dimensions(width / 2 - 50, height / 2 + 86, 100, 22).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int left = width / 2 - 175, top = height / 2 - 100;
        context.fill(left + 4, top + 5, left + 354, top + 215, 0x55000000);
        context.fill(left, top, left + 350, top + 210, 0xF0192420);
        context.fill(left, top, left + 350, top + 4, 0xFF8BAE86);
        context.fill(left + 12, top + 13, left + 15, top + 39, 0xFFFFD66B);
        context.fill(left + 335, top + 13, left + 338, top + 39, 0xFF62835D);
        int resultColor = title.contains("ПОБЕД") ? 0xFFFFD66B : title.contains("ПОРАЖЕНИЕ") || title.contains("НЕ ВЫПОЛНЕНА") ? 0xFFE2766E : 0xFFBFD3B8;
        context.drawCenteredTextWithShadow(textRenderer, "ИТОГИ ПРОБНИКА", width / 2, top + 13, 0xFFCBD8C5);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 31, resultColor);
        int y = top + 55;
        int row = 0;
        for (String line : lines) {
            int rowLeft = left + 18, rowRight = left + 332;
            context.fill(rowLeft, y - 3, rowRight, y + 12, row++ % 2 == 0 ? 0x66334239 : 0x33334239);
            context.fill(rowLeft, y - 3, rowLeft + 3, y + 12, 0xFF83A97B);
            context.drawCenteredTextWithShadow(textRenderer, line, width / 2, y, 0xFFF0E9D5);
            y += 17;
            if (y > top + 148) break;
        }
        super.render(context, mouseX, mouseY, delta);
    }
}
