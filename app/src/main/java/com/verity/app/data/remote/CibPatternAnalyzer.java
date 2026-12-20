package com.verity.app.data.remote;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.verity.app.domain.model.CibAnalysisResult;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class CibPatternAnalyzer {

    private static final String[] CHAIN_FORWARD_PATTERNS = new String[]{
            "share before deleted", "forward to 10", "forward to all", "send to everyone",
            "urgent alert", "breaking leak", "they don't want you to know",
            "doctors furious", "copied from a friend", "pass this on immediately",
            "act before midnight", "official notice share"
    };

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build();

    public CibAnalysisResult analyze(String input) {
        CibAnalysisResult result = new CibAnalysisResult();
        String safeInput = input != null ? input.trim() : "";
        result.setQueryText(safeInput);
        if (safeInput.isEmpty()) {
            result.setSummary("Enter a viral claim or URL to inspect amplification patterns.");
            return result;
        }

        List<String> signals = new ArrayList<>();
        List<String> chainMatches = new ArrayList<>();
        int score = 15;

        // 1. Fingerprint WhatsApp/Telegram chain-forward tropes & URL tracking markers
        String lower = safeInput.toLowerCase(Locale.US);
        for (String pattern : CHAIN_FORWARD_PATTERNS) {
            if (lower.contains(pattern)) {
                chainMatches.add(pattern);
            }
        }
        if (!chainMatches.isEmpty()) {
            score += Math.min(35, chainMatches.size() * 14);
            signals.add("Chain-forward urgency phrasing detected (" + String.join(", ", chainMatches) + ").");
        }

        int upperCount = 0;
        int letterCount = 0;
        int exclamations = 0;
        for (char c : safeInput.toCharArray()) {
            if (Character.isLetter(c)) {
                letterCount++;
                if (Character.isUpperCase(c)) upperCount++;
            } else if (c == '!') {
                exclamations++;
            }
        }
        if (letterCount > 12 && ((double) upperCount / letterCount) > 0.35) {
            score += 15;
            signals.add("High ALL-CAPS emphasis ratio typical of coordinated outrage bait.");
        }
        if (exclamations >= 3) {
            score += 10;
            signals.add("Repeated exclamation marks (" + exclamations + ") indicating emotional amplification.");
        }
        if (lower.contains("fbclid=") || lower.contains("utm_campaign=") || lower.contains("igshid=")) {
            score += 8;
            signals.add("Cross-platform campaign tracking parameters present in URL.");
        }

        // 2. Query GDELT Project DOC 2.0 API (free & keyless)
        String queryKeywords = buildSearchKeywords(safeInput);
        if (!queryKeywords.isEmpty()) {
            try {
                String gdeltUrl = "https://api.gdeltproject.org/api/v2/doc/doc?query="
                        + URLEncoder.encode(queryKeywords, StandardCharsets.UTF_8.name())
                        + "&mode=artlist&maxrecords=15&format=json";
                Request gdeltReq = new Request.Builder().url(gdeltUrl).get().build();
                try (Response resp = client.newCall(gdeltReq).execute()) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        String body = resp.body().string();
                        if (body.trim().startsWith("{")) {
                            JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
                            if (obj.has("articles") && obj.get("articles").isJsonArray()) {
                                JsonArray articles = obj.getAsJsonArray("articles");
                                Set<String> domains = new HashSet<>();
                                for (JsonElement el : articles) {
                                    JsonObject art = el.getAsJsonObject();
                                    if (art.has("domain")) domains.add(art.get("domain").getAsString());
                                }
                                result.setGdeltArticleCount(articles.size());
                                result.setGdeltUniqueDomains(domains.size());
                                if (articles.size() >= 10 && domains.size() <= 4) {
                                    score += 20;
                                    signals.add("GDELT burst anomaly: " + articles.size() + " articles concentrated in only " + domains.size() + " domains.");
                                } else if (articles.size() > 0) {
                                    signals.add("GDELT media footprint: " + articles.size() + " recent articles across " + domains.size() + " domains.");
                                }
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
                signals.add("GDELT live query unavailable (offline or timeout).");
            }

            // 3. Query Hacker News Algolia API (free & keyless)
            try {
                String hnUrl = "https://hn.algolia.com/api/v1/search?query="
                        + URLEncoder.encode(queryKeywords, StandardCharsets.UTF_8.name())
                        + "&hitsPerPage=10";
                Request hnReq = new Request.Builder().url(hnUrl).get().build();
                try (Response resp = client.newCall(hnReq).execute()) {
                    if (resp.isSuccessful() && resp.body() != null) {
                        JsonObject obj = JsonParser.parseString(resp.body().string()).getAsJsonObject();
                        int nbHits = obj.has("nbHits") ? obj.get("nbHits").getAsInt() : 0;
                        result.setHnHitCount(nbHits);
                        signals.add("Hacker News discussion index: " + nbHits + " matching threads.");
                    }
                }
            } catch (Exception ignored) {
            }
        }

        if (signals.isEmpty()) {
            signals.add("No automated chain-forward markers or sudden burst anomalies detected.");
        }

        score = Math.max(0, Math.min(100, score));
        result.setCoordinatedScore(score);
        result.setChainForwardMatches(chainMatches);
        result.setSignals(signals);

        if (score >= 65) {
            result.setSummary("High Coordinated Amplification Risk: strong chain-forward or burst patterns detected.");
        } else if (score >= 40) {
            result.setSummary("Moderate Amplification Signals: mixed organic discussion and sensationalist framing.");
        } else {
            result.setSummary("Low Coordinated Risk: narrative appears organic with minimal manipulation markers.");
        }
        return result;
    }

    private String buildSearchKeywords(String input) {
        String cleaned = input.replaceAll("https?://\\S+", " ")
                .replaceAll("[^a-zA-Z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        String[] parts = cleaned.split(" ");
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String p : parts) {
            if (p.length() >= 4) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(p);
                count++;
                if (count >= 4) break;
            }
        }
        return sb.toString();
    }
}
