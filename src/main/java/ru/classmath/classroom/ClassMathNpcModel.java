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
        if (entity.getPose() == EntityPose.SITTING) {
            rightLeg.pitch = -1.30F;
            leftLeg.pitch = -1.30F;
            rightLeg.pivotY = 11.5F;
            leftLeg.pivotY = 11.5F;
            rightLeg.pivotZ = -1.0F;
            leftLeg.pivotZ = -1.0F;
            rightArm.pitch = -0.72F;
            leftArm.pitch = -0.72F;
        }
    }
}
