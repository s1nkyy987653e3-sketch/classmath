package ru.classmath.classroom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class ExamScreen extends Screen {
    private final long seed;
    private final int difficulty, total;
    private final int question;

    public ExamScreen(long seed, int difficulty, int total, int question) {
        super(Text.literal("Пробник по математике"));
        this.seed = seed;
        this.difficulty = difficulty;
        this.total = total;
        this.question = question;
    }

    @Override protected void init() {
        ClassMathProblem problem = ClassMathProblem.create(seed, question, difficulty);
        for (int i = 0; i < 4; i++) {
            final int choice = i;
            int row = i / 2, col = i % 2;
            ButtonWidget[] answerButton = new ButtonWidget[1];
            answerButton[0] = ButtonWidget.builder(Text.literal((char) ('A' + i) + ".  " + problem.answers[i]), button -> {
                ClassMathClientNetwork.sendAnswer(question, choice);
                for (var widget : children()) if (widget instanceof ButtonWidget other
                        && other.getY() >= height / 2 + 27 && other.getY() < height / 2 + 81) {
                    int index = (other.getY() - (height / 2 + 27)) / 27 * 2
                            + (other.getX() >= width / 2 ? 1 : 0);
                    other.setMessage(Text.literal((char) ('A' + index) + ".  " + problem.answers[index] + (index == choice ? "  ✓ ВЫБРАНО" : "")));
                }
                button.active = false;
            }).dimensions(width / 2 - 154 + col * 156, height / 2 + 27 + row * 27, 150, 22).build();
            addDrawableChild(answerButton[0]);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("← Лист"), button -> {
            if (question > 0) {
                ClassMathClientState.currentQuestion = question - 1;
                client.setScreen(new ExamScreen(seed, difficulty, total, question - 1));
            }
        }).dimensions(width / 2 - 154, height / 2 + 88, 72, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), button -> close())
                .dimensions(width / 2 - 48, height / 2 + 88, 96, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Лист →"), button -> {
            if (question + 1 < total) {
                ClassMathClientState.currentQuestion = question + 1;
                client.setScreen(new ExamScreen(seed, difficulty, total, question + 1));
            }
        }).dimensions(width / 2 + 82, height / 2 + 88, 72, 20).build());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.fill(width / 2 - 170, height / 2 - 70, width / 2 + 170, height / 2 + 118, 0xEE192420);
        context.fill(width / 2 - 170, height / 2 - 70, width / 2 + 170, height / 2 - 67, 0xFF97B58D);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("ЗАДАНИЕ " + (question + 1) + " / " + total), width / 2, height / 2 - 54, 0xFFE9E4D6);
        ClassMathProblem problem = ClassMathProblem.create(seed, question, difficulty);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(problem.prompt), width / 2, height / 2 - 15, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Нажми вариант, чтобы отметить выбранный ответ"), width / 2, height / 2 + 83, 0xFFB9C9B5);
        super.render(context, mouseX, mouseY, delta);
    }
}
