package com.verity.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "verification_vault")
public class VerificationVaultEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    public String claimHash = "";
    public String claimText = "";
    public String verdict = "INSUFFICIENT_EVIDENCE";
    public int score = 50;
    public int evidenceConfidence = 0;
    public String summary = "";
    public String lensName = "GENERAL";
    public String engineLabel = "";
    public String resultJson = "";
    public String notes = "";
    public String tagsCsv = "";
    public boolean bookmarked = false;
    public String syncState = "PENDING_UPLOAD";
    public long createdAtMillis = 0L;
    public long updatedAtMillis = 0L;
}
