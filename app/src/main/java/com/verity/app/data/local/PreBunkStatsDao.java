package com.verity.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface PreBunkStatsDao {
    @Query("SELECT * FROM prebunk_stats WHERE id = 1 LIMIT 1")
    LiveData<PreBunkStatsEntity> observeStats();

    @Query("SELECT * FROM prebunk_stats WHERE id = 1 LIMIT 1")
    PreBunkStatsEntity getStatsSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(PreBunkStatsEntity stats);

    @Query("DELETE FROM prebunk_stats")
    void clearAll();
}
