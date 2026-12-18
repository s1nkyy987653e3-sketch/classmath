package ru.classmath.classroom;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.network.PacketByteBuf;

public final class ClassMathNetwork {
    public static final Identifier ANSWER = new Identifier(ClassMathMod.MOD_ID, "answer");
    public static final Identifier CONFIG = new Identifier(ClassMathMod.MOD_ID, "config");
    private ClassMathNetwork() { }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(ANSWER, (server, player, handler, buf, responseSender) -> {
            int question = buf.readVarInt();
            int answer = buf.readVarInt();
            server.execute(() -> ClassMathGame.submitAnswer(player, question, answer));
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

    public static void sendAnswer(int question, int answer) {
        PacketByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(question);
        buffer.writeVarInt(answer);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(ANSWER, buffer);
    }

    public static void surrender(ServerPlayerEntity player) {
        ClassMathGame.surrender(player);
    }
}
