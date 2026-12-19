package ru.classmath.classroom;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ClassMathEntities {
    public static final EntityType<ClassMathNpcEntity> CLASSROOM_NPC = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(ClassMathMod.MOD_ID, "classroom_npc"),
            EntityType.Builder.create(ClassMathNpcEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6f, 1.8f)
                    .build("classmath:classroom_npc"));

    private ClassMathEntities() { }
}
