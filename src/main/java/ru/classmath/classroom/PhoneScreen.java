package ru.classmath.classroom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** A compact handset-style screen that renders the one-shot answer snapshot. */
public final class PhoneScreen extends Screen {
    private final long seed;
    private final int difficulty, total, startQuestion;
    private final Screen parent;

    public PhoneScreen(long seed, int difficulty, int total) {
        this(seed, difficulty, total, ClassMathClientState.currentQuestion, null);
    }

    public PhoneScreen(long seed, int difficulty, int total, int startQuestion, Screen parent) {
        super(Text.literal("Телефон — снимок пробника"));
        this.seed = seed;
        this.difficulty = difficulty;
        this.total = total;
        this.startQuestion = Math.max(0, startQuestion);
        this.parent = parent;
    }

    @Override protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal(parent == null ? "Убрать телефон" : "← К пробнику"), button -> {
                    if (parent == null) close(); else client.setScreen(new ExamScreen(seed, difficulty, total, startQuestion));
                })
                .dimensions(width / 2 - 58, height / 2 + 93, 116, 20).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int w = Math.min(316, width - 20), h = 216;
        int left = (width - w) / 2, top = height / 2 - 108;
        context.fill(left + 4, top + 5, left + w + 4, top + h + 5, 0x55000000);
        context.fill(left, top, left + w, top + h, 0xFF101815);
        context.fill(left + 4, top + 4, left + w - 4, top + h - 4, 0xFF23332D);
        context.fill(left + w / 2 - 18, top + 8, left + w / 2 + 18, top + 11, 0xFF0D1311);
        context.drawTextWithShadow(textRenderer, "09:41", left + 14, top + 15, 0xFFB9C9B5);
        int remaining = ClassMathClientState.phoneUsesRemaining;
        boolean hasPhoto = remaining > 0 || ClassMathClientState.phonePhotoAvailable;
        String chargeLabel = "ЗАРЯДЫ: " + remaining;
        context.drawTextWithShadow(textRenderer, chargeLabel,
                left + w - 14 - textRenderer.getWidth(chargeLabel), top + 15,
                remaining > 0 ? 0xFF91B98A : 0xFFE2766E);
        context.fill(left + 12, top + 34, left + w - 12, top + 35, 0xFF53665A);
        context.drawCenteredTextWithShadow(textRenderer, "СНИМОК ПРОБНИКА", width / 2, top + 43, 0xFFDAE8D3);
        context.drawCenteredTextWithShadow(textRenderer, "ОТВЕТЫ • ВАРИАНТЫ A–D", width / 2, top + 57, 0xFF94B98C);
        int start = startQuestion;
        if (hasPhoto) {
            for (int i = 0; i < 3 && start + i < total; i++) {
                int q = start + i, rowY = top + 76 + i * 34;
                context.fill(left + 14, rowY, left + w - 14, rowY + 29, 0xFF18231E);
                context.fill(left + 14, rowY, left + 17, rowY + 29, 0xFF87AF80);
                ClassMathProblem problem = ClassMathProblem.create(seed, q, difficulty);
                String line = String.format(java.util.Locale.ROOT, "%02d  %c   %s", q + 1,
                        (char) ('A' + problem.correct), problem.answers[problem.correct]);
                context.drawTextWithShadow(textRenderer, line, left + 25, rowY + 10, 0xFFF2EFE4);
            }
        } else {
            context.drawCenteredTextWithShadow(textRenderer, "Снимок уже использован", width / 2, top + 96, 0xFFE7A49B);
            context.drawCenteredTextWithShadow(textRenderer, "Осталось полагаться на себя", width / 2, top + 112, 0xFFB9C9B5);
        }
        context.drawCenteredTextWithShadow(textRenderer, "Пользуйся незаметно — учитель наблюдает",
                width / 2, top + h - 38, 0xFF9CA99F);
        super.render(context, mouseX, mouseY, delta);
    }
}
