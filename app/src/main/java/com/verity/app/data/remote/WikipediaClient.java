package com.verity.app.data.remote;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.verity.app.domain.model.EvidenceItem;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WikipediaClient {

    private static final String USER_AGENT = "VerityFactCheckAndroid/1.0 (https://verity.app)";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();

    public List<EvidenceItem> fetchReferenceContext(String query) {
        List<EvidenceItem> results = new ArrayList<>();
        if (query == null || query.trim().isEmpty()) return results;
        try {
            String compact = buildKeywords(query);
            if (compact.isEmpty()) return results;
            String searchUrl = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch="
                    + URLEncoder.encode(compact, StandardCharsets.UTF_8.name())
                    + "&format=json&srlimit=2";

            Request searchReq = new Request.Builder()
                    .url(searchUrl)
                    .header("User-Agent", USER_AGENT)
                    .get()
                    .build();

            List<String> titles = new ArrayList<>();
            try (Response resp = client.newCall(searchReq).execute()) {
                if (!resp.isSuccessful() || resp.body() == null) return results;
                JsonObject root = JsonParser.parseString(resp.body().string()).getAsJsonObject();
                JsonObject queryObj = root.getAsJsonObject("query");
                if (queryObj != null && queryObj.has("search")) {
                    JsonArray arr = queryObj.getAsJsonArray("search");
                    for (JsonElement el : arr) {
                        JsonObject item = el.getAsJsonObject();
                        if (item.has("title")) {
                            titles.add(item.get("title").getAsString());
                        }
                    }
                }
            }

            for (String title : titles) {
                String encodedTitle = URLEncoder.encode(title.replace(" ", "_"), StandardCharsets.UTF_8.name())
                        .replace("+", "%20");
                String summaryUrl = "https://en.wikipedia.org/api/rest_v1/page/summary/" + encodedTitle;
                Request sumReq = new Request.Builder()
                        .url(summaryUrl)
                        .header("User-Agent", USER_AGENT)
                        .get()
                        .build();
                try (Response sumResp = client.newCall(sumReq).execute()) {
                    if (!sumResp.isSuccessful() || sumResp.body() == null) continue;
                    JsonObject sumObj = JsonParser.parseString(sumResp.body().string()).getAsJsonObject();
                    String extract = sumObj.has("extract") ? sumObj.get("extract").getAsString() : "";
                    String pageUrl = "https://en.wikipedia.org/wiki/" + encodedTitle;
                    if (sumObj.has("content_urls") && sumObj.get("content_urls").isJsonObject()) {
                        JsonObject desktop = sumObj.getAsJsonObject("content_urls").getAsJsonObject("desktop");
                        if (desktop != null && desktop.has("page")) {
                            pageUrl = desktop.get("page").getAsString();
                        }
                    }
                    if (!extract.isEmpty()) {
                        results.add(new EvidenceItem(
                                "Wikipedia Reference",
                                "en.wikipedia.org",
                                title,
                                extract,
                                pageUrl,
                                DomainCredibilityRegistry.TIER_HIGH,
                                ""
                        ));
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return results;
    }

    private String buildKeywords(String text) {
        String cleaned = text.replaceAll("https?://\\S+", " ")
                .replaceAll("[^a-zA-Z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        String[] words = cleaned.split(" ");
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String w : words) {
            if (w.length() >= 3) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(w);
                count++;
                if (count >= 7) break;
            }
        }
        return sb.toString();
    }
}
