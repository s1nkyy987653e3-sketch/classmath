package ru.classmath.classroom;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.TypedActionResult;

public final class ClassMathClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        EntityRendererRegistry.register(ClassMathEntities.CLASSROOM_NPC, ClassMathNpcRenderer::new);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ClassMathOptions.startRequested) {
                ClassMathClientNetwork.startSession();
                ClassMathOptions.startRequested = false;
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            ClassMathClientState.waiting = false;
            ClassMathClientState.transitionTicks = 0;
            ClassMathClientState.currentQuestion = 0;
            ClassMathClientState.worldSeed = 0L;
            ClassMathClientState.inRound = false;
            ClassMathClientState.phoneUsesRemaining = 1;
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
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.SHOP, (client, handler, buffer, responseSender) -> {
            int balance = buffer.readVarInt();
            int passes = buffer.readVarInt();
            int vouchers = buffer.readVarInt();
            client.execute(() -> {
                ClassMathClientState.shopBalance = balance;
                ClassMathClientState.bankedPhotoPasses = passes;
                ClassMathClientState.bankedCalmVouchers = vouchers;
                ClassMathClientState.shopNotice = "";
                client.setScreen(new ShopScreen());
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.SHOP_UPDATE, (client, handler, buffer, responseSender) -> {
            int balance = buffer.readVarInt();
            int passes = buffer.readVarInt();
            int vouchers = buffer.readVarInt();
            String notice = buffer.readString(160);
            client.execute(() -> {
                ClassMathClientState.shopBalance = balance;
                ClassMathClientState.bankedPhotoPasses = passes;
                ClassMathClientState.bankedCalmVouchers = vouchers;
                ClassMathClientState.shopNotice = notice;
                if (client.player != null) client.player.sendMessage(net.minecraft.text.Text.literal(notice), true);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.ROUND_RESULT, (client, handler, buffer, responseSender) -> {
            String title = buffer.readString(80);
            int count = Math.max(0, Math.min(8, buffer.readVarInt()));
            java.util.List<String> lines = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) lines.add(buffer.readString(160));
            client.execute(() -> client.setScreen(new RoundResultsScreen(title, lines)));
        });
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.PHONE_USES, (client, handler, buffer, responseSender) -> {
            int remaining = buffer.readVarInt();
            client.execute(() -> ClassMathClientState.phoneUsesRemaining = remaining);
        });
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.ROUND_STATUS, (client, handler, buffer, responseSender) -> {
            int suspicion = buffer.readVarInt();
            int seconds = buffer.readVarInt();
            int score = buffer.readVarInt();
            int target = buffer.readVarInt();
            client.execute(() -> {
                ClassMathClientState.suspicion = suspicion;
                ClassMathClientState.roundSeconds = seconds;
                ClassMathClientState.correctAnswers = score;
                ClassMathClientState.targetAnswers = target;
                ClassMathClientState.inRound = target > 0;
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
            if (ClassMathClientState.inRound) {
                int sw = client.getWindow().getScaledWidth();
                int sh = client.getWindow().getScaledHeight();
                int left = sw / 2 - 92, top = sh - 66;
                context.fill(left - 7, top - 17, left + 191, top + 20, 0xB91C211F);
                context.drawTextWithShadow(client.textRenderer, "ПОДОЗРИТЕЛЬНОСТЬ", left, top - 13, 0xFFE9DED0);
                context.fill(left, top, left + 180, top + 7, 0xFF3E4540);
                int fill = Math.max(0, Math.min(180, ClassMathClientState.suspicion * 180 / 100));
                int color = ClassMathClientState.suspicion >= 70 ? 0xFFE24B45 : 0xFFD6A84D;
                if (fill > 0) context.fill(left, top, left + fill, top + 7, color);
                int seconds = Math.max(0, ClassMathClientState.roundSeconds);
                String clock = String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
                context.drawTextWithShadow(client.textRenderer, ClassMathClientState.suspicion + "%", left, top + 9, 0xFFFFFFFF);
                context.drawTextWithShadow(client.textRenderer, ClassMathClientState.correctAnswers + "/" + ClassMathClientState.targetAnswers + " баллов", left + 54, top + 9, 0xFFE9DED0);
                context.drawTextWithShadow(client.textRenderer, clock, left + 145, top + 9, 0xFFFFFFFF);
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
                if (client.currentScreen instanceof ShopScreen || client.currentScreen instanceof RoundResultsScreen)
                    client.setScreen(null);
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
