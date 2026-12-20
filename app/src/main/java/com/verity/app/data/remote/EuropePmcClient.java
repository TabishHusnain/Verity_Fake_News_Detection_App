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

public class EuropePmcClient {

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build();

    public List<EvidenceItem> searchBiomedicalLiterature(String claim) {
        List<EvidenceItem> results = new ArrayList<>();
        if (claim == null || claim.trim().isEmpty()) return results;
        try {
            String compact = claim.replaceAll("https?://\\S+", " ")
                    .replaceAll("[^a-zA-Z0-9\\s]", " ")
                    .replaceAll("\\s+", " ")
                    .trim();
            if (compact.length() > 100) compact = compact.substring(0, 100);
            String url = "https://www.ebi.ac.uk/europepmc/webservices/rest/search?query="
                    + URLEncoder.encode(compact, StandardCharsets.UTF_8.name())
                    + "&format=json&resultType=core&pageSize=3";

            Request req = new Request.Builder().url(url).get().build();
            try (Response resp = client.newCall(req).execute()) {
                if (!resp.isSuccessful() || resp.body() == null) return results;
                JsonObject root = JsonParser.parseString(resp.body().string()).getAsJsonObject();
                JsonObject resultList = root.getAsJsonObject("resultList");
                if (resultList == null || !resultList.has("result")) return results;

                JsonArray items = resultList.getAsJsonArray("result");
                for (JsonElement el : items) {
                    JsonObject obj = el.getAsJsonObject();
                    String title = obj.has("title") ? obj.get("title").getAsString() : "Peer-Reviewed Study";
                    String abstractText = obj.has("abstractText") ? obj.get("abstractText").getAsString()
                            : "Biomedical citation indexed in Europe PMC.";
                    if (abstractText.length() > 380) {
                        abstractText = abstractText.substring(0, 380) + "...";
                    }
                    String journal = obj.has("journalTitle") ? obj.get("journalTitle").getAsString() : "Europe PMC";
                    String pubYear = obj.has("pubYear") ? obj.get("pubYear").getAsString() : "";
                    String id = obj.has("id") ? obj.get("id").getAsString() : "";
                    String source = obj.has("source") ? obj.get("source").getAsString() : "MED";
                    String articleUrl = !id.isEmpty()
                            ? "https://europepmc.org/article/" + source + "/" + id
                            : "https://europepmc.org/";

                    results.add(new EvidenceItem(
                            journal + " (Europe PMC)",
                            "europepmc.org",
                            title,
                            abstractText,
                            articleUrl,
                            DomainCredibilityRegistry.TIER_HIGH,
                            pubYear
                    ));
                }
            }
        } catch (Exception ignored) {
        }
        return results;
    }
}
