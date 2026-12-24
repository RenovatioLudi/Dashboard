package gtnhqol.dashboard.fabric;

import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.ModHud;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;
//#if <=1.21.1
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
//#else
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.impl.client.rendering.hud.HudElementRegistryImpl;
import net.fabricmc.fabric.impl.client.rendering.hud.HudLayer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
//#endif

/**
 * Gives other mods' HUD to ModHud by wrapping what they registered with Fabric. 26.x names each part; 1.20.1 and
 * 1.21.1 only have one draw hook, so there each listener on it gets one box.
 */
final class FabricModHud {

    private static final Set<String> NOT_MODS = Set.of("minecraft", "fabric", Dashboard.MODID);

    private static boolean failed;

    private FabricModHud() {
    }

    /** Wraps anything registered since the last call. Called every tick, since mods may register late. */
    static void wrapNew() {
        if (failed) {
            return;
        }
        try {
            wrap();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // Fabric API's insides changed: the game runs on, and other mods' HUD stays where it is
            failed = true;
            LoggerFactory.getLogger(Dashboard.MODID).error("Can't move other mods' HUD with this Fabric API", e);
        }
    }
    //#if <=1.21.1

    private static final Set<Object> OURS = Collections.newSetFromMap(new IdentityHashMap<>());
    private static final Map<String, Integer> HOOKS = new HashMap<>();
    private static Object lastSeen;

    private static void wrap() throws ReflectiveOperationException {
        Object event = HudRenderCallback.EVENT;
        Field handlers = event.getClass().getDeclaredField("handlers");
        handlers.setAccessible(true);
        Object[] listeners = (Object[]) handlers.get(event);
        if (listeners == lastSeen) {
            return;
        }
        Field sortedPhases = event.getClass().getDeclaredField("sortedPhases");
        sortedPhases.setAccessible(true);
        for (Object phase : (List<?>) sortedPhases.get(event)) {
            Field field = phase.getClass().getDeclaredField("listeners");
            field.setAccessible(true);
            Object[] registered = (Object[]) field.get(phase);
            for (int i = 0; i < registered.length; i++) {
                if (!OURS.contains(registered[i])) {
                    registered[i] = wrapped((HudRenderCallback) registered[i]);
                }
            }
        }
        Method rebuild = event.getClass().getDeclaredMethod("rebuildInvoker", int.class);
        rebuild.setAccessible(true);
        rebuild.invoke(event, listeners.length);
        lastSeen = handlers.get(event);
    }

    private static HudRenderCallback wrapped(HudRenderCallback listener) {
        String modId = modOf(listener.getClass());
        HudRenderCallback result = listener;
        if (modId != null) {
            // Named after the listener's class, so that saved moves stay with it when the mod adds or drops hooks
            // Jade's has a name that says nothing, and JadeMixin's id for it is the better one
            String listenerName = snakeName(listener.getClass());
            String base = modId + ":"
                    + (modId.equals("jade") && listenerName.equals("client_proxy") ? "block_info" : listenerName);
            int number = HOOKS.merge(base, 1, Integer::sum);
            String id = number == 1 ? base : base + "_" + number;
            result = (graphics, delta) -> {
                Draw draw = new Draw(graphics);
                ModHud.begin(draw, id, modId);
                try {
                    listener.onHudRender(graphics, delta);
                } finally {
                    ModHud.end(draw);
                }
            };
        }
        OURS.add(result);
        return result;
    }

    /** "com.example.InfoOverlay$$Lambda/0x1" gives "info_overlay". */
    private static String snakeName(Class<?> type) {
        String name = type.getName();
        int lambda = name.indexOf("$$");
        name = lambda < 0 ? name : name.substring(0, lambda);
        name = name.substring(name.lastIndexOf('.') + 1).replace('$', '_');
        return name.replaceAll("(?<=[a-z0-9])(?=[A-Z])", "_").toLowerCase(Locale.ROOT);
    }

    /** The mod whose jar holds the listener's class. Null for this one and Fabric's own. */
    private static String modOf(Class<?> type) {
        String name = type.getName();
        int lambda = name.indexOf("$$");
        String path = (lambda < 0 ? name : name.substring(0, lambda)).replace('.', '/') + ".class";
        for (var mod : FabricLoader.getInstance().getAllMods()) {
            String id = mod.getMetadata().getId();
            if (mod.findPath(path).isPresent()) {
                return NOT_MODS.contains(id) || id.startsWith("fabric-") ? null : id;
            }
        }
        return null;
    }
    //#else

    private static void wrap() throws ReflectiveOperationException {
        for (var root : HudElementRegistryImpl.ROOT_ELEMENTS.values()) {
            var layers = root.layers();
            for (int i = 0; i < layers.size(); i++) {
                HudLayer layer = layers.get(i);
                Identifier id = layer.id();
                if (!(layer instanceof Wrapped) && !NOT_MODS.contains(id.getNamespace())) {
                    layers.set(i, new Wrapped(layer, modName(id.getNamespace())));
                }
            }
        }
    }

    /** Ids usually start with the mod's id. When one doesn't, the part still gets its own box. */
    private static String modName(String namespace) {
        return FabricLoader.getInstance().isModLoaded(namespace) ? namespace
                : FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata().getId())
                        .filter(id -> id.replace('-', '_').equals(namespace.replace('-', '_'))).findFirst()
                        .orElse(namespace);
    }

    private static final class Wrapped implements HudLayer {

        private final HudLayer layer;
        private final String modId;

        private Wrapped(HudLayer layer, String modId) {
            this.layer = layer;
            this.modId = modId;
        }

        @Override
        public Identifier id() {
            return layer.id();
        }

        @Override
        public boolean isRemoved() {
            return layer.isRemoved();
        }

        @Override
        public HudElement element(HudElement parent) {
            return around(this, layer.element(parent));
        }

        private void draw(GuiGraphicsExtractor graphics, Runnable element) {
            // A mod that replaced a wrapped part gets the replacement wrapped too. One move is enough.
            if (ModHud.isOpen(layer.id().toString())) {
                element.run();
                return;
            }
            Draw draw = new Draw(graphics);
            ModHud.begin(draw, layer.id().toString(), modId);
            try {
                element.run();
            } finally {
                ModHud.end(draw);
            }
        }
    }
    //#endif
    //#if 26.1.2 26.2 26.3

    private static HudElement around(Wrapped part, HudElement element) {
        return (graphics, delta) -> part.draw(graphics, () -> element.extractRenderState(graphics, delta));
    }
    //#elif >=26.4

    private static HudElement around(Wrapped part, HudElement element) {
        return new HudElement() {

            @Override
            public void update(DeltaTracker delta) {
                element.update(delta);
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics) {
                part.draw(graphics, () -> element.extractRenderState(graphics));
            }
        };
    }
    //#endif
}
