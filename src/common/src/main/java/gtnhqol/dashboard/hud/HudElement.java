package gtnhqol.dashboard.hud;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Something drawn on the HUD that the player can move or hide in the HUD editor. */
public final class HudElement {

    private static final long SHOWING_TIMEOUT_MILLIS = 500;
    private static final String KEY_PREFIX = "dashboard.element.";
    private static final String[] NO_IDS = {};

    @FunctionalInterface
    public interface DefaultBoundsProvider {

        /** Where the element is drawn, and how big it is, when the player has not moved it. */
        HudBounds getDefaultBounds(int screenWidth, int screenHeight);
    }

    @FunctionalInterface
    public interface PreviewRenderer {

        /** Draws through HudRegistry, so the sample moves like the real element. */
        void drawPreview(Canvas canvas, int screenWidth, int screenHeight);
    }

    private final String id;
    private final String translationKey;
    private Supplier<String> displayName;
    private final DefaultBoundsProvider defaultBoundsProvider;
    private PreviewRenderer previewRenderer;
    private boolean previewOnTop;
    private BooleanSupplier activeCheck = () -> true;
    private String modId;
    private String modNameAddon;
    private boolean visibleByDefault = true;
    private Supplier<String> description;
    private String[] avoidIds = NO_IDS;
    private AvoidSide[] avoidSides;
    private boolean neverMove;
    private String attachedByDefaultId;
    private boolean lockedByDefault;
    private long lastRenderTime;
    private int lastRenderFrame = -2;
    private int shownSinceFrame;

    /** Named by the lang key dashboard.element.(id with ':' as '.'). */
    public HudElement(String id, DefaultBoundsProvider defaultBoundsProvider) {
        this.id = id;
        this.translationKey = KEY_PREFIX + id.replace(':', '.');
        this.defaultBoundsProvider = defaultBoundsProvider;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        if (displayName != null) {
            return displayName.get();
        }
        String name = HudEnv.translate.apply(translationKey);
        return name != null ? name : translationKey;
    }

    public HudElement setDisplayName(Supplier<String> displayName) {
        this.displayName = displayName;
        return this;
    }

    public HudBounds getDefaultBounds(int screenWidth, int screenHeight) {
        return defaultBoundsProvider.getDefaultBounds(screenWidth, screenHeight);
    }

    public HudElement setPreview(PreviewRenderer previewRenderer) {
        this.previewRenderer = previewRenderer;
        return this;
    }

    public PreviewRenderer getPreview() {
        return previewRenderer;
    }

    public HudElement setPreviewOnTop() {
        this.previewOnTop = true;
        return this;
    }

    public boolean isPreviewOnTop() {
        return previewOnTop;
    }

    /** False hides the element from the editor completely. */
    public HudElement setActiveCheck(BooleanSupplier activeCheck) {
        this.activeCheck = activeCheck;
        return this;
    }

    public boolean isActive() {
        return activeCheck.getAsBoolean();
    }

    public HudElement setHiddenByDefault() {
        this.visibleByDefault = false;
        return this;
    }

    public boolean isVisibleByDefault() {
        return visibleByDefault;
    }

    public HudElement setAvoid(String... elementIds) {
        this.avoidIds = elementIds;
        return this;
    }

    public String[] getAvoid() {
        return avoidIds;
    }

    public HudElement setAvoidSides(AvoidSide... sides) {
        this.avoidSides = sides.length > 0 ? sides : null;
        return this;
    }

    public AvoidSide[] getAvoidSides() {
        return avoidSides;
    }

    public HudElement setNeverMove() {
        this.neverMove = true;
        return this;
    }

    public boolean isNeverMove() {
        return neverMove;
    }

    public HudElement setAttachedByDefault(String elementId) {
        this.attachedByDefaultId = elementId;
        return this;
    }

    public String getAttachedByDefault() {
        return attachedByDefaultId;
    }

    public HudElement setLockedByDefault() {
        this.lockedByDefault = true;
        return this;
    }

    public boolean isLockedByDefault() {
        return lockedByDefault;
    }

    /** Extra lines in the element's editor tooltip. By default the lang key (name key).description, if it exists. */
    public HudElement setDescription(Supplier<String> description) {
        this.description = description;
        return this;
    }

    /** Null when there is none. */
    public String getDescription() {
        return description != null ? description.get() : HudEnv.translate.apply(translationKey + ".description");
    }

    /** Where the mod's own position setting is, from (name key).own_settings. Null when there is none. */
    public String getOwnSettings() {
        return HudEnv.translate.apply(translationKey + ".own_settings");
    }

    public HudElement setModId(String modId) {
        this.modId = modId;
        return this;
    }

    public String getModId() {
        return modId != null ? modId : id.substring(0, Math.max(0, id.indexOf(':')));
    }

    public String getDisplayModName() {
        String wanted = getModId();
        String name = wanted.equalsIgnoreCase("minecraft") ? "Minecraft" : HudEnv.modName.apply(wanted);
        return modNameAddon != null ? name + " / " + modNameAddon : name;
    }

    /** Shown after the mod name in the editor, like where a picture comes from. */
    public HudElement setModNameAddon(String modNameAddon) {
        this.modNameAddon = modNameAddon;
        return this;
    }

    /** True if the element was drawn recently, even if the player hid it. */
    public boolean isCurrentlyShowing() {
        return System.currentTimeMillis() - lastRenderTime < SHOWING_TIMEOUT_MILLIS;
    }

    /**
     * True if the element was drawn in this HUD frame or the one before, even if the player hid it. The frame before
     * counts too, since elements drawn later in the frame have not been drawn yet.
     */
    public boolean isDrawnNow() {
        return HudFrames.current() - lastRenderFrame <= 1;
    }

    public int getShownSinceFrame() {
        return shownSinceFrame;
    }

    public void markRendered() {
        int frame = HudFrames.current();
        if (!isDrawnNow()) {
            shownSinceFrame = frame;
        }
        lastRenderTime = System.currentTimeMillis();
        lastRenderFrame = frame;
    }
}
