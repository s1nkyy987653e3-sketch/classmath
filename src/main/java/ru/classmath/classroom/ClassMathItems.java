package ru.classmath.classroom;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ClassMathItems {
    public static final Item PHONE = register("phone");
    public static final Item EXAM_SHEET = register("exam_sheet");
    public static final Item CRUMPLED_PAPER = register("crumpled_paper");

    private ClassMathItems() { }

    private static Item register(String id) {
        return Registry.register(Registries.ITEM, new Identifier(ClassMathMod.MOD_ID, id), new Item(new Item.Settings().maxCount(1)));
    }
}
