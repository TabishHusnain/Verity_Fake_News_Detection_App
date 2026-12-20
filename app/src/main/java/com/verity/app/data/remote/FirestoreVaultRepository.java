package com.verity.app.data.remote;

import android.content.Context;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.verity.app.data.local.PreBunkStatsDao;
import com.verity.app.data.local.PreBunkStatsEntity;
import com.verity.app.data.local.VerificationVaultDao;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.domain.model.CommunityConsensus;
import com.verity.app.domain.model.SyncState;
import com.verity.app.domain.model.VerdictType;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class FirestoreVaultRepository {

    public static boolean isFirebaseSignedIn(Context context) {
        try {
            if (FirebaseApp.getApps(context.getApplicationContext()).isEmpty()) {
                return false;
            }
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            return user != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean uploadVaultEntrySync(Context context, VerificationVaultEntity entity) {
        if (!isFirebaseSignedIn(context)) return false;
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) return false;
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            Map<String, Object> doc = new HashMap<>();
            doc.put("id", entity.id);
            doc.put("claimHash", entity.claimHash);
            doc.put("claimText", entity.claimText);
            doc.put("verdict", entity.verdict);
            doc.put("score", entity.score);
            doc.put("evidenceConfidence", entity.evidenceConfidence);
            doc.put("summary", entity.summary);
            doc.put("lensName", entity.lensName);
            doc.put("engineLabel", entity.engineLabel);
            doc.put("resultJson", entity.resultJson);
            doc.put("notes", entity.notes);
            doc.put("tagsCsv", entity.tagsCsv);
            doc.put("bookmarked", entity.bookmarked);
            doc.put("createdAtMillis", entity.createdAtMillis);
            doc.put("updatedAtMillis", entity.updatedAtMillis);

            Tasks.await(
                    db.collection("users")
                            .document(user.getUid())
                            .collection("verifications")
                            .document(entity.id)
                            .set(doc, SetOptions.merge()),
                    15,
                    TimeUnit.SECONDS
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean deleteVaultEntrySync(Context context, String entryId) {
        if (!isFirebaseSignedIn(context)) return false;
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) return false;
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            Tasks.await(
                    db.collection("users")
                            .document(user.getUid())
                            .collection("verifications")
                            .document(entryId)
                            .delete(),
                    15,
                    TimeUnit.SECONDS
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Two-way pull: downloads cloud vault records for the signed-in user into Room
     * without overwriting local items pending upload or deletion.
     */
    public boolean pullUserVaultFromFirestoreSync(Context context, VerificationVaultDao dao) {
        if (!isFirebaseSignedIn(context)) return false;
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) return false;
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            QuerySnapshot snap = Tasks.await(
                    db.collection("users")
                            .document(user.getUid())
                            .collection("verifications")
                            .get(),
                    15,
                    TimeUnit.SECONDS
            );

            for (DocumentSnapshot doc : snap.getDocuments()) {
                String id = doc.getString("id");
                if (id == null || id.isEmpty()) id = doc.getId();

                VerificationVaultEntity local = dao.getById(id);
                if (local != null && !SyncState.SYNCED.name().equals(local.syncState)) {
                    // Local edit/delete is newer and queued for push; skip overwrite.
                    continue;
                }

                long cloudUpdated = getLong(doc, "updatedAtMillis", 0L);
                if (local != null && local.updatedAtMillis >= cloudUpdated) {
                    continue;
                }

                VerificationVaultEntity merged = new VerificationVaultEntity();
                merged.id = id;
                merged.claimHash = getStr(doc, "claimHash", "");
                merged.claimText = getStr(doc, "claimText", "");
                merged.verdict = getStr(doc, "verdict", VerdictType.INSUFFICIENT_EVIDENCE.name());
                merged.score = (int) getLong(doc, "score", 50L);
                merged.evidenceConfidence = (int) getLong(doc, "evidenceConfidence", 0L);
                merged.summary = getStr(doc, "summary", "");
                merged.lensName = getStr(doc, "lensName", "GENERAL");
                merged.engineLabel = getStr(doc, "engineLabel", "Cloud Synced");
                merged.resultJson = getStr(doc, "resultJson", "");
                merged.notes = getStr(doc, "notes", "");
                merged.tagsCsv = getStr(doc, "tagsCsv", "");
                Boolean bm = doc.getBoolean("bookmarked");
                merged.bookmarked = bm != null && bm;
                merged.createdAtMillis = getLong(doc, "createdAtMillis", System.currentTimeMillis());
                merged.updatedAtMillis = cloudUpdated > 0L ? cloudUpdated : System.currentTimeMillis();
                merged.syncState = SyncState.SYNCED.name();

                dao.insertOrReplace(merged);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void syncPreBunkStatsSync(Context context, PreBunkStatsDao dao) {
        if (!isFirebaseSignedIn(context)) return;
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) return;
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            DocumentReference ref = db.collection("users")
                    .document(user.getUid())
                    .collection("meta")
                    .document("prebunk");

            PreBunkStatsEntity local = dao.getStatsSync();
            if (local == null) local = new PreBunkStatsEntity();

            DocumentSnapshot snap = Tasks.await(ref.get(), 12, TimeUnit.SECONDS);
            if (snap.exists()) {
                local.highScore = Math.max(local.highScore, (int) getLong(snap, "highScore", 0L));
                local.totalPlayed = Math.max(local.totalPlayed, (int) getLong(snap, "totalPlayed", 0L));
                local.totalCorrect = Math.max(local.totalCorrect, (int) getLong(snap, "totalCorrect", 0L));
                local.bestStreak = Math.max(local.bestStreak, (int) getLong(snap, "bestStreak", 0L));
                local.dailyStreak = Math.max(local.dailyStreak, (int) getLong(snap, "dailyStreak", 0L));
                local.lastPlayedEpochDay = Math.max(local.lastPlayedEpochDay, getLong(snap, "lastPlayedEpochDay", 0L));
                dao.upsert(local);
            }

            Map<String, Object> payload = new HashMap<>();
            payload.put("highScore", local.highScore);
            payload.put("totalPlayed", local.totalPlayed);
            payload.put("totalCorrect", local.totalCorrect);
            payload.put("bestStreak", local.bestStreak);
            payload.put("dailyStreak", local.dailyStreak);
            payload.put("lastPlayedEpochDay", local.lastPlayedEpochDay);
            Tasks.await(ref.set(payload, SetOptions.merge()), 12, TimeUnit.SECONDS);
        } catch (Exception ignored) {
        }
    }

    public void recordCommunityConsensusSync(Context context, String claimHash, VerdictType verdict) {
        if (!isFirebaseSignedIn(context) || claimHash == null || claimHash.isEmpty()) return;
        try {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            DocumentReference ref = db.collection("community_claims").document(claimHash);
            Map<String, Object> updates = new HashMap<>();
            updates.put("totalChecks", FieldValue.increment(1));
            if (verdict == VerdictType.VERIFIED) {
                updates.put("verifiedCount", FieldValue.increment(1));
            } else if (verdict == VerdictType.FABRICATED) {
                updates.put("falseCount", FieldValue.increment(1));
            } else {
                updates.put("misleadingCount", FieldValue.increment(1));
            }
            Tasks.await(ref.set(updates, SetOptions.merge()), 8, TimeUnit.SECONDS);
        } catch (Exception ignored) {
        }
    }

    public CommunityConsensus fetchCommunityConsensusSync(Context context, String claimHash) {
        CommunityConsensus consensus = new CommunityConsensus();
        if (!isFirebaseSignedIn(context) || claimHash == null || claimHash.isEmpty()) return consensus;
        try {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            DocumentSnapshot doc = Tasks.await(
                    db.collection("community_claims").document(claimHash).get(),
                    8,
                    TimeUnit.SECONDS
            );
            if (doc.exists()) {
                consensus.totalChecks = getLong(doc, "totalChecks", 0L);
                consensus.verifiedCount = getLong(doc, "verifiedCount", 0L);
                consensus.misleadingCount = getLong(doc, "misleadingCount", 0L);
                consensus.falseCount = getLong(doc, "falseCount", 0L);
            }
        } catch (Exception ignored) {
        }
        return consensus;
    }

    public void deleteAllUserCloudDataSync(Context context) {
        if (!isFirebaseSignedIn(context)) return;
        try {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) return;
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            QuerySnapshot snap = Tasks.await(
                    db.collection("users").document(user.getUid()).collection("verifications").get(),
                    15,
                    TimeUnit.SECONDS
            );
            for (DocumentSnapshot doc : snap.getDocuments()) {
                Tasks.await(doc.getReference().delete(), 10, TimeUnit.SECONDS);
            }
            Tasks.await(db.collection("users").document(user.getUid())
                    .collection("meta").document("prebunk").delete(), 10, TimeUnit.SECONDS);
            Tasks.await(db.collection("users").document(user.getUid()).delete(), 10, TimeUnit.SECONDS);
        } catch (Exception ignored) {
        }
    }

    private String getStr(DocumentSnapshot doc, String key, String def) {
        String v = doc.getString(key);
        return v != null ? v : def;
    }

    private long getLong(DocumentSnapshot doc, String key, long def) {
        Long v = doc.getLong(key);
        return v != null ? v : def;
    }
}
