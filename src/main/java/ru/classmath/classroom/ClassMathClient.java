package ru.classmath.classroom;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.TypedActionResult;

public final class ClassMathClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.CONFIG, (client, handler, buffer, responseSender) -> {
            int tasks = buffer.readVarInt();
            int difficulty = buffer.readVarInt();
            boolean coop = buffer.readBoolean();
            int players = buffer.readVarInt();
            long worldSeed = buffer.readLong();
            client.execute(() -> {
                ClassMathClientState.worldSeed = worldSeed;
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
                ClassMathClientState.currentQuestion = 0;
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
