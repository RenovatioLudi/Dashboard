package gtnhqol.dashboard.hud;

/**
 * What the player changed about one HUD element. Saved as JSON, with the same names as the 1.7.10 mod.
 *
 * A moved element is placed relative to an anchor: 0 is the left (or top) screen edge, 0.5 the center, 1 the right
 * (or bottom) edge. The offset is the distance from that anchor, so the element stays near the same edge when the
 * window size or GUI scale changes.
 *
 * An element attached to another one has that one's id in attachedTo, and its offset is the distance from that
 * element's top left corner instead.
 *
 * avoid and avoidFirstSide are the player's Avoid Overlap choice, null to use the element's or the automatic one.
 * locked is null to use the element's default.
 */
public class HudElementState {

    public Boolean visible;
    public boolean moved = false;
    public float anchorX;
    public float anchorY;
    public int offsetX;
    public int offsetY;
    public String theme;
    public boolean flipped;
    public boolean decorationHidden;
    public boolean numberOn;
    public NumberStyle numberStyle;
    public Integer numberDecimals;
    public Integer sizeStep;
    public Float zoom;
    public float viewX;
    public float viewY;
    public Integer opacity;
    public Boolean locked;
    public String attachedTo;
    public boolean detached;
    public String[] avoid;
    public AvoidSide avoidFirstSide;
    /** Info Text block, kept as it is in the file. */
    public com.google.gson.JsonElement infoText;

    boolean isDefault() {
        return visible == null && !moved
            && attachedTo == null
            && !detached
            && theme == null
            && !flipped
            && !decorationHidden
            && !numberOn
            && numberStyle == null
            && numberDecimals == null
            && sizeStep == null
            && zoom == null
            && opacity == null
            && locked == null
            && avoid == null
            && avoidFirstSide == null
            && infoText == null;
    }
}
