package ru.classmath.classroom;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class ClassMathClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                screen.addDrawableChild(ButtonWidget.builder(Text.literal("КЛАССМАТ • НОВАЯ ИГРА"),
                                button -> client.setScreen(new ClassMathSetupScreen(screen)))
                        .dimensions(scaledWidth / 2 - 100, scaledHeight - 42, 200, 20)
                        .build());
            }
        });
    }
}
