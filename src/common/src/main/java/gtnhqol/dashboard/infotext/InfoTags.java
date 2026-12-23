package gtnhqol.dashboard.infotext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Every tag lines can use, by id like minecraft:x. A tag can also be written by its name alone, like x, while no other
 * tag has that name.
 */
public final class InfoTags {

    private static final Map<String, InfoTag> BY_ID = new LinkedHashMap<>();
    private static final Map<String, List<InfoTag>> BY_NAME = new HashMap<>();

    /** Counts the game ticks, for the refresh of each tag. Set by the client. */
    public static IntSupplier tick = () -> 0;

    private InfoTags() {
    }

    /** The id is prefix:name. The value is worked out again every refreshTicks game ticks. */
    public static void register(String id, String group, int refreshTicks, Supplier<Object> value) {
        InfoTag tag = new InfoTag(id, group, refreshTicks, value);
        BY_ID.put(id, tag);
        BY_NAME.computeIfAbsent(tag.getName(), name -> new ArrayList<>()).add(tag);
    }

    /** In the order they were added. */
    public static Collection<InfoTag> getAll() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    /** By its id, or by its name while no other tag has it. Null when there is no such tag. */
    static InfoTag find(String typed) {
        if (typed.indexOf(':') >= 0) {
            return BY_ID.get(typed);
        }
        List<InfoTag> named = BY_NAME.get(typed);
        return named != null && named.size() == 1 ? named.get(0) : null;
    }

    /** The shortest way to write it in a line, like {x}, or {minecraft:x} when another tag has the same name. */
    public static String getShortestTag(InfoTag tag) {
        boolean nameIsUnique = BY_NAME.get(tag.getName()).size() == 1;
        return "{" + (nameIsUnique ? tag.getName() : tag.getId()) + "}";
    }

    static int getTick() {
        return tick.getAsInt();
    }
}
