package com.verity.app.data.local;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    entities = {
        CachedVerificationEntity.class,
        VerificationVaultEntity.class,
        RumorRadarEntity.class,
        PreBunkStatsEntity.class
    },
    version = 1,
    exportSchema = true
)
public abstract class VerityDatabase extends RoomDatabase {

    private static volatile VerityDatabase instance;

    public abstract CachedVerificationDao cachedVerificationDao();
    public abstract VerificationVaultDao verificationVaultDao();
    public abstract RumorRadarDao rumorRadarDao();
    public abstract PreBunkStatsDao preBunkStatsDao();

    public static VerityDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (VerityDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            VerityDatabase.class,
                            "verity_database.db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return instance;
    }
}
