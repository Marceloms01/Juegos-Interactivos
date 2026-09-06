package com.example.myapplication.data;

import java.util.ArrayList;
import java.util.List;

/** Detalle de un nivel concreto dentro de una partida de Simón. */
public class SimonLevelRecord {
    public int level;
    public final List<Integer> sequence = new ArrayList<>();
    public int attempts;
    public int failExpected = -1;
    public int failPressed = -1;
    public boolean completed;
}
