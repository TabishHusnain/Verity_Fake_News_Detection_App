package com.verity.app.data.ai;

import android.content.Context;
import com.google.gson.Gson;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.local.CachedVerificationDao;
import com.verity.app.data.local.CachedVerificationEntity;
import com.verity.app.data.local.SecurePrefsManager;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.remote.DomainCredibilityRegistry;
import com.verity.app.data.remote.EuropePmcClient;
import com.verity.app.data.remote.FactCheckApiClient;
import com.verity.app.data.remote.FirestoreVaultRepository;
import com.verity.app.data.remote.WebExtractorClient;
import com.verity.app.data.remote.WikipediaClient;
import com.verity.app.data.worker.VaultSyncWorker;
import com.verity.app.domain.ai.EvidenceBundle;
import com.verity.app.domain.ai.VerificationEngine;
import com.verity.app.domain.model.EvidenceItem;
import com.verity.app.domain.model.SyncState;
import com.verity.app.domain.model.VerificationLens;
import com.verity.app.domain.model.VerificationRequest;
import com.verity.app.domain.model.VerificationResult;
import com.verity.app.service.NetworkMonitor;
import com.verity.app.util.HashUtils;
import com.verity.app.util.LanguageDetectorHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class VerificationCoordinator {

    private static final long CACHE_TTL_MS = 24L * 60L * 60L * 1000L;

    private final Gson gson = new Gson();
    private final FactCheckApiClient factCheckClient = new FactCheckApiClient();
    private final WikipediaClient wikipediaClient = new WikipediaClient();
    private final EuropePmcClient europePmcClient = new EuropePmcClient();
    private final WebExtractorClient webExtractorClient = new WebExtractorClient();

    public VerificationResult executeVerification(Context context, VerificationRequest request) throws Exception {
        Context appCtx = context.getApplicationContext();
        VerityDatabase db = VerityDatabase.getInstance(appCtx);
        CachedVerificationDao cacheDao = db.cachedVerificationDao();

        String cacheKey = HashUtils.claimCacheKey(request.getNormalizedInput(), request.getLens().name());

        // 1. Check 24-hour SHA-256 cache unless forceRefresh
        if (!request.isForceRefresh()) {
            long minTs = System.currentTimeMillis() - CACHE_TTL_MS;
            CachedVerificationEntity cached = cacheDao.getValidCache(cacheKey, minTs);
            if (cached != null && cached.resultJson != null && !cached.resultJson.isEmpty()) {
                VerificationResult cachedResult = gson.fromJson(cached.resultJson, VerificationResult.class);
                if (cachedResult != null) {
                    cachedResult.setFromCache(true);
                    return cachedResult;
                }
            }
        }

        // 2. Build EvidenceBundle (URL extraction + free keyless APIs)
        EvidenceBundle bundle = new EvidenceBundle();
        bundle.setImageForensics(request.getImageForensics());
        boolean online = NetworkMonitor.isOnline(appCtx);
        bundle.setOfflineMode(!online);

        String searchClaim = request.getRawInput();
        String urlCandidate = request.getSourceUrl();
        if ((urlCandidate == null || urlCandidate.isEmpty())
                && (searchClaim.startsWith("http://") || searchClaim.startsWith("https://"))) {
            urlCandidate = searchClaim.split("\\s+")[0];
        }

        List<EvidenceItem> evidenceItems = new ArrayList<>();
        if (online) {
            if (urlCandidate != null && !urlCandidate.isEmpty()) {
                WebExtractorClient.ExtractedWebContent web = webExtractorClient.extractUrl(urlCandidate);
                bundle.setSourceDomain(web.domain);
                bundle.setDomainCredibilityTier(DomainCredibilityRegistry.classifyDomain(web.domain));
                bundle.setExtractedPageTitle(web.title);
                bundle.setExtractedPageBody(web.bodySnippet);
                if (!web.title.isEmpty()) {
                    searchClaim = web.title;
                }
            }

            String factKey = new SecurePrefsManager(appCtx).getFactCheckApiKey();
            if (!factKey.isEmpty()) {
                evidenceItems.addAll(factCheckClient.searchClaims(searchClaim, factKey));
            }
            evidenceItems.addAll(wikipediaClient.fetchReferenceContext(searchClaim));
            if (request.getLens() == VerificationLens.HEALTH_MEDICAL) {
                evidenceItems.addAll(europePmcClient.searchBiomedicalLiterature(searchClaim));
            }
        }
        bundle.setEvidenceItems(evidenceItems);

        // 3. Run selected AI Engine
        VerificationEngine engine = VerificationEngineFactory.getActiveEngine(appCtx);
        VerificationResult result = engine.verify(appCtx, request, bundle);
        result.setClaimHash(cacheKey);
        result.setFromCache(false);

        String langCode = LanguageDetectorHelper.detectLanguageTagSync(request.getRawInput());
        if (!langCode.isEmpty() && !"en".equals(langCode)) {
            result.setDetectedLanguage(LanguageDetectorHelper.readableLanguageName(langCode));
        }

        if (online && FirestoreVaultRepository.isFirebaseSignedIn(appCtx)) {
            FirestoreVaultRepository fsRepo = new FirestoreVaultRepository();
            fsRepo.recordCommunityConsensusSync(appCtx, cacheKey, result.getVerdict());
            result.setCommunityConsensus(fsRepo.fetchCommunityConsensusSync(appCtx, cacheKey));
        }

        // 4. Persist to 24h SHA-256 Cache
        CachedVerificationEntity cacheEntity = new CachedVerificationEntity();
        cacheEntity.claimHash = cacheKey;
        cacheEntity.claimText = request.getRawInput();
        cacheEntity.lensName = request.getLens().name();
        cacheEntity.resultJson = gson.toJson(result);
        cacheEntity.cachedAtMillis = System.currentTimeMillis();
        cacheDao.insertOrReplace(cacheEntity);

        // 5. Auto-save to Verification Vault if enabled
        AppPrefsManager prefs = new AppPrefsManager(appCtx);
        prefs.incrementTotalScans();
        if (prefs.isAutoSaveEnabled()) {
            saveResultToVault(appCtx, result);
        }

        return result;
    }

    public void saveResultToVault(Context context, VerificationResult result) {
        VerityDatabase db = VerityDatabase.getInstance(context.getApplicationContext());
        VerificationVaultEntity entity = new VerificationVaultEntity();
        entity.id = UUID.randomUUID().toString();
        entity.claimHash = result.getClaimHash();
        entity.claimText = result.getClaimText();
        entity.verdict = result.getVerdict().name();
        entity.score = result.getScore();
        entity.evidenceConfidence = result.getEvidenceConfidence();
        entity.summary = result.getSummary();
        entity.lensName = result.getLensUsed().name();
        entity.engineLabel = result.getEngineLabel();
        entity.resultJson = gson.toJson(result);
        entity.notes = "";
        entity.tagsCsv = result.getLensUsed().getDisplayName();
        entity.bookmarked = false;
        entity.syncState = SyncState.PENDING_UPLOAD.name();
        long now = System.currentTimeMillis();
        entity.createdAtMillis = now;
        entity.updatedAtMillis = now;

        db.verificationVaultDao().insertOrReplace(entity);
        VaultSyncWorker.enqueueSync(context);
    }
}
