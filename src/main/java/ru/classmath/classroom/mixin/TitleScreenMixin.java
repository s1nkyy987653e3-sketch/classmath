package ru.classmath.classroom.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private void classmath$addSetupButton(CallbackInfo ci) {
        // Clear an abandoned setup request when returning to the title screen.
        ru.classmath.classroom.ClassMathOptions.startRequested = false;
        ru.classmath.classroom.ClassMathOptions.autoCreateWorldRequested = false;
        TitleScreen screen = (TitleScreen) (Object) this;
        int x = screen.width / 2 - 100;
        int y = screen.height - 42;
        screen.addDrawableChild(ButtonWidget.builder(Text.literal("КЛАССМАТ • НОВАЯ ИГРА"),
                        button -> MinecraftClient.getInstance().setScreen(new ru.classmath.classroom.ClassMathSetupScreen(screen)))
                .dimensions(x, y, 200, 20)
                .build());
    }
}
