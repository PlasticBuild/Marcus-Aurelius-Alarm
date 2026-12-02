package com.stoicdawn.alarm;

import android.content.SharedPreferences;

enum ReadingStyle {
    MEDITATIONS("meditations", "Meditations · George Long translation", R.raw.meditations),
    ADAPTED("adapted", "Plain-English adaptations", R.raw.adapted);

    private static final String KEY = "reading_style";
    final String resourcePrefix;
    final String label;
    final int textResource;

    ReadingStyle(String resourcePrefix, String label, int textResource) {
        this.resourcePrefix = resourcePrefix;
        this.label = label;
        this.textResource = textResource;
    }

    static ReadingStyle selected(SharedPreferences state) {
        return ADAPTED.resourcePrefix.equals(state.getString(KEY, null)) ? ADAPTED : MEDITATIONS;
    }

    static boolean hasSelection(SharedPreferences state) {
        return state.contains(KEY);
    }

    void save(SharedPreferences state) {
        state.edit().putString(KEY, resourcePrefix).commit();
    }

    String rotationKey() {
        return this == ADAPTED ? "next_quote" : "next_meditations_quote";
    }
}
