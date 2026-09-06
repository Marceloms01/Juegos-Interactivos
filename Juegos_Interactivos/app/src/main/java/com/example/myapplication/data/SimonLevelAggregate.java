package com.example.myapplication.data;

import java.util.ArrayList;
import java.util.List;

/** Resumen acumulado de un nivel a lo largo de varias partidas. */
public class SimonLevelAggregate {
    public int level;
    public int totalAttempts;
    public int gamesReached;
    public int completedSessions;
    public final int[] failByColor = new int[5];
    public final List<Integer> exampleSequence = new ArrayList<>();
}
