package ru.classmath.classroom;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ClassMathEntities {
    public static final EntityType<ClassMathNpcEntity> CLASSROOM_NPC = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(ClassMathMod.MOD_ID, "classroom_npc"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, ClassMathNpcEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
                    .build());

    private ClassMathEntities() { }
}
