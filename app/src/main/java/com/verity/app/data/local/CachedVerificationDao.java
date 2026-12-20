package com.verity.app.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
public interface CachedVerificationDao {
    @Query("SELECT * FROM cached_verifications WHERE claimHash = :claimHash AND cachedAtMillis >= :minTimestamp LIMIT 1")
    CachedVerificationEntity getValidCache(String claimHash, long minTimestamp);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrReplace(CachedVerificationEntity entity);

    @Query("DELETE FROM cached_verifications WHERE cachedAtMillis < :cutoffMillis")
    void deleteExpired(long cutoffMillis);

    @Query("DELETE FROM cached_verifications")
    void clearAll();
}
