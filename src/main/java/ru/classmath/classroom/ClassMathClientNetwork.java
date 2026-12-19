package ru.classmath.classroom;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

/** Client-only outbound packets; kept separate so the common initializer stays dedicated-server safe. */
public final class ClassMathClientNetwork {
    private ClassMathClientNetwork() { }
    public static void sendAnswer(int question, int answer) {
        var buffer = PacketByteBufs.create();
        buffer.writeVarInt(question);
        buffer.writeVarInt(answer);
        ClientPlayNetworking.send(ClassMathNetwork.ANSWER, buffer);
    }
    public static void requestSnapshot(int question) {
        var buffer = PacketByteBufs.create();
        buffer.writeVarInt(question);
        ClientPlayNetworking.send(ClassMathNetwork.SNAPSHOT, buffer);
    }
    public static void buyShopOffer(int offer) {
        var buffer = PacketByteBufs.create();
        buffer.writeVarInt(offer);
        ClientPlayNetworking.send(ClassMathNetwork.SHOP_BUY, buffer);
    }
    public static void sendSurrender() {
        ClientPlayNetworking.send(ClassMathNetwork.SURRENDER, PacketByteBufs.empty());
    }
    public static void startSession() {
        var buffer = PacketByteBufs.create();
        buffer.writeVarInt(ClassMathOptions.tasks);
        buffer.writeVarInt(ClassMathOptions.difficulty);
        buffer.writeBoolean(ClassMathOptions.coop);
        buffer.writeVarInt(ClassMathOptions.players);
        ClientPlayNetworking.send(ClassMathNetwork.START_SESSION, buffer);
    }
}
