package com.verity.app.data.remote;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.verity.app.data.local.RumorRadarEntity;
import com.verity.app.util.HashUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.jsoup.select.Elements;

public class RumorRadarClient {

    private static final String[] RSS_FEEDS = new String[]{
            "https://www.factcheck.org/feed/",
            "https://www.politifact.com/rss/factchecks/"
    };

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build();

    public List<RumorRadarEntity> fetchLiveFeeds() {
        List<RumorRadarEntity> items = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (String feedUrl : RSS_FEEDS) {
            try {
                Request req = new Request.Builder()
                        .url(feedUrl)
                        .header("User-Agent", "VerityFactCheckAndroid/1.0")
                        .get()
                        .build();
                try (Response resp = client.newCall(req).execute()) {
                    if (!resp.isSuccessful() || resp.body() == null) continue;
                    String xml = resp.body().string();
                    Document doc = Jsoup.parse(xml, "", Parser.xmlParser());
                    Elements rssItems = doc.select("item");
                    String sourceName = feedUrl.contains("politifact") ? "PolitiFact" : "FactCheck.org";

                    int count = 0;
                    for (Element item : rssItems) {
                        String title = item.selectFirst("title") != null ? item.selectFirst("title").text().trim() : "";
                        String link = item.selectFirst("link") != null ? item.selectFirst("link").text().trim() : "";
                        String rawDesc = item.selectFirst("description") != null ? item.selectFirst("description").text() : "";
                        String summary = Jsoup.parse(rawDesc).text().trim();
                        if (summary.length() > 240) summary = summary.substring(0, 240) + "...";
                        String pubDate = item.selectFirst("pubDate") != null ? item.selectFirst("pubDate").text().trim() : "Recent";
                        String cat = item.selectFirst("category") != null ? item.selectFirst("category").text().trim() : "General";

                        if (title.isEmpty()) continue;

                        RumorRadarEntity entity = new RumorRadarEntity();
                        entity.id = HashUtils.sha256(link.isEmpty() ? title : link);
                        entity.title = title;
                        entity.summary = summary.isEmpty() ? "Tap Verify Now to inspect this claim." : summary;
                        entity.source = sourceName;
                        entity.url = link;
                        entity.category = cat;
                        entity.publishedAt = pubDate;
                        entity.fetchedAtMillis = now - (count * 1000L);
                        items.add(entity);
                        count++;
                        if (count >= 10) break;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return items;
    }

    public List<RumorRadarEntity> loadBundledFallback(Context context) {
        List<RumorRadarEntity> items = new ArrayList<>();
        try (InputStream is = context.getAssets().open("radar_fallback.json");
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            Type listType = new TypeToken<List<RumorRadarEntity>>() {}.getType();
            List<RumorRadarEntity> parsed = new Gson().fromJson(reader, listType);
            if (parsed != null) {
                long now = System.currentTimeMillis();
                for (int i = 0; i < parsed.size(); i++) {
                    RumorRadarEntity e = parsed.get(i);
                    e.id = HashUtils.sha256("fallback_" + i + "_" + e.title);
                    e.fetchedAtMillis = now - (i * 1000L);
                    items.add(e);
                }
            }
        } catch (Exception ignored) {
        }
        return items;
    }
}
