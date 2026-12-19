package ru.classmath.classroom;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

/** Custom player-proportioned classroom character, instead of the vanilla villager model. */
public final class ClassMathNpcEntity extends PathAwareEntity {
    private static final TrackedData<Boolean> TEACHER = DataTracker.registerData(
            ClassMathNpcEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public ClassMathNpcEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 20.0);
    }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(TEACHER, false);
    }

    public void setTeacher(boolean teacher) { dataTracker.set(TEACHER, teacher); }
    public boolean isTeacher() { return dataTracker.get(TEACHER); }

    @Override protected void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("ClassMathTeacher", isTeacher());
    }

    @Override protected void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setTeacher(nbt.getBoolean("ClassMathTeacher"));
    }
}
