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
            ClassMathClientState.selectedAnswers.clear();
            ClassMathClientState.worldSeed = 0L;
            ClassMathClientState.inRound = false;
            ClassMathClientState.phoneUsesRemaining = 1;
            ClassMathClientState.phonePhotoAvailable = false;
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
        ClientPlayNetworking.registerGlobalReceiver(ClassMathNetwork.SNAPSHOT_DATA, (client, handler, buffer, responseSender) -> {
            int question = buffer.readVarInt();
            client.execute(() -> {
                ClassMathClientState.phonePhotoAvailable = true;
                client.setScreen(new PhoneScreen(ClassMathClientState.worldSeed,
                        ClassMathClientState.difficulty, ClassMathClientState.tasks, question, client.currentScreen));
            });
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
            int sw = client.getWindow().getScaledWidth();
            int sh = client.getWindow().getScaledHeight();
            if (ClassMathClientState.waiting && client.world != null) {
                context.fill(0, 0, sw, sh, 0x7809120F);
                int cardW = Math.min(340, sw - 28), cardX = (sw - cardW) / 2, cardY = sh / 2 - 58;
                context.fill(cardX + 3, cardY + 4, cardX + cardW + 3, cardY + 116, 0x55000000);
                context.fill(cardX, cardY, cardX + cardW, cardY + 112, 0xF0192420);
                context.fill(cardX, cardY, cardX + cardW, cardY + 3, 0xFF94B78C);
                context.drawCenteredTextWithShadow(client.textRenderer, "КЛАССНАЯ РАБОТА • 9 «Б»", sw / 2, cardY + 18, 0xFFBED5B7);
                context.drawCenteredTextWithShadow(client.textRenderer, "Ожидаем игроков", sw / 2, cardY + 37, 0xFFF0E9D5);
                context.drawCenteredTextWithShadow(client.textRenderer,
                        ClassMathClientState.waitingCount + " / " + ClassMathClientState.waitingRequired,
                        sw / 2, cardY + 59, 0xFFFFD66B);
                int barW = cardW - 44, barX = sw / 2 - barW / 2;
                context.fill(barX, cardY + 82, barX + barW, cardY + 89, 0xFF34423A);
                int progress = ClassMathClientState.waitingRequired <= 0 ? 0
                        : barW * ClassMathClientState.waitingCount / ClassMathClientState.waitingRequired;
                if (progress > 0) context.fill(barX, cardY + 82, barX + progress, cardY + 89, 0xFF91B98A);
                context.drawCenteredTextWithShadow(client.textRenderer, "Раунд начнётся автоматически", sw / 2, cardY + 96, 0xFFB5C0B2);
                return;
            }
            if (ClassMathClientState.inRound) {
                int cardW = Math.min(252, sw - 20), left = (sw - cardW) / 2, top = sh - 75;
                context.fill(left + 3, top + 3, left + cardW + 3, top + 57, 0x55000000);
                context.fill(left, top, left + cardW, top + 54, 0xE9111917);
                context.fill(left, top, left + cardW, top + 2, 0xFF91B98A);
                context.drawTextWithShadow(client.textRenderer, "ПОДОЗРИТЕЛЬНОСТЬ", left + 10, top + 8, 0xFFC7D5C0);
                int percent = Math.max(0, Math.min(100, ClassMathClientState.suspicion));
                int barX = left + 10, barY = top + 23, barW = cardW - 20;
                context.fill(barX, barY, barX + barW, barY + 8, 0xFF303A35);
                int fill = barW * percent / 100;
                int color = percent >= 70 ? 0xFFE24B45 : percent >= 40 ? 0xFFE3B34D : 0xFF80B87B;
                if (fill > 0) context.fill(barX, barY, barX + fill, barY + 8, color);
                for (int i = 1; i < 10; i++) context.fill(barX + barW * i / 10, barY, barX + barW * i / 10 + 1, barY + 8, 0x554D5A50);
                int seconds = Math.max(0, ClassMathClientState.roundSeconds);
                String clock = String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
                context.drawTextWithShadow(client.textRenderer, percent + "%", left + 10, top + 37, 0xFFFFFFFF);
                context.drawCenteredTextWithShadow(client.textRenderer,
                        ClassMathClientState.correctAnswers + " / " + ClassMathClientState.targetAnswers + " баллов",
                        sw / 2, top + 39, 0xFFE9DED0);
                context.drawTextWithShadow(client.textRenderer, clock, left + cardW - 43, top + 37, 0xFFFFD66B);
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
                ClassMathClientState.selectedAnswers.clear();
                ClassMathClientState.phonePhotoAvailable = false;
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
                if (ClassMathClientState.phoneUsesRemaining <= 0) {
                    player.sendMessage(net.minecraft.text.Text.literal("§cНа телефоне закончились снимки."), true);
                    return TypedActionResult.success(stack, true);
                }
                ClassMathClientState.phonePhotoAvailable = true;
                MinecraftClient.getInstance().setScreen(new PhoneScreen(ClassMathClientState.worldSeed, ClassMathClientState.difficulty,
                        ClassMathClientState.tasks));
                return TypedActionResult.success(stack, true);
            }
            return TypedActionResult.pass(stack);
        });
    }
}
