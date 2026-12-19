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
    private static final TrackedData<Integer> BEHAVIOR = DataTracker.registerData(
            ClassMathNpcEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> TEACHER_ALERT = DataTracker.registerData(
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
        dataTracker.startTracking(STYLE, 0);
        dataTracker.startTracking(BEHAVIOR, 0);
        dataTracker.startTracking(TEACHER_ALERT, false);
    }

    public void setTeacher(boolean teacher) { dataTracker.set(TEACHER, teacher); }
    public boolean isTeacher() { return dataTracker.get(TEACHER); }
    public void setStyle(int style) { dataTracker.set(STYLE, Math.floorMod(style, 6)); }
    public int getStyle() { return dataTracker.get(STYLE); }
    public void setBehavior(int behavior) { dataTracker.set(BEHAVIOR, Math.floorMod(behavior, 4)); }
    public int getBehavior() { return dataTracker.get(BEHAVIOR); }
    public void setTeacherAlert(boolean alert) { dataTracker.set(TEACHER_ALERT, alert); }
    public boolean isTeacherAlert() { return dataTracker.get(TEACHER_ALERT); }

    @Override public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("ClassMathTeacher", isTeacher());
        nbt.putInt("ClassMathStyle", getStyle());
        nbt.putInt("ClassMathBehavior", getBehavior());
        nbt.putBoolean("ClassMathTeacherAlert", isTeacherAlert());
    }

    @Override public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setTeacher(nbt.getBoolean("ClassMathTeacher"));
        setStyle(nbt.getInt("ClassMathStyle"));
        setBehavior(nbt.getInt("ClassMathBehavior"));
        setTeacherAlert(nbt.getBoolean("ClassMathTeacherAlert"));
    }
}
