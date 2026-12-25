package app.spoilershield;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Decides whether a piece of text contains one of the spoiler words. */
final class WordMatcher {
    /** From this length on, spaces and punctuation are ignored: "spider-man" also finds "#SpiderMan". */
    private static final int LOOSE_LENGTH = 6;

    /** Ignored, so the word "spoiler" does not hide this app in Settings or Quick Settings. */
    private static final String OWN_NAME = " spoiler shield ";

    private final List<String> loose = new ArrayList<>();
    private final List<String> exact = new ArrayList<>();

    WordMatcher(String wordsOnePerLine) {
        for (String line : wordsOnePerLine.split("\n")) {
            String spaced = normalize(line).trim();
            if (spaced.isEmpty()) continue;
            String compact = spaced.replace(" ", "");
            if (compact.length() >= LOOSE_LENGTH) loose.add(compact);
            else exact.add(" " + spaced + " ");
        }
    }

    boolean matches(CharSequence text) {
        if (text == null || text.length() == 0) return false;
        String spaced = (" " + normalize(text).trim() + " ").replace(OWN_NAME, " ");
        for (String word : exact) if (spaced.contains(word)) return true;
        if (loose.isEmpty()) return false;
        String compact = spaced.replace(" ", "");
        for (String word : loose) if (compact.contains(word)) return true;
        return false;
    }

    /** Lower case, no accents or Arabic vowel marks, each run of other characters becomes one space. */
    static String normalize(CharSequence text) {
        String s = Normalizer.normalize(text, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            int type = Character.getType(c);
            if (type == Character.NON_SPACING_MARK || type == Character.FORMAT || c == 0x0640) continue;
            if (Character.isLetterOrDigit(c)) out.appendCodePoint(c);
            else if (out.length() > 0 && out.charAt(out.length() - 1) != ' ') out.append(' ');
        }
        return out.toString();
    }
}
