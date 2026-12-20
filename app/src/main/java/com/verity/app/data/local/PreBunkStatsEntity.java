package com.verity.app.data.local;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "prebunk_stats")
public class PreBunkStatsEntity {
    @PrimaryKey
    public int id = 1;
    public int highScore = 0;
    public int totalPlayed = 0;
    public int totalCorrect = 0;
    public int bestStreak = 0;
    public int dailyStreak = 0;
    public long lastPlayedEpochDay = 0L;
}
