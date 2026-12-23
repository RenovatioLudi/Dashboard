package gtnhqol.dashboard.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** Splits text with color codes into lines that fit a width, carrying the codes over. */
public final class TextFit {

    private TextFit() {
    }

    public static List<String> wrap(ToIntFunction<String> width, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String rest = text;
        while (width.applyAsInt(rest) > maxWidth) {
            int end = 0;
            int lastSpace = -1;
            while (end < rest.length()) {
                int next = end + (rest.charAt(end) == '§' && end + 1 < rest.length() ? 2 : 1);
                if (width.applyAsInt(rest.substring(0, next)) > maxWidth) {
                    break;
                }
                if (rest.charAt(end) == ' ') {
                    lastSpace = end;
                }
                end = next;
            }
            int cut = end >= rest.length() || rest.charAt(end) == ' ' ? end : lastSpace > 0 ? lastSpace : end;
            int letter = 0;
            while (letter + 1 < rest.length() && rest.charAt(letter) == '§') {
                letter += 2;
            }
            if (cut <= letter) {
                // Not even one letter fits
                cut = Math.min(rest.length(), letter + 1);
            }
            String line = rest.substring(0, cut);
            lines.add(line);
            rest = rest.substring(cut);
            if (rest.startsWith(" ")) {
                rest = rest.substring(1);
            }
            rest = codes(line) + rest;
            if (codes(line).equals(rest)) {
                return lines;
            }
        }
        lines.add(rest);
        return lines;
    }

    /** The color and styles in effect at the end of the text. */
    static String codes(String text) {
        StringBuilder codes = new StringBuilder();
        for (int i = 0; i + 1 < text.length(); i++) {
            if (text.charAt(i) == '§') {
                char code = Character.toLowerCase(text.charAt(i + 1));
                if (code == 'r' || "0123456789abcdef".indexOf(code) >= 0) {
                    codes.setLength(0);
                }
                if (code != 'r') {
                    codes.append('§').append(code);
                }
                i++;
            }
        }
        return codes.toString();
    }

    /** The text without color codes. */
    public static String plain(String text) {
        return text.replaceAll("§.", "");
    }
}
