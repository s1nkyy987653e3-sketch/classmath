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
    private static final TrackedData<Integer> STYLE = DataTracker.registerData(
            ClassMathNpcEntity.class, TrackedDataHandlerRegistry.INTEGER);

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
        dataTracker.startTracking(STYLE, 0);
    }

    public void setTeacher(boolean teacher) { dataTracker.set(TEACHER, teacher); }
    public boolean isTeacher() { return dataTracker.get(TEACHER); }
    public void setStyle(int style) { dataTracker.set(STYLE, Math.floorMod(style, 3)); }
    public int getStyle() { return dataTracker.get(STYLE); }

    @Override public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("ClassMathTeacher", isTeacher());
        nbt.putInt("ClassMathStyle", getStyle());
    }

    @Override public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setTeacher(nbt.getBoolean("ClassMathTeacher"));
        setStyle(nbt.getInt("ClassMathStyle"));
    }
}
