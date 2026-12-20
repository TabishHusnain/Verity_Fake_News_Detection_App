package com.verity.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface RumorRadarDao {
    @Query("SELECT * FROM rumor_radar ORDER BY fetchedAtMillis DESC")
    LiveData<List<RumorRadarEntity>> observeAll();

    @Query("SELECT * FROM rumor_radar ORDER BY fetchedAtMillis DESC")
    List<RumorRadarEntity> getAllSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<RumorRadarEntity> items);

    @Query("DELETE FROM rumor_radar")
    void clearAll();
}
