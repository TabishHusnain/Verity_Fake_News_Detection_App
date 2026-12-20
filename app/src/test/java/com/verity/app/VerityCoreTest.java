package com.verity.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.verity.app.data.remote.DomainCredibilityRegistry;
import com.verity.app.domain.model.VerificationLens;
import com.verity.app.util.FallacyDetector;
import com.verity.app.util.HashUtils;
import org.junit.Test;

public class VerityCoreTest {

    @Test
    public void domainRegistryClassifiesExpectedTiers() {
        assertEquals(DomainCredibilityRegistry.TIER_HIGH,
                DomainCredibilityRegistry.classifyDomain("https://www.who.int/news-room"));
        assertEquals(DomainCredibilityRegistry.TIER_FACT_CHECK,
                DomainCredibilityRegistry.classifyDomain("https://www.factcheck.org/feed/"));
        assertEquals(DomainCredibilityRegistry.TIER_SATIRE,
                DomainCredibilityRegistry.classifyDomain("https://www.theonion.com/article"));
        assertTrue(DomainCredibilityRegistry.isAuthoritativeForLens("https://europepmc.org/article/1",
                VerificationLens.HEALTH_MEDICAL));
        assertFalse(DomainCredibilityRegistry.isCredibleSource("https://theonion.com/test"));
    }

    @Test
    public void sha256CacheKeyIsDeterministicAndLensScoped() {
        String k1 = HashUtils.claimCacheKey("Water boils at 100C", VerificationLens.GENERAL.name());
        String k2 = HashUtils.claimCacheKey("  water boils at 100c ", VerificationLens.GENERAL.name());
        String k3 = HashUtils.claimCacheKey("Water boils at 100C", VerificationLens.HEALTH_MEDICAL.name());
        assertEquals(k1, k2);
        assertFalse(k1.equals(k3));
        assertEquals(64, k1.length());
    }

    @Test
    public void fallacyDetectorFlagsUrgencyAndMiracleClaims() {
        assertFalse(FallacyDetector.analyze("URGENT: cures all illness 100% guaranteed tonight!").isEmpty());
        assertTrue(FallacyDetector.analyze("Central bank published quarterly report on Tuesday.").isEmpty());
    }
}
