package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "game_results")
public class GameEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public long playedAtMs;
    public long gameDurationMs;
    public int patternsHit;
    public int patternsMissed;
    public int levelReached;
    public int expectedColor = -1;
    public int pressedColor = -1;

    @NonNull
    public String gameType = GameTypes.SIMON;

    /** 1 = partida completada (4 niveles / 4 animales), 0 = detenida (3 fallos seguidos) */
    public int completed = 0;

    @NonNull
    public String source;

    public int userId;

    public boolean isSynced;

    /** Detalle extendido del firmware (secuencias, colores, animales). */
    @NonNull
    public String sessionDetail = "";

    public GameEntity(long gameDurationMs, int patternsHit, int patternsMissed, int levelReached, @NonNull String source) {
        this.playedAtMs = System.currentTimeMillis();
        this.gameDurationMs = gameDurationMs;
        this.patternsHit = patternsHit;
        this.patternsMissed = patternsMissed;
        this.levelReached = levelReached;
        this.source = source;
        this.isSynced = false;
        this.sessionDetail = "";
    }
}
