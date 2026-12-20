package com.verity.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "rumor_radar")
public class RumorRadarEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    public String title = "";
    public String summary = "";
    public String source = "";
    public String url = "";
    public String category = "General";
    public String publishedAt = "";
    public long fetchedAtMillis = 0L;
}
