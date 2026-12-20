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

public class FactCheckApiClient {

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();

    public List<EvidenceItem> searchClaims(String query, String apiKey) {
        List<EvidenceItem> results = new ArrayList<>();
        if (query == null || query.trim().isEmpty() || apiKey == null || apiKey.trim().isEmpty()) {
            return results;
        }
        try {
            String trimmed = query.length() > 160 ? query.substring(0, 160) : query;
            String encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name());
            String url = "https://factchecktools.googleapis.com/v1alpha1/claims:search?query="
                    + encoded + "&languageCode=en&pageSize=4&key=" + URLEncoder.encode(apiKey.trim(), StandardCharsets.UTF_8.name());

            Request request = new Request.Builder().url(url).get().build();
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    return results;
                }
                String body = response.body().string();
                JsonObject root = JsonParser.parseString(body).getAsJsonObject();
                if (!root.has("claims") || !root.get("claims").isJsonArray()) {
                    return results;
                }
                JsonArray claims = root.getAsJsonArray("claims");
                for (JsonElement el : claims) {
                    JsonObject claimObj = el.getAsJsonObject();
                    String claimText = claimObj.has("text") ? claimObj.get("text").getAsString() : "";
                    if (!claimObj.has("claimReview") || !claimObj.get("claimReview").isJsonArray()) continue;
                    JsonArray reviews = claimObj.getAsJsonArray("claimReview");
                    if (reviews.size() == 0) continue;
                    JsonObject rev = reviews.get(0).getAsJsonObject();

                    String publisher = "Fact Checker";
                    if (rev.has("publisher") && rev.get("publisher").isJsonObject()) {
                        JsonObject pub = rev.getAsJsonObject("publisher");
                        if (pub.has("name")) publisher = pub.get("name").getAsString();
                    }
                    String rating = rev.has("textualRating") ? rev.get("textualRating").getAsString() : "Reviewed";
                    String revTitle = rev.has("title") ? rev.get("title").getAsString() : claimText;
                    String revUrl = rev.has("url") ? rev.get("url").getAsString() : "";
                    String reviewDate = rev.has("reviewDate") ? rev.get("reviewDate").getAsString() : "";

                    String domain = DomainCredibilityRegistry.extractHost(revUrl);
                    results.add(new EvidenceItem(
                            publisher + " (ClaimReview)",
                            domain,
                            revTitle,
                            "Rating: " + rating + " — Claim reviewed: " + claimText,
                            revUrl,
                            DomainCredibilityRegistry.TIER_FACT_CHECK,
                            reviewDate
                    ));
                }
            }
        } catch (Exception ignored) {
        }
        return results;
    }
}
