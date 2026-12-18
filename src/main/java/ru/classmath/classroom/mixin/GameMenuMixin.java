package ru.classmath.classroom.mixin;

import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.classmath.classroom.ClassMathClientNetwork;

@Mixin(GameMenuScreen.class)
public abstract class GameMenuMixin {
    @Inject(method = "init", at = @At("TAIL"))
    private void classmath$addSurrenderButton(CallbackInfo ci) {
        GameMenuScreen screen = (GameMenuScreen) (Object) this;
        screen.addDrawableChild(ButtonWidget.builder(Text.literal("Сдаться и в лобби"), button -> ClassMathClientNetwork.sendSurrender())
                .dimensions(screen.width - 160, screen.height - 28, 154, 20)
                .build());
    }
}
