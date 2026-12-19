package ru.classmath.classroom;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Russian game setup shown before the player enters world creation. */
public final class ClassMathSetupScreen extends Screen {
    private final Screen parent;
    private ButtonWidget modeButton;
    private ButtonWidget playersButton;
    private ButtonWidget tasksButton;
    private ButtonWidget difficultyButton;

    public ClassMathSetupScreen(Screen parent) {
        super(Text.literal("Настройки пробника"));
        this.parent = parent;
    }

    @Override protected void init() {
        int cx = width / 2;
        int y = height / 2 - 50;
        modeButton = addDrawableChild(ButtonWidget.builder(modeText(), button -> {
            ClassMathOptions.coop = !ClassMathOptions.coop;
            refreshLabels();
        }).dimensions(cx - 150, y, 300, 22).build());
        playersButton = addDrawableChild(ButtonWidget.builder(playersText(), button -> {
            ClassMathOptions.players = ClassMathOptions.players % 4 + 1;
            if (ClassMathOptions.players < 2) ClassMathOptions.players = 2;
            refreshLabels();
        }).dimensions(cx - 150, y + 29, 300, 22).build());
        tasksButton = addDrawableChild(ButtonWidget.builder(tasksText(), button -> {
            ClassMathOptions.tasks += 10;
            if (ClassMathOptions.tasks > 100) ClassMathOptions.tasks = 10;
            refreshLabels();
        }).dimensions(cx - 150, y + 58, 300, 22).build());
        difficultyButton = addDrawableChild(ButtonWidget.builder(difficultyText(), button -> {
            ClassMathOptions.difficulty = (ClassMathOptions.difficulty + 1) % ClassMathOptions.DIFFICULTIES.length;
            refreshLabels();
        }).dimensions(cx - 150, y + 87, 300, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Новый мир →"), button -> {
            ClassMathOptions.startRequested = true;
            CreateWorldScreen.create(client, this).thenAccept(screen -> client.execute(() -> client.setScreen(screen)));
        }).dimensions(cx - 150, y + 126, 146, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Мои миры"), button -> {
            ClassMathOptions.startRequested = false;
            client.setScreen(new SelectWorldScreen(this));
        }).dimensions(cx - 150, y + 157, 146, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), button -> {
            ClassMathOptions.startRequested = false;
            client.setScreen(parent);
        }).dimensions(cx + 4, y + 157, 146, 22).build());
        refreshLabels();
    }

    private Text modeText() { return Text.literal("Режим: " + (ClassMathOptions.coop ? "КООП" : "СОЛО")); }
    private Text playersText() { return Text.literal("Игроков в коопе: " + ClassMathOptions.players + " (2–4)"); }
    private Text tasksText() { return Text.literal("Заданий: " + ClassMathOptions.tasks + "  •  цель: " + ClassMathOptions.requiredPoints()); }
    private Text difficultyText() { return Text.literal("Сложность: " + ClassMathOptions.DIFFICULTIES[ClassMathOptions.difficulty] + "  •  " + ClassMathOptions.roundMinutes() + " мин."); }

    private void refreshLabels() {
        if (modeButton != null) modeButton.setMessage(modeText());
        if (playersButton != null) {
            playersButton.setMessage(playersText());
            playersButton.active = ClassMathOptions.coop;
        }
        if (tasksButton != null) tasksButton.setMessage(tasksText());
        if (difficultyButton != null) difficultyButton.setMessage(difficultyText());
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.fill(width / 2 - 174, height / 2 - 101, width / 2 + 174, height / 2 + 111, 0xE91B2523);
        context.fill(width / 2 - 174, height / 2 - 101, width / 2 + 174, height / 2 - 98, 0xFF8BAE86);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("ПРОБНИК • 9 «Б»"), width / 2, height / 2 - 88, 0xFFF0E9D5);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Настрой игру перед началом"), width / 2, height / 2 - 71, 0xFFB8C5B1);
        super.render(context, mouseX, mouseY, delta);
    }
}
