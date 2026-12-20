package com.verity.app.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface VerificationVaultDao {
    @Query("SELECT * FROM verification_vault WHERE syncState != 'PENDING_DELETE' ORDER BY updatedAtMillis DESC")
    LiveData<List<VerificationVaultEntity>> observeVisibleVault();

    @Query("SELECT * FROM verification_vault WHERE syncState != 'PENDING_DELETE' ORDER BY updatedAtMillis DESC")
    List<VerificationVaultEntity> getAllVisibleSync();

    @Query("SELECT * FROM verification_vault WHERE syncState != 'SYNCED'")
    List<VerificationVaultEntity> getPendingSync();

    @Query("SELECT * FROM verification_vault WHERE id = :id LIMIT 1")
    VerificationVaultEntity getById(String id);

    @Query("SELECT COUNT(*) FROM verification_vault WHERE syncState != 'PENDING_DELETE'")
    LiveData<Integer> observeCount();

    @Query("SELECT COUNT(*) FROM verification_vault WHERE syncState != 'PENDING_DELETE'")
    int getVisibleCountSync();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrReplace(VerificationVaultEntity entity);

    @Update
    void update(VerificationVaultEntity entity);

    @Query("DELETE FROM verification_vault WHERE id = :id")
    void deleteById(String id);

    @Query("DELETE FROM verification_vault")
    void clearAll();
}
