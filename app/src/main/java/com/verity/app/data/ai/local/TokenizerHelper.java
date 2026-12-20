package com.verity.app.data.ai.local;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class TokenizerHelper {

    public static final int MAX_SEQ_LEN = 128;
    private final Map<String, Integer> vocab;
    private final int unkId;

    public TokenizerHelper(Context context) {
        Map<String, Integer> loaded = new HashMap<>();
        try (InputStream is = context.getAssets().open("vocab.json");
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            Type type = new TypeToken<Map<String, Integer>>() {}.getType();
            Map<String, Integer> parsed = new Gson().fromJson(reader, type);
            if (parsed != null) loaded.putAll(parsed);
        } catch (Exception ignored) {
        }
        this.vocab = loaded;
        Integer unk = loaded.get("<unk>");
        this.unkId = unk != null ? unk : 1;
    }

    public boolean hasVocab() {
        return !vocab.isEmpty();
    }

    public float[][] tokenizeAndPad(String text) {
        float[][] input = new float[1][MAX_SEQ_LEN];
        if (text == null || text.trim().isEmpty()) return input;

        String normalized = text.toLowerCase(Locale.US)
                .replaceAll("https?://\\S+", " <url> ")
                .replaceAll("[^a-z0-9\\s<>]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        String[] tokens = normalized.split(" ");
        int limit = Math.min(tokens.length, MAX_SEQ_LEN);
        for (int i = 0; i < limit; i++) {
            Integer id = vocab.get(tokens[i]);
            input[0][i] = id != null ? id.floatValue() : (float) unkId;
        }
        return input;
    }
}
