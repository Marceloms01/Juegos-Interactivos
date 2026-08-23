package com.example.myapplication.data;

import java.util.ArrayList;
import java.util.List;

public class AdminUserDetail {

    public UserGameStats summary;
    public float accuracyPercent;
    public StatsHelper.Trend trend = StatsHelper.Trend.INSUFFICIENT;
    public final List<GameTypeStats> gameTypeStats = new ArrayList<>();
    public final List<LevelDistribution> simonLevels = new ArrayList<>();
    public final List<LevelDistribution> tarjetasLevels = new ArrayList<>();
    public final List<SimonLevelAggregate> simonLevelAggregates = new ArrayList<>();
    public final int[] tarjetasAnimalHits = new int[5];
    public final int[] tarjetasAnimalMisses = new int[5];
}
