package gtnhqol.dashboard.infotext;

/** Something written wrong in a line. Its text is the lang key dashboard.info_text.mistake.(key). */
public final class InfoTextMistake {

    private final String key;
    private final String detail;

    InfoTextMistake(String key) {
        this(key, "");
    }

    InfoTextMistake(String key, String detail) {
        this.key = key;
        this.detail = detail;
    }

    public String getKey() {
        return key;
    }

    public String getDetail() {
        return detail;
    }
}
