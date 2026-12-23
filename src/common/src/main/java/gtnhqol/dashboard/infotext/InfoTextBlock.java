package gtnhqol.dashboard.infotext;

import java.util.ArrayList;
import java.util.List;

/** The text of one Info Text block, saved with its element in the layout file. */
public final class InfoTextBlock {

    public String name;
    public Alignment alignment = Alignment.LEFT;
    public List<String> lines = new ArrayList<>();

    /** Where each line sits inside the block. */
    public enum Alignment {
        LEFT,
        CENTER,
        RIGHT
    }

    /** Fills in what a hand written file left out. */
    public void repair() {
        if (alignment == null) {
            alignment = Alignment.LEFT;
        }
        if (lines == null) {
            lines = new ArrayList<>();
        }
        lines.replaceAll(line -> line == null ? "" : line);
    }
}
