package com.verity.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "cached_verifications")
public class CachedVerificationEntity {
    @PrimaryKey
    @NonNull
    public String claimHash = "";
    public String claimText = "";
    public String lensName = "";
    public String resultJson = "";
    public long cachedAtMillis = 0L;
}
