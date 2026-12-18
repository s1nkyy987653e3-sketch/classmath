package ru.classmath.classroom;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.TypedActionResult;

public final class ClassMathClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            ClassMathClientState.waiting = false;
            ClassMathClientState.transitionTicks = 0;
            ClassMathClientState.currentQuestion = 0;
            ClassMathClientState.worldSeed = 0L;
        }));
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.WAITING, (client, handler, buffer, responseSender) -> {
            int joined = buffer.readVarInt();
            int required = buffer.readVarInt();
            client.execute(() -> {
                ClassMathClientState.waiting = true;
                ClassMathClientState.waitingCount = joined;
                ClassMathClientState.waitingRequired = required;
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.TRANSITION, (client, handler, buffer, responseSender) -> {
            String message = buffer.readString(80);
            client.execute(() -> {
                ClassMathClientState.transitionText = message;
                ClassMathClientState.transitionTicks = 40;
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (ClassMathClientState.transitionTicks > 0) ClassMathClientState.transitionTicks--;
        });
        HudRenderCallback.EVENT.register((context, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (ClassMathClientState.waiting && client.world != null) {
                context.fill(0, 0, client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight(), 0xFF000000);
                context.drawCenteredTextWithShadow(client.textRenderer,
                        "ОЖИДАЕМ ИГРОКОВ " + ClassMathClientState.waitingCount + "/" + ClassMathClientState.waitingRequired,
                        client.getWindow().getScaledWidth() / 2, client.getWindow().getScaledHeight() / 2, 0xFFFFFFFF);
                return;
            }
            int ticks = ClassMathClientState.transitionTicks;
            if (ticks <= 0) return;
            int alpha = ticks > 30 ? (40 - ticks) * 25 : (ticks > 10 ? 255 : ticks * 25);
            alpha = Math.max(0, Math.min(255, alpha));
            context.fill(0, 0, client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight(), alpha << 24);
            if (ticks <= 30 && ticks >= 10) context.drawCenteredTextWithShadow(client.textRenderer,
                    ClassMathClientState.transitionText, client.getWindow().getScaledWidth() / 2,
                    client.getWindow().getScaledHeight() / 2, 0xFFFFFFFF);
        });
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.CONFIG, (client, handler, buffer, responseSender) -> {
            int tasks = buffer.readVarInt();
            int difficulty = buffer.readVarInt();
            boolean coop = buffer.readBoolean();
            int players = buffer.readVarInt();
            long worldSeed = buffer.readLong();
            client.execute(() -> {
                ClassMathClientState.worldSeed = worldSeed;
                ClassMathClientState.currentQuestion = 0;
                ClassMathClientState.waiting = false;
                ClassMathClientState.tasks = tasks;
                ClassMathClientState.difficulty = difficulty;
                ClassMathOptions.tasks = tasks;
                ClassMathOptions.difficulty = difficulty;
                ClassMathOptions.coop = coop;
                ClassMathOptions.players = players;
            });
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (!world.isClient) return TypedActionResult.pass(stack);
            if (stack.isOf(ClassMathItems.EXAM_SHEET)) {
                MinecraftClient.getInstance().setScreen(new ExamScreen(ClassMathClientState.worldSeed, ClassMathClientState.difficulty,
                        ClassMathClientState.tasks, ClassMathClientState.currentQuestion));
                return TypedActionResult.success(stack, true);
            }
            if (stack.isOf(ClassMathItems.PHONE)) {
                MinecraftClient.getInstance().setScreen(new PhoneScreen(ClassMathClientState.worldSeed, ClassMathClientState.difficulty,
                        ClassMathClientState.tasks));
                return TypedActionResult.success(stack, true);
            }
            return TypedActionResult.pass(stack);
        });
    }
}
