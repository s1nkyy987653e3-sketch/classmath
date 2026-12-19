package ru.classmath.classroom;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.EntityPose;

/** Explicit seated pose: NPCs are positioned on chairs, never stacked as passengers on armor stands. */
public final class ClassMathNpcModel extends PlayerEntityModel<ClassMathNpcEntity> {
    public ClassMathNpcModel(ModelPart root) { super(root, false); }

    @Override public void setAngles(ClassMathNpcEntity entity, float limbAngle, float limbDistance,
                                    float animationProgress, float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
        float idle = (float) Math.sin(animationProgress * 0.035F + entity.getId()) * 0.035F;
        head.yaw += idle;
        rightLeg.pivotY = 12.0F;
        leftLeg.pivotY = 12.0F;
        rightLeg.pivotZ = 0.0F;
        leftLeg.pivotZ = 0.0F;
        if (entity.isTeacher()) {
            float lecture = (float) Math.sin(animationProgress * 0.055F + entity.getId()) * 0.10F;
            if (entity.isTeacherAlert()) {
                rightArm.pitch = -1.18F + lecture * 0.35F;
                rightArm.yaw = -0.18F;
                leftArm.pitch = -0.72F;
                head.pitch = -0.08F;
                head.yaw += (float) Math.sin(animationProgress * 0.11F + entity.getId()) * 0.10F;
            } else {
                rightArm.pitch = -0.28F + lecture;
                leftArm.pitch = -0.18F - lecture * 0.45F;
                head.yaw += (float) Math.sin(animationProgress * 0.018F + entity.getId()) * 0.035F;
            }
            return;
        }
        if (entity.getPose() == EntityPose.SITTING) {
            rightLeg.pitch = -1.30F;
            leftLeg.pitch = -1.30F;
            rightLeg.pivotY = 11.5F;
            leftLeg.pivotY = 11.5F;
            rightLeg.pivotZ = -1.0F;
            leftLeg.pivotZ = -1.0F;
            rightArm.pitch = -0.72F;
            leftArm.pitch = -0.72F;
            switch (entity.getBehavior()) {
                case 0 -> { // Writing in a notebook
                    head.pitch += 0.18F;
                    rightArm.pitch = -1.68F + (float) Math.sin(animationProgress * 0.42F + entity.getId()) * 0.055F;
                    rightArm.roll = -0.18F;
                    leftArm.pitch = -1.35F;
                }
                case 1 -> { // Looking toward the board
                    head.pitch -= 0.05F;
                    rightArm.pitch = -1.05F;
                    leftArm.pitch = -1.05F;
                }
                case 2 -> { // Trying to peek at a neighbour's work
                    head.yaw += 0.35F + (float) Math.sin(animationProgress * 0.045F + entity.getId()) * 0.16F;
                    head.pitch += 0.08F;
                    rightArm.pitch = -1.28F;
                    leftArm.pitch = -1.28F;
                }
                default -> { // Reading the paper on the desk
                    head.pitch += 0.28F;
                    rightArm.pitch = -1.42F;
                    leftArm.pitch = -1.42F;
                }
            }
        }
    }
}
