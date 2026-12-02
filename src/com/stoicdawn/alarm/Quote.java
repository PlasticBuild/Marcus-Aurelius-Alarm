package com.stoicdawn.alarm;

import android.content.Context;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;

final class Quote {
    final String section;
    final String words;
    final int audio;
    private static final Map<ReadingStyle, List<Quote>> QUOTES = new EnumMap<>(ReadingStyle.class);
    private final ReadingStyle style;

    private Quote(String section, String words, int audio, ReadingStyle style) {
        this.section = section;
        this.words = words;
        this.audio = audio;
        this.style = style;
    }

    static synchronized List<Quote> all(Context context, ReadingStyle style) {
        List<Quote> cached = QUOTES.get(style);
        if (cached != null) return cached;
        List<Quote> loaded = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                context.getResources().openRawResource(style.textResource), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\t", 2);
                int audio = context.getResources().getIdentifier(
                        style.resourcePrefix + "_" + loaded.size(), "raw", context.getPackageName());
                loaded.add(new Quote(fields[0], fields[1], audio, style));
            }
        } catch (IOException error) {
            throw new IllegalStateException("Could not load bundled readings", error);
        }
        QUOTES.put(style, loaded);
        return loaded;
    }

    String credit() {
        return "Marcus Aurelius  •  Meditations " + section
                + (style == ReadingStyle.ADAPTED ? " (adapted)" : "\nGeorge Long translation");
    }
}
