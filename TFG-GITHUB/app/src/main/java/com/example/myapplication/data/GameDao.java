package com.example.myapplication.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface GameDao {
    @Insert
    long insert(GameEntity game);

    @Update
    void update(GameEntity game);

    @Query("SELECT * FROM game_results ORDER BY playedAtMs DESC")
    List<GameEntity> getAllResults();

    @Query("SELECT * FROM game_results WHERE userId = :userId ORDER BY playedAtMs DESC")
    List<GameEntity> getResultsByUserId(int userId);

    @Query("SELECT * FROM game_results WHERE userId = :userId ORDER BY playedAtMs ASC")
    List<GameEntity> getResultsByUserIdAsc(int userId);

    @Query("SELECT * FROM game_results WHERE userId = :userId AND gameType = :gameType ORDER BY playedAtMs DESC")
    List<GameEntity> getResultsByUserIdAndType(int userId, String gameType);

    @Query("SELECT COUNT(*) FROM game_results WHERE userId = :userId")
    int getGameCountByUserId(int userId);

    @Query("SELECT COALESCE(SUM(patternsHit), 0) FROM game_results WHERE userId = :userId")
    int getTotalHitsByUserId(int userId);

    @Query("SELECT COALESCE(SUM(patternsMissed), 0) FROM game_results WHERE userId = :userId")
    int getTotalMissesByUserId(int userId);

    @Query("SELECT COUNT(*) FROM game_results WHERE userId = :userId AND gameType = :gameType")
    int getGameCountByUserIdAndType(int userId, String gameType);

    @Query("SELECT COALESCE(SUM(patternsHit), 0) FROM game_results WHERE userId = :userId AND gameType = :gameType")
    int getTotalHitsByUserIdAndType(int userId, String gameType);

    @Query("SELECT COALESCE(SUM(patternsMissed), 0) FROM game_results WHERE userId = :userId AND gameType = :gameType")
    int getTotalMissesByUserIdAndType(int userId, String gameType);

    @Query("SELECT u.id AS userId, u.username AS username, u.role AS role, u.age AS age, "
            + "COUNT(g.id) AS totalGames, "
            + "SUM(CASE WHEN g.gameType = 'simon' THEN 1 ELSE 0 END) AS simonGames, "
            + "SUM(CASE WHEN g.gameType = 'tarjetas' THEN 1 ELSE 0 END) AS tarjetasGames, "
            + "COALESCE(SUM(g.patternsHit), 0) AS totalHits, "
            + "COALESCE(SUM(g.patternsMissed), 0) AS totalMisses "
            + "FROM users u LEFT JOIN game_results g ON u.id = g.userId "
            + "GROUP BY u.id ORDER BY u.role DESC, u.username ASC")
    List<UserGameStats> getStatsForAllUsers();

    @Query("DELETE FROM game_results WHERE userId = :userId")
    void deleteByUserId(int userId);

    @Query("DELETE FROM game_results WHERE id = :gameId")
    void deleteById(int gameId);

    @Query("SELECT * FROM game_results WHERE id = :gameId LIMIT 1")
    GameEntity getById(int gameId);

    @Query("SELECT gameType, COALESCE(SUM(patternsHit), 0) AS hits, "
            + "COALESCE(SUM(patternsMissed), 0) AS misses "
            + "FROM game_results WHERE userId = :userId GROUP BY gameType")
    List<GameTypeStats> getGameTypeStatsByUserId(int userId);

    @Query("SELECT levelReached, COUNT(*) AS gameCount, "
            + "COALESCE(SUM(completed), 0) AS completedCount "
            + "FROM game_results WHERE userId = :userId AND gameType = 'simon' "
            + "AND levelReached BETWEEN 1 AND 4 GROUP BY levelReached ORDER BY levelReached ASC")
    List<LevelDistribution> getSimonLevelDistribution(int userId);

    @Query("SELECT levelReached, COUNT(*) AS gameCount, "
            + "COALESCE(SUM(completed), 0) AS completedCount "
            + "FROM game_results WHERE userId = :userId AND gameType = 'tarjetas' "
            + "GROUP BY levelReached ORDER BY levelReached ASC")
    List<LevelDistribution> getTarjetasLevelDistribution(int userId);

    @Query("SELECT * FROM game_results WHERE isSynced = 0 ORDER BY playedAtMs ASC")
    List<GameEntity> getPendingSync();

    @Query("UPDATE game_results SET isSynced = 1 WHERE id IN (:ids)")
    void markAsSynced(List<Integer> ids);
}
