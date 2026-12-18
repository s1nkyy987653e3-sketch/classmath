package ru.classmath.classroom;

public final class ClassMathClientState {
    public static int currentQuestion;
    public static int tasks = ClassMathOptions.tasks;
    public static int difficulty = ClassMathOptions.difficulty;
    public static long worldSeed;
    public static int transitionTicks;
    public static String transitionText = "";
    private ClassMathClientState() { }
}
