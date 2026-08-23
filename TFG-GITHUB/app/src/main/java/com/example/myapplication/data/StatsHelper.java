package com.example.myapplication.data;

import java.util.List;

public final class StatsHelper {

    public enum Trend {
        IMPROVING,
        DECLINING,
        STABLE,
        INSUFFICIENT
    }

    private StatsHelper() {
    }

    public static float accuracyPercent(int hits, int misses) {
        int total = hits + misses;
        if (total <= 0) {
            return 0f;
        }
        return (hits * 100f) / total;
    }

    public static float accuracyPercent(List<GameEntity> games) {
        int hits = 0;
        int misses = 0;
        for (GameEntity game : games) {
            hits += game.patternsHit;
            misses += game.patternsMissed;
        }
        return accuracyPercent(hits, misses);
    }

    /**
     * Compara la precisión de la primera mitad de partidas (más antiguas)
     * con la segunda mitad (más recientes). Requiere al menos 4 partidas
     * ordenadas de más antigua a más reciente.
     */
    public static Trend computeTrend(List<GameEntity> gamesOldestFirst) {
        if (gamesOldestFirst == null || gamesOldestFirst.size() < 4) {
            return Trend.INSUFFICIENT;
        }

        int mid = gamesOldestFirst.size() / 2;
        List<GameEntity> older = gamesOldestFirst.subList(0, mid);
        List<GameEntity> newer = gamesOldestFirst.subList(mid, gamesOldestFirst.size());

        float olderAccuracy = accuracyPercent(older);
        float newerAccuracy = accuracyPercent(newer);
        float delta = newerAccuracy - olderAccuracy;

        if (delta >= 5f) {
            return Trend.IMPROVING;
        }
        if (delta <= -5f) {
            return Trend.DECLINING;
        }
        return Trend.STABLE;
    }
}
