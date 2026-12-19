package ru.classmath.classroom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Deterministic server/client-shared multiple-choice questions for grade 9. */
public final class ClassMathProblem {
    public final String prompt;
    public final String[] answers;
    public final int correct;

    private ClassMathProblem(String prompt, String[] answers, int correct) {
        this.prompt = prompt;
        this.answers = answers;
        this.correct = correct;
    }

    public static ClassMathProblem create(long worldSeed, int index, int difficulty) {
        Random random = new Random(worldSeed ^ (0x9E3779B97F4A7C15L * (index + 1L)) ^ (difficulty * 0x632BE59BD9B4E019L));
        int typeCount = Math.min(9, 6 + difficulty);
        int type = Math.floorMod(index + difficulty, typeCount);
        String prompt;
        int result;
        if (type == 0) {
            int x = 2 + random.nextInt(13), a = 1 + random.nextInt(15), k = 2 + random.nextInt(5);
            prompt = "Решите уравнение: " + k + "x + " + a + " = " + (k * x + a);
            result = x;
        } else if (type == 1) {
            int a = 2 + random.nextInt(12);
            prompt = "Найдите сумму корней уравнения: t² − " + (3 * a) + "t + " + (2 * a * a) + " = 0";
            result = 3 * a;
        } else if (type == 2) {
            int a = 2 + random.nextInt(8), b = 2 + random.nextInt(8), factor = 2 + random.nextInt(8);
            prompt = "Найдите x из пропорции: " + a + "/" + b + " = x/" + (b * factor);
            result = a * factor;
        } else if (type == 3) {
            int percent = (1 + random.nextInt(4)) * 10;
            int amount = (2 + random.nextInt(10)) * 10;
            prompt = "Сколько составляет " + percent + "% от " + amount + "?";
            result = percent * amount / 100;
        } else if (type == 4) {
            int a = 3 + random.nextInt(12), b = 4 + random.nextInt(10);
            prompt = "Найдите площадь прямоугольника со сторонами " + a + " см и " + b + " см.";
            result = a * b;
        } else if (type == 5) {
            int x = 2 + random.nextInt(10), a = 1 + random.nextInt(8), b = 1 + random.nextInt(8);
            prompt = "Решите уравнение: " + a + "(x − " + x + ") = " + (a * b);
            result = x + b;
        } else if (type == 6) {
            int legA = 3 + random.nextInt(8), legB = 4 + random.nextInt(8);
            prompt = "Найдите квадрат гипотенузы прямоугольного треугольника с катетами " + legA + " и " + legB + ".";
            result = legA * legA + legB * legB;
        } else if (type == 7) {
            int a = 2 + random.nextInt(15), b = 2 + random.nextInt(15), c = 2 + random.nextInt(15);
            prompt = "Найдите сумму трёх чисел: " + a + ", " + b + " и " + c + ".";
            result = a + b + c;
        } else {
            int base = 2 + random.nextInt(6), exponent = 2 + random.nextInt(3);
            prompt = "Вычислите " + base + " в степени " + exponent + ".";
            result = (int) Math.pow(base, exponent);
        }
        int spread = 2 + difficulty * 2;
        List<Integer> values = new ArrayList<>();
        values.add(result);
        while (values.size() < 4) {
            int candidate = result + (random.nextBoolean() ? 1 : -1) * (1 + random.nextInt(spread * 3));
            if (candidate >= 0 && !values.contains(candidate)) values.add(candidate);
        }
        Collections.shuffle(values, random);
        String[] answers = new String[4];
        int correct = 0;
        for (int i = 0; i < 4; i++) {
            answers[i] = Integer.toString(values.get(i));
            if (values.get(i) == result) correct = i;
        }
        return new ClassMathProblem(prompt, answers, correct);
    }
}
