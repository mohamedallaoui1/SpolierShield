package app.spoilershield;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String WORDS = "words";
    static final String ACTIVE = "active";
    static final String NEIGHBOURS = "neighbours";

    static final String DEFAULT_WORDS = String.join("\n",
            "doomsday", "avengers", "maguire", "tobey", "spider-man", "doctor doom", "dr doom",
            "marvel", "mcu", "spoiler",
            "أفنجرز", "المنتقمون", "سبايدر مان", "ماغواير", "ماجواير", "مارفل", "دكتور دوم", "دومزداي");

    private Prefs() {}

    static SharedPreferences get(Context context) {
        return context.getSharedPreferences("shield", Context.MODE_PRIVATE);
    }

    static boolean active(Context c) { return get(c).getBoolean(ACTIVE, true); }
    static boolean neighbours(Context c) { return get(c).getBoolean(NEIGHBOURS, true); }
    static String words(Context c) { return get(c).getString(WORDS, DEFAULT_WORDS); }
}
