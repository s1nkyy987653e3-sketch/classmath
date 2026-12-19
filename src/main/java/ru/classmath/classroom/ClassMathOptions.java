package ru.classmath.classroom;

/** Settings selected on the setup screen before opening the world-creation screen. */
public final class ClassMathOptions {
    public static boolean coop = false;
    public static int players = 2;
    public static int tasks = 20;
    public static int difficulty = 0;
    public static boolean startRequested = false;
    public static boolean autoCreateWorldRequested = false;
    public static boolean inWorldSession = false;
    public static final String[] DIFFICULTIES = {"Лёгкая", "Обычная", "Сложная", "Экспертная"};
    private ClassMathOptions() { }

    public static int requiredPoints() {
        int taskGoal = (Math.max(10, tasks) + 3) / 4;
        return Math.min(Math.max(10, tasks), Math.max(3, taskGoal + difficulty));
    }

    public static int roundMinutes() {
        return Math.min(20, 10 + Math.max(10, tasks) / 20 + difficulty * 2);
    }
}
