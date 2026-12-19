package ru.classmath.classroom.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.classmath.classroom.ClassMathOptions;

/** Completes the vanilla create-world form automatically for a new ClassMath session. */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    @Shadow @Final protected MinecraftClient client;

    @Invoker("createLevel")
    protected abstract void classmath$createLevel();

    @Inject(method = "init", at = @At("TAIL"))
    private void classmath$startConfiguredWorld(CallbackInfo ci) {
        if (!ClassMathOptions.autoCreateWorldRequested) return;
        client.execute(() -> {
            if (!ClassMathOptions.autoCreateWorldRequested || client.currentScreen != (Object) this) return;
            ClassMathOptions.autoCreateWorldRequested = false;
            classmath$createLevel();
        });
    }
}
