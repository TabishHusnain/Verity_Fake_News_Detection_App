package com.verity.app.data.remote;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

public class WebExtractorClient {

    public static class ExtractedWebContent {
        public String url = "";
        public String domain = "";
        public String title = "";
        public String description = "";
        public String bodySnippet = "";
        public String ogImage = "";
        public boolean isShortVideo = false;
    }

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();

    public ExtractedWebContent extractUrl(String url) {
        ExtractedWebContent out = new ExtractedWebContent();
        if (url == null || url.trim().isEmpty()) return out;
        String cleanUrl = url.trim();
        out.url = cleanUrl;
        out.domain = DomainCredibilityRegistry.extractHost(cleanUrl);

        if (isYouTubeUrl(cleanUrl)) {
            out.isShortVideo = cleanUrl.contains("/shorts/");
            fetchYouTubeOembed(cleanUrl, out);
        } else if (cleanUrl.contains("tiktok.com") || cleanUrl.contains("instagram.com/reel")
                || cleanUrl.contains("x.com/") || cleanUrl.contains("twitter.com/")) {
            out.isShortVideo = true;
        }

        try {
            Document doc = Jsoup.connect(cleanUrl)
                    .userAgent("Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/128.0 Mobile Safari/537.36")
                    .timeout(9000)
                    .followRedirects(true)
                    .get();

            String ogTitle = metaContent(doc, "meta[property=og:title]");
            String ogDesc = metaContent(doc, "meta[property=og:description]");
            String metaDesc = metaContent(doc, "meta[name=description]");
            String ogImg = metaContent(doc, "meta[property=og:image]");

            if (out.title.isEmpty()) {
                out.title = !ogTitle.isEmpty() ? ogTitle : doc.title();
            }
            if (out.description.isEmpty()) {
                out.description = !ogDesc.isEmpty() ? ogDesc : metaDesc;
            }
            out.ogImage = ogImg;

            Elements paragraphs = doc.select("article p, main p, p");
            StringBuilder body = new StringBuilder();
            for (Element p : paragraphs) {
                String text = p.text().trim();
                if (text.length() > 40) {
                    if (body.length() > 0) body.append("\n");
                    body.append(text);
                    if (body.length() > 1400) break;
                }
            }
            out.bodySnippet = body.toString();
        } catch (Exception ignored) {
        }
        return out;
    }

    private void fetchYouTubeOembed(String videoUrl, ExtractedWebContent out) {
        try {
            String oembedUrl = "https://www.youtube.com/oembed?url="
                    + URLEncoder.encode(videoUrl, StandardCharsets.UTF_8.name()) + "&format=json";
            Request req = new Request.Builder().url(oembedUrl).get().build();
            try (Response resp = client.newCall(req).execute()) {
                if (resp.isSuccessful() && resp.body() != null) {
                    JsonObject obj = JsonParser.parseString(resp.body().string()).getAsJsonObject();
                    String title = obj.has("title") ? obj.get("title").getAsString() : "";
                    String author = obj.has("author_name") ? obj.get("author_name").getAsString() : "";
                    String thumb = obj.has("thumbnail_url") ? obj.get("thumbnail_url").getAsString() : "";
                    if (!title.isEmpty()) out.title = title;
                    if (!author.isEmpty()) out.description = "YouTube Channel: " + author;
                    if (!thumb.isEmpty()) out.ogImage = thumb;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private boolean isYouTubeUrl(String url) {
        String lower = url.toLowerCase();
        return lower.contains("youtube.com/") || lower.contains("youtu.be/");
    }

    private String metaContent(Document doc, String selector) {
        Element el = doc.selectFirst(selector);
        return el != null ? el.attr("content").trim() : "";
    }
}
