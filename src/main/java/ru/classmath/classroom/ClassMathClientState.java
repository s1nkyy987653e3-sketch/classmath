package ru.classmath.classroom;

public final class ClassMathClientState {
    public static int currentQuestion;
    public static int tasks = ClassMathOptions.tasks;
    public static int difficulty = ClassMathOptions.difficulty;
    public static long worldSeed;
    public static int transitionTicks;
    public static String transitionText = "";
    public static boolean waiting;
    public static int waitingCount, waitingRequired;
    public static int suspicion, roundSeconds, correctAnswers, targetAnswers;
    public static int phoneUsesRemaining = 1;
    public static boolean phonePhotoAvailable;
    public static boolean inRound;
    public static int shopBalance, bankedPhotoPasses, bankedCalmVouchers;
    public static String shopNotice = "";
    public static final java.util.Map<Integer, Integer> selectedAnswers = new java.util.HashMap<>();
    private ClassMathClientState() { }
}
