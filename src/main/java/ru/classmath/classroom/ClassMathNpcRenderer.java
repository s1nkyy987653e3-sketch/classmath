package ru.classmath.classroom;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

/** Uses a human player silhouette and role-specific hand-painted skins for the classroom cast. */
public final class ClassMathNpcRenderer extends MobEntityRenderer<ClassMathNpcEntity, ClassMathNpcModel> {
    private static final Identifier[] STUDENTS = {
            new Identifier(ClassMathMod.MOD_ID, "textures/entity/student_1.png"),
            new Identifier(ClassMathMod.MOD_ID, "textures/entity/student_2.png"),
            new Identifier(ClassMathMod.MOD_ID, "textures/entity/student_3.png"),
            new Identifier(ClassMathMod.MOD_ID, "textures/entity/student_4.png"),
            new Identifier(ClassMathMod.MOD_ID, "textures/entity/student_5.png"),
            new Identifier(ClassMathMod.MOD_ID, "textures/entity/student_6.png")
    };
    private static final Identifier TEACHER = new Identifier(ClassMathMod.MOD_ID, "textures/entity/teacher.png");

    public ClassMathNpcRenderer(EntityRendererFactory.Context context) {
        super(context, new ClassMathNpcModel(context.getPart(EntityModelLayers.PLAYER)), 0.35f);
    }

    @Override public Identifier getTexture(ClassMathNpcEntity entity) {
        return entity.isTeacher() ? TEACHER : STUDENTS[Math.floorMod(entity.getStyle(), STUDENTS.length)];
    }
}
