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
    private ClassMathNetwork() { }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(ANSWER, (server, player, handler, buf, responseSender) -> {
            int question = buf.readVarInt();
            int answer = buf.readVarInt();
            server.execute(() -> ClassMathGame.submitAnswer(player, question, answer));
        });
        ServerPlayNetworking.registerGlobalReceiver(SURRENDER, (server, player, handler, buf, responseSender) ->
                server.execute(() -> ClassMathGame.surrenderToLobby(player)));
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

    public static void sendTransition(ServerPlayerEntity player, String message) {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeString(message, 80);
        ServerPlayNetworking.send(player, TRANSITION, buffer);
    }

    public static void surrender(ServerPlayerEntity player) {
        ClassMathGame.surrender(player);
    }
}
