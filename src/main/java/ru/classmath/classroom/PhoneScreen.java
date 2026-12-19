package ru.classmath.classroom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class PhoneScreen extends Screen {
    private final long seed;
    private final int difficulty, total;

    public PhoneScreen(long seed, int difficulty, int total) {
        super(Text.literal("Телефон — снимок пробника"));
        this.seed = seed;
        this.difficulty = difficulty;
        this.total = total;
    }

    @Override protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), button -> close())
                .dimensions(width / 2 - 48, height / 2 + 86, 96, 20).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int left = width / 2 - 150, top = height / 2 - 92;
        context.fill(left, top, left + 300, top + 204, 0xF50E171B);
        context.fill(left, top, left + 300, top + 4, 0xFF92BC8E);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("СНИМОК • ОТВЕТЫ A–D"), width / 2, top + 15, 0xFFB9DBB5);
        int remaining = ClassMathClientState.phoneUsesRemaining;
        int start = ClassMathClientState.currentQuestion;
        for (int i = 0; i < 3 && start + i < total && remaining > 0; i++) {
            int q = start + i;
            ClassMathProblem problem = ClassMathProblem.create(seed, q, difficulty);
            String line = (q + 1) + ". " + (char) ('A' + problem.correct) + " — " + problem.answers[problem.correct];
            context.drawTextWithShadow(textRenderer, Text.literal(line), left + 18, top + 43 + i * 22, 0xFFF2EFE4);
        }
        String notice = remaining > 0 ? "Осталось снимков: " + remaining + " из 3" : "Снимки закончились";
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(notice), width / 2, top + 123, 0xFF9DAAA0);
        super.render(context, mouseX, mouseY, delta);
    }
}
