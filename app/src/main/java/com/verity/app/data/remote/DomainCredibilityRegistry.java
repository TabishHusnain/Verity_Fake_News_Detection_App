package com.verity.app.data.remote;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.verity.app.data.local.SecurePrefsManager;
import com.verity.app.domain.model.VerificationLens;
import java.lang.reflect.Type;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class DomainCredibilityRegistry {

    private static final Map<String, String> CUSTOM_OVERRIDES = new ConcurrentHashMap<>();

    public static final String TIER_HIGH = "HIGH_CREDIBILITY";
    public static final String TIER_FACT_CHECK = "FACT_CHECKER";
    public static final String TIER_SATIRE = "SATIRE";
    public static final String TIER_LOW = "LOW_CREDIBILITY";
    public static final String TIER_NEUTRAL = "NEUTRAL";

    private static final Set<String> FACT_CHECK_DOMAINS = new HashSet<>(Arrays.asList(
            "factcheck.org", "snopes.com", "politifact.com", "fullfact.org", "altnews.in"
    ));

    private static final Set<String> HIGH_CREDIBILITY_DOMAINS = new HashSet<>(Arrays.asList(
            "who.int", "cdc.gov", "nih.gov", "reuters.com", "apnews.com", "bbc.com", "bbc.co.uk",
            "nature.com", "thelancet.com", "nejm.org", "europepmc.org", "pubmed.ncbi.nlm.nih.gov",
            "sec.gov", "investor.gov", "fec.gov", "usa.gov", "europa.eu", "en.wikipedia.org",
            "npr.org", "pbs.org", "aljazeera.com", "science.org", "bmj.com"
    ));

    private static final Set<String> SATIRE_DOMAINS = new HashSet<>(Arrays.asList(
            "theonion.com", "babylonbee.com", "clickhole.com", "waterfordwhispersnews.com",
            "thebeaverton.com", "duffelblog.com", "reductress.com", "borowitzreport.com"
    ));

    private static final Set<String> LOW_CREDIBILITY_DOMAINS = new HashSet<>(Arrays.asList(
            "naturalnews.com", "infowars.com", "beforeitsnews.com", "worldnewsdailyreport.com",
            "empirenews.net", "yournewswire.com", "newspunch.com"
    ));

    private DomainCredibilityRegistry() {}

    public static String extractHost(String urlOrDomain) {
        if (urlOrDomain == null || urlOrDomain.trim().isEmpty()) return "";
        String trimmed = urlOrDomain.trim().toLowerCase(Locale.US);
        try {
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "https://" + trimmed;
            }
            URI uri = new URI(trimmed);
            String host = uri.getHost();
            if (host == null) return "";
            if (host.startsWith("www.")) host = host.substring(4);
            return host;
        } catch (Exception e) {
            return "";
        }
    }

    public static void loadCustomRules(Context context) {
        try {
            String json = new SecurePrefsManager(context).getCustomDomainRulesJson();
            Type type = new TypeToken<Map<String, String>>() {}.getType();
            Map<String, String> parsed = new Gson().fromJson(json, type);
            CUSTOM_OVERRIDES.clear();
            if (parsed != null) CUSTOM_OVERRIDES.putAll(parsed);
        } catch (Exception ignored) {
        }
    }

    public static void addCustomRule(Context context, String domainOrUrl, String tier) {
        String host = extractHost(domainOrUrl);
        if (host.isEmpty()) return;
        CUSTOM_OVERRIDES.put(host, tier);
        persistCustomRules(context);
    }

    public static void clearCustomRules(Context context) {
        CUSTOM_OVERRIDES.clear();
        persistCustomRules(context);
    }

    public static Map<String, String> getCustomRulesSnapshot() {
        return Collections.unmodifiableMap(new HashMap<>(CUSTOM_OVERRIDES));
    }

    private static void persistCustomRules(Context context) {
        new SecurePrefsManager(context).setCustomDomainRulesJson(new Gson().toJson(CUSTOM_OVERRIDES));
    }

    public static String classifyDomain(String urlOrDomain) {
        String host = extractHost(urlOrDomain);
        if (host.isEmpty()) return TIER_NEUTRAL;

        for (Map.Entry<String, String> entry : CUSTOM_OVERRIDES.entrySet()) {
            String key = entry.getKey();
            if (host.equals(key) || host.endsWith("." + key)) {
                return entry.getValue();
            }
        }

        if (matchesDomainSet(host, SATIRE_DOMAINS)) return TIER_SATIRE;
        if (matchesDomainSet(host, LOW_CREDIBILITY_DOMAINS)) return TIER_LOW;
        if (matchesDomainSet(host, FACT_CHECK_DOMAINS)) return TIER_FACT_CHECK;
        if (matchesDomainSet(host, HIGH_CREDIBILITY_DOMAINS)
                || host.endsWith(".gov")
                || host.endsWith(".edu")
                || host.endsWith(".gov.uk")
                || host.endsWith(".ac.uk")) {
            return TIER_HIGH;
        }
        return TIER_NEUTRAL;
    }

    public static boolean isCredibleSource(String urlOrDomain) {
        String tier = classifyDomain(urlOrDomain);
        return TIER_HIGH.equals(tier) || TIER_FACT_CHECK.equals(tier);
    }

    public static boolean isAuthoritativeForLens(String urlOrDomain, VerificationLens lens) {
        String host = extractHost(urlOrDomain);
        if (host.isEmpty()) return false;
        if (lens == VerificationLens.HEALTH_MEDICAL) {
            return host.contains("who.int") || host.contains("cdc.gov") || host.contains("nih.gov")
                    || host.contains("europepmc.org") || host.contains("nature.com")
                    || host.contains("thelancet.com") || host.contains("nejm.org") || host.contains("bmj.com");
        }
        if (lens == VerificationLens.FINANCE_CRYPTO) {
            return host.endsWith(".gov") || host.contains("reuters.com") || host.contains("apnews.com")
                    || host.contains("sec.gov") || host.contains("investor.gov") || host.contains("europa.eu");
        }
        if (lens == VerificationLens.ELECTIONS_POLICY) {
            return host.endsWith(".gov") || host.contains("fec.gov") || host.contains("reuters.com")
                    || host.contains("apnews.com") || matchesDomainSet(host, FACT_CHECK_DOMAINS);
        }
        return isCredibleSource(host);
    }

    private static boolean matchesDomainSet(String host, Set<String> domains) {
        for (String d : domains) {
            if (host.equals(d) || host.endsWith("." + d)) {
                return true;
            }
        }
        return false;
    }
}
