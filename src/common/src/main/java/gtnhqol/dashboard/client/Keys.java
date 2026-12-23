package gtnhqol.dashboard.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;

/** The keys of the 1.7.10 mod, with the same defaults. */
public final class Keys {

    /** Made by the loader, which knows how its version names the categories. */
    public interface Factory {

        /** editor: a key only the editor reads, so it must not take the key from the game's own bindings. */
        KeyMapping create(String name, int defaultKey, boolean editor);
    }

    public static KeyMapping openEditor;
    public static KeyMapping nextLayout;
    public static KeyMapping reset;
    public static KeyMapping lock;
    public static KeyMapping attach;
    public static KeyMapping snap;
    public static KeyMapping avoid;
    public static KeyMapping avoidDirection;
    public static KeyMapping hideMenu;
    public static KeyMapping sizeModifier;
    public static KeyMapping freeMoveModifier;
    public static KeyMapping opacityModifier;
    public static KeyMapping toggleImages;

    /** Read only while the editor is open, so they must not take keys from the game's own bindings. */
    private static final Set<String> EDITOR_NAMES = Set.of("key.dashboard.reset", "key.dashboard.lock",
            "key.dashboard.attach", "key.dashboard.snap", "key.dashboard.avoid", "key.dashboard.avoid_direction",
            "key.dashboard.hide_menu", "key.dashboard.size_modifier", "key.dashboard.opacity_modifier",
            "key.dashboard.free_move_modifier");

    private static final List<KeyMapping> ALL = new ArrayList<>();

    private Keys() {
    }

    public static List<KeyMapping> create(Factory factory) {
        int unbound = InputConstants.UNKNOWN.getValue();
        openEditor = make(factory, "open_editor", unbound, false);
        toggleImages = make(factory, "toggle_images", unbound, false);
        nextLayout = make(factory, "next_layout", unbound, false);
        reset = make(factory, "reset", InputConstants.KEY_R, true);
        lock = make(factory, "lock", InputConstants.KEY_L, true);
        attach = make(factory, "attach", InputConstants.KEY_A, true);
        snap = make(factory, "snap", InputConstants.KEY_S, true);
        avoid = make(factory, "avoid", InputConstants.KEY_V, true);
        avoidDirection = make(factory, "avoid_direction", InputConstants.KEY_B, true);
        hideMenu = make(factory, "hide_menu", InputConstants.KEY_D, true);
        sizeModifier = make(factory, "size_modifier", InputConstants.KEY_LALT, true);
        opacityModifier = make(factory, "opacity_modifier", InputConstants.KEY_LCONTROL, true);
        freeMoveModifier = make(factory, "free_move_modifier", InputConstants.KEY_LSHIFT, true);
        return ALL;
    }

    private static KeyMapping make(Factory factory, String name, int key, boolean editor) {
        KeyMapping mapping = factory.create("key.dashboard." + name, key, editor);
        ALL.add(mapping);
        return mapping;
    }

    public static boolean isEditorKey(KeyMapping mapping) {
        return EDITOR_NAMES.contains(mapping.getName());
    }
}
