package ru.classmath.classroom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** A page-like, responsive exam interface with persistent local answer marks. */
public final class ExamScreen extends Screen {
    private final long seed;
    private final int difficulty, total, question;
    private int panelLeft, panelTop, panelWidth;

    public ExamScreen(long seed, int difficulty, int total, int question) {
        super(Text.literal("Пробник по математике"));
        this.seed = seed;
        this.difficulty = difficulty;
        this.total = total;
        this.question = question;
    }

    @Override protected void init() {
        panelWidth = Math.min(460, width - 24);
        panelLeft = (width - panelWidth) / 2;
        panelTop = height / 2 - 108;
        ClassMathProblem problem = ClassMathProblem.create(seed, question, difficulty);
        int chosen = ClassMathClientState.selectedAnswers.getOrDefault(question, -1);
        int photoCharges = ClassMathClientState.phoneUsesRemaining;
        ButtonWidget photoButton = ButtonWidget.builder(Text.literal("СНИМОК " + photoCharges),
                widget -> ClassMathClientNetwork.requestSnapshot(question))
                .dimensions(panelLeft + panelWidth - 103, panelTop + 15, 85, 20).build();
        photoButton.active = photoCharges > 0;
        addDrawableChild(photoButton);
        int gap = 8, answerWidth = (panelWidth - 48 - gap) / 2;
        for (int i = 0; i < 4; i++) {
            final int choice = i;
            int row = i / 2, col = i % 2;
            ButtonWidget button = ButtonWidget.builder(answerText(i, problem, chosen), widget -> {
                ClassMathClientState.selectedAnswers.put(question, choice);
                ClassMathClientNetwork.sendAnswer(question, choice);
                client.setScreen(new ExamScreen(seed, difficulty, total, question));
            }).dimensions(panelLeft + 20 + col * (answerWidth + gap), panelTop + 111 + row * 27,
                    answerWidth, 22).build();
            button.active = chosen < 0;
            addDrawableChild(button);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("← Назад"), button -> goTo(question - 1))
                .dimensions(panelLeft + 18, panelTop + 174, 82, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), button -> close())
                .dimensions(width / 2 - 42, panelTop + 174, 84, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Дальше →"), button -> goTo(question + 1))
                .dimensions(panelLeft + panelWidth - 100, panelTop + 174, 82, 20).build());
    }

    private Text answerText(int index, ClassMathProblem problem, int chosen) {
        String marker = index == chosen ? "  ✓ ОТМЕЧЕНО" : "";
        return Text.literal((char) ('A' + index) + "   " + problem.answers[index] + marker);
    }

    private void goTo(int target) {
        if (target < 0 || target >= total) return;
        ClassMathClientState.currentQuestion = target;
        client.setScreen(new ExamScreen(seed, difficulty, total, target));
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        panelWidth = Math.min(460, width - 24);
        panelLeft = (width - panelWidth) / 2;
        panelTop = height / 2 - 108;
        context.fill(panelLeft + 4, panelTop + 5, panelLeft + panelWidth + 4, panelTop + 224, 0x52000000);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 220, 0xF018211E);
        context.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 3, 0xFF92B98A);
        context.fill(panelLeft + 14, panelTop + 13, panelLeft + 42, panelTop + 41, 0xFF273A30);
        context.drawCenteredTextWithShadow(textRenderer, "№", panelLeft + 28, panelTop + 21, 0xFFFFD66B);
        context.drawTextWithShadow(textRenderer, "ПРОБНИК • МАТЕМАТИКА", panelLeft + 51, panelTop + 13, 0xFFBFD3B8);
        context.drawTextWithShadow(textRenderer, "Задание " + (question + 1) + " из " + total,
                panelLeft + 51, panelTop + 27, 0xFFF0E9D5);
        int progressX = panelLeft + 14, progressY = panelTop + 48, progressW = panelWidth - 28;
        context.fill(progressX, progressY, progressX + progressW, progressY + 4, 0xFF334039);
        int progress = total <= 1 ? progressW : progressW * (question + 1) / total;
        if (progress > 0) context.fill(progressX, progressY, progressX + progress, progressY + 4, 0xFF91B98A);
        ClassMathProblem problem = ClassMathProblem.create(seed, question, difficulty);
        int textY = panelTop + 61;
        for (OrderedText line : textRenderer.wrapLines(Text.literal(problem.prompt), panelWidth - 40)) {
            context.drawCenteredTextWithShadow(textRenderer, line, width / 2, textY, 0xFFFFFFFF);
            textY += 12;
            if (textY > panelTop + 99) break;
        }
        boolean marked = ClassMathClientState.selectedAnswers.containsKey(question);
        String footer = marked ? "Ответ сохранён • используй стрелки для перехода" : "Выбери один вариант ответа";
        context.drawCenteredTextWithShadow(textRenderer, footer, width / 2, panelTop + 163,
                marked ? 0xFF91B98A : 0xFFB7C3B4);
        super.render(context, mouseX, mouseY, delta);
    }
}
