package com.verity.app.data.remote;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Unshortens URLs hop-by-hop without auto-following, inspects HTTPS, punycode spoofing,
 * and common typosquatting patterns.
 */
public class LinkSecurityAnalyzer {

    public static class LinkReport {
        public String originalUrl = "";
        public String finalUrl = "";
        public List<String> redirectHops = new ArrayList<>();
        public List<String> securityFlags = new ArrayList<>();
        public String riskLabel = "Low Risk";
    }

    private static final List<String> MAJOR_BRANDS = Arrays.asList(
            "google", "paypal", "amazon", "microsoft", "apple", "facebook",
            "whatsapp", "instagram", "netflix", "reuters", "bbc", "binance"
    );

    private final OkHttpClient noRedirectClient = new OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build();

    public LinkReport inspectUrl(String url) {
        LinkReport report = new LinkReport();
        if (url == null || url.trim().isEmpty()) return report;
        String current = url.trim();
        report.originalUrl = current;
        report.redirectHops.add(current);

        for (int hop = 0; hop < 5; hop++) {
            try {
                Request req = new Request.Builder()
                        .url(current)
                        .header("User-Agent", "VerityLinkInspector/1.0")
                        .head()
                        .build();
                try (Response resp = noRedirectClient.newCall(req).execute()) {
                    int code = resp.code();
                    if (code >= 300 && code < 400) {
                        String loc = resp.header("Location");
                        if (loc == null || loc.trim().isEmpty()) break;
                        URI base = new URI(current);
                        String next = base.resolve(loc.trim()).toString();
                        report.redirectHops.add(next);
                        current = next;
                    } else {
                        break;
                    }
                }
            } catch (Exception e) {
                break;
            }
        }

        report.finalUrl = current;
        String finalHost = DomainCredibilityRegistry.extractHost(current);

        if (current.toLowerCase(Locale.US).startsWith("http://")) {
            report.securityFlags.add("Unencrypted HTTP connection (no TLS).");
        }
        if (finalHost.contains("xn--")) {
            report.securityFlags.add("Punycode/IDN domain detected (potential homograph spoofing).");
        }
        if (report.redirectHops.size() > 2) {
            report.securityFlags.add("Multi-hop redirect chain (" + (report.redirectHops.size() - 1) + " redirects) masking final destination.");
        }
        if (finalHost.endsWith(".xyz") || finalHost.endsWith(".top") || finalHost.endsWith(".click") || finalHost.endsWith(".tk")) {
            report.securityFlags.add("High-abuse top-level domain (" + finalHost + ").");
        }
        for (String brand : MAJOR_BRANDS) {
            if (finalHost.contains(brand) && !finalHost.equals(brand + ".com") && !finalHost.endsWith("." + brand + ".com")) {
                report.securityFlags.add("Possible brand impersonation / lookalike domain referencing \"" + brand + "\".");
                break;
            }
        }

        String tier = DomainCredibilityRegistry.classifyDomain(finalHost);
        if (DomainCredibilityRegistry.TIER_LOW.equals(tier)) {
            report.securityFlags.add("Domain is flagged in Verity's Low-Credibility Registry.");
        }

        if (report.securityFlags.size() >= 2) {
            report.riskLabel = "High Risk";
        } else if (report.securityFlags.size() == 1) {
            report.riskLabel = "Caution";
        } else {
            report.riskLabel = "Clean Link";
            report.securityFlags.add("HTTPS active, no redirect obfuscation or spoofing markers detected.");
        }
        return report;
    }
}
