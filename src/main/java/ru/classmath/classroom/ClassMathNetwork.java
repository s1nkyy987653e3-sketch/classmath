package ru.classmath.classroom;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.network.PacketByteBuf;

public final class ClassMathNetwork {
    public static final Identifier ANSWER = new Identifier(ClassMathMod.MOD_ID, "answer");
    public static final Identifier CONFIG = new Identifier(ClassMathMod.MOD_ID, "config");
    public static final Identifier TRANSITION = new Identifier(ClassMathMod.MOD_ID, "transition");
    public static final Identifier SURRENDER = new Identifier(ClassMathMod.MOD_ID, "surrender");
    public static final Identifier WAITING = new Identifier(ClassMathMod.MOD_ID, "waiting");
    public static final Identifier START_SESSION = new Identifier(ClassMathMod.MOD_ID, "start_session");
    public static final Identifier ROUND_STATUS = new Identifier(ClassMathMod.MOD_ID, "round_status");
    public static final Identifier PHONE_USES = new Identifier(ClassMathMod.MOD_ID, "phone_uses");
    private ClassMathNetwork() { }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(ANSWER, (server, player, handler, buf, responseSender) -> {
            int question = buf.readVarInt();
            int answer = buf.readVarInt();
            server.execute(() -> ClassMathGame.submitAnswer(player, question, answer));
        });
        ServerPlayNetworking.registerGlobalReceiver(SURRENDER, (server, player, handler, buf, responseSender) ->
                server.execute(() -> ClassMathGame.surrenderToLobby(player)));
        ServerPlayNetworking.registerGlobalReceiver(START_SESSION, (server, player, handler, buf, responseSender) -> {
            int tasks = buf.readVarInt();
            int difficulty = buf.readVarInt();
            boolean coop = buf.readBoolean();
            int players = buf.readVarInt();
            server.execute(() -> {
                if (ClassMathOptions.inWorldSession) return;
                ClassMathOptions.tasks = Math.max(10, Math.min(100, tasks));
                ClassMathOptions.difficulty = Math.max(0, Math.min(ClassMathOptions.DIFFICULTIES.length - 1, difficulty));
                ClassMathOptions.coop = coop;
                ClassMathOptions.players = Math.max(2, Math.min(4, players));
                ClassMathOptions.startRequested = true;
                ClassMathMap.enter(server.getOverworld(), player);
            });
        });
    }

    public static void sendOptions(ServerPlayerEntity player) {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(ClassMathOptions.tasks);
        buffer.writeVarInt(ClassMathOptions.difficulty);
        buffer.writeBoolean(ClassMathOptions.coop);
        buffer.writeVarInt(ClassMathOptions.players);
        buffer.writeLong(ClassMathGame.worldSeed());
        ServerPlayNetworking.send(player, CONFIG, buffer);
    }

    public static void sendWaiting(ServerPlayerEntity player, int joined, int required) {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(joined);
        buffer.writeVarInt(required);
        ServerPlayNetworking.send(player, WAITING, buffer);
    }

    public static void sendPhoneUses(ServerPlayerEntity player, int remaining) {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(Math.max(0, remaining));
        ServerPlayNetworking.send(player, PHONE_USES, buffer);
    }

    public static void sendRoundStatus(ServerPlayerEntity player, int suspicion, int seconds, int score, int target) {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(suspicion);
        buffer.writeVarInt(seconds);
        buffer.writeVarInt(score);
        buffer.writeVarInt(target);
        ServerPlayNetworking.send(player, ROUND_STATUS, buffer);
    }

    public static void sendTransition(ServerPlayerEntity player, String message) {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeString(message, 80);
        ServerPlayNetworking.send(player, TRANSITION, buffer);
    }

    public static void surrender(ServerPlayerEntity player) {
        ClassMathGame.surrender(player);
    }
}
