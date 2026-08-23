package com.example.myapplication.data;

public final class GameTypes {
    public static final String SIMON = "simon";
    public static final String TARJETAS = "tarjetas";

    private GameTypes() {
    }

    public static String displayName(String gameType) {
        if (TARJETAS.equals(gameType)) {
            return "Juego Tarjetas";
        }
        return "Juego Simón Dice";
    }
}
