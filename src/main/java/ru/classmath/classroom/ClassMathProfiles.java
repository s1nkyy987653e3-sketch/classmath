package ru.classmath.classroom;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.world.PersistentState;

/** World-saved player wallet and unspent lobby upgrades. */
public final class ClassMathProfiles extends PersistentState {
    public ClassMathProfiles() { super(); }

    final Map<UUID, Integer> coins = new HashMap<>();
    final Map<UUID, Integer> photoPasses = new HashMap<>();
    final Map<UUID, Integer> calmVouchers = new HashMap<>();

    public static ClassMathProfiles read(NbtCompound nbt) {
        ClassMathProfiles data = new ClassMathProfiles();
        readValues(nbt, "Coins", data.coins);
        readValues(nbt, "PhotoPasses", data.photoPasses);
        readValues(nbt, "CalmVouchers", data.calmVouchers);
        return data;
    }

    private static void readValues(NbtCompound root, String key, Map<UUID, Integer> output) {
        NbtList list = root.getList(key, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound row = list.getCompound(i);
            if (row.containsUuid("Id")) output.put(row.getUuid("Id"), Math.max(0, row.getInt("Value")));
        }
    }

    private static void writeValues(NbtCompound root, String key, Map<UUID, Integer> values) {
        NbtList list = new NbtList();
        values.forEach((id, value) -> {
            NbtCompound row = new NbtCompound();
            row.putUuid("Id", id);
            row.putInt("Value", value);
            list.add(row);
        });
        root.put(key, list);
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        writeValues(nbt, "Coins", coins);
        writeValues(nbt, "PhotoPasses", photoPasses);
        writeValues(nbt, "CalmVouchers", calmVouchers);
        return nbt;
    }
}
