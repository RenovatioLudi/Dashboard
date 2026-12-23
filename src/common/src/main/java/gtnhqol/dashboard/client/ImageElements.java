package gtnhqol.dashboard.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudEnv;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif
//#if <=26.3
import net.minecraft.client.renderer.texture.DynamicTexture;
//#else
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//#endif

/**
 * Pictures from resource packs and from the config/dashboard/images folder, each its own HUD element. Packs list them
 * in textures/gui/images.json, with the picture in the images folder beside it. Pictures in the config folder show on
 * their own, and an images.json there can change their settings. Animated pictures stack their frames from top to
 * bottom, like vanilla's.
 */
public final class ImageElements {

    private static final String FOLDER = "textures/gui/";
    private static final int DEFAULT_SIZE = 32;
    private static final int MAX_FOLDER_SIZE = 128;
    private static final int MAX_PICTURE_SIZE = 8192;
    private static final long MILLIS_PER_TICK = 50;
    private static final Map<String, ImageElement> IMAGES = new LinkedHashMap<>();
    private static boolean loaded;
    private static int folderTextures;

    /** Where a picture comes from, which its element id, mod name and tooltip tell apart. */
    private enum Source {

        PACK("dashboard:image_", "Resource Pack", "dashboard.element.image.pack"),
        FOLDER("dashboard:file_", "Image Folder", "dashboard.element.image.folder");

        private final String idPrefix;
        private final String modNameAddon;
        private final String description;

        Source(String idPrefix, String modNameAddon, String description) {
            this.idPrefix = idPrefix;
            this.modNameAddon = modNameAddon;
            this.description = description;
        }
    }

    private static final class ImageElement {

        private final HudElement element;
        private boolean available;
        //#if <=1.21.1
        private ResourceLocation texture;
        //#else
        private Identifier texture;
        //#endif
        /** True for textures made here from a folder picture, which have to be freed. */
        private boolean ownTexture;
        //#if >=26.4
        private TextureResources resources;
        //#endif
        private int width;
        private int height;
        private int anchorX;
        private int anchorY;
        private int offsetX;
        private int offsetY;
        private float opacity;
        private int frames;
        private int frameTime;

        /** The name may be a lang key. */
        private ImageElement(String elementId, String name, boolean visible, Source source) {
            element = new HudElement(elementId, this::getDefaultBounds);
            element.setActiveCheck(() -> available).setModNameAddon(source.modNameAddon).setDisplayName(() -> {
                String translated = HudEnv.translate.apply(name);
                return translated != null ? translated : name;
            }).setDescription(() -> Compat.translate(source.description, Compat.keyName(Keys.toggleImages),
                    Compat.translate(Keys.toggleImages.getName())));
            if (!visible) {
                element.setHiddenByDefault();
            }
            HudRegistry.register(element);
            OwnElements.preview(element, this::draw);
        }

        /** Anchored to a corner, edge or the middle of the screen, then moved by the offset. */
        private HudBounds getDefaultBounds(int screenWidth, int screenHeight) {
            return new HudBounds(anchorX * (screenWidth - width) / 2 + offsetX,
                    anchorY * (screenHeight - height) / 2 + offsetY, width, height);
        }

        /** Stretched to its size, showing the zoomed part. */
        private void draw(Draw draw, HudBounds bounds) {
            int frame = (int) (System.currentTimeMillis() / MILLIS_PER_TICK / frameTime % frames);
            double half = 0.5 / HudLayout.getZoom(element);
            double viewX = HudLayout.getViewX(element);
            double viewY = HudLayout.getViewY(element);
            int tint = Math.round(opacity * 255) << 24 | 0xFFFFFF;
            draw.region(texture, bounds.x, bounds.y, bounds.width, bounds.height, viewX - half,
                    (frame + viewY - half) / frames, viewX + half, (frame + viewY + half) / frames, tint);
        }
    }

    private ImageElements() {
    }

    /** Read again before they are next drawn, after resource packs changed. */
    public static void invalidate() {
        loaded = false;
    }

    public static void ensureLoaded() {
        if (loaded || HudEnv.configDir == null) {
            return;
        }
        loaded = true;
        for (ImageElement image : IMAGES.values()) {
            image.available = false;
        }
        loadPackImages(Minecraft.getInstance().getResourceManager());
        loadFolderImages();
    }

    private static void loadPackImages(ResourceManager resources) {
        for (Resource list : resources.getResourceStack(Draw.id(Dashboard.MODID, FOLDER + "images.json"))) {
            try (Reader reader = new InputStreamReader(list.open(), StandardCharsets.UTF_8)) {
                for (Map.Entry<String, JsonElement> image : JsonParser.parseReader(reader).getAsJsonObject()
                        .entrySet()) {
                    try {
                        definePackImage(image.getKey(), image.getValue().getAsJsonObject());
                    } catch (RuntimeException e) {
                        Dashboard.LOGGER.warn("Pack image {} could not be read, skipping it", image.getKey(), e);
                    }
                }
            } catch (IOException | RuntimeException e) {
                Dashboard.LOGGER.error("Could not read an images.json", e);
            }
        }
    }

    private static void definePackImage(String id, JsonObject json) {
        var texture = Draw.id(Dashboard.MODID, FOLDER + "images/" + id + ".png");
        if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
            Dashboard.LOGGER.warn("Pack image {} has no picture, skipping it", id);
            return;
        }
        ImageElement image = getOrCreate(Source.PACK, id, json);
        applySettings(image, json, DEFAULT_SIZE, DEFAULT_SIZE);
        image.texture = texture;
    }

    /** Every PNG in the folder, sorted by name. Reloading resources reads the folder again. */
    private static void loadFolderImages() {
        File folder = new File(HudEnv.configDir, "images");
        if (!folder.isDirectory() && !folder.mkdirs()) {
            return;
        }
        JsonObject settings = readFolderSettings(new File(folder, "images.json"));
        File[] pictures = folder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".png"));
        if (pictures == null) {
            return;
        }
        Arrays.sort(pictures);
        for (File picture : pictures) {
            String id = picture.getName().substring(0, picture.getName().length() - ".png".length());
            try {
                defineFolderImage(id, picture, settings.has(id) ? settings.getAsJsonObject(id) : new JsonObject());
            } catch (IOException | RuntimeException e) {
                Dashboard.LOGGER.warn("Image {} in config/dashboard/images could not be read, skipping it", id, e);
            }
        }
    }

    private static JsonObject readFolderSettings(File file) {
        if (!file.isFile()) {
            return new JsonObject();
        }
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            Dashboard.LOGGER.error("Could not read config/dashboard/images/images.json, using the defaults", e);
            return new JsonObject();
        }
    }

    /** Fitted into the starting size, keeping its shape, unless images.json says otherwise. */
    private static void defineFolderImage(String id, File file, JsonObject json) throws IOException {
        NativeImage picture;
        try (InputStream in = Files.newInputStream(file.toPath())) {
            picture = NativeImage.read(in);
        }
        int pictureWidth = picture.getWidth();
        int pictureHeight = picture.getHeight();
        if (pictureWidth > MAX_PICTURE_SIZE || pictureHeight > MAX_PICTURE_SIZE) {
            picture.close();
            Dashboard.LOGGER.warn("Image {} is {} x {}, but {} is the most, skipping it", id, pictureWidth,
                    pictureHeight, MAX_PICTURE_SIZE);
            return;
        }
        ImageElement image = getOrCreate(Source.FOLDER, id, json);
        release(image);
        upload(image, picture);
        int frameHeight = pictureHeight / Math.max(1, GsonHelper.getAsInt(json, "frames", 1));
        float scale = Math.min(1, (float) MAX_FOLDER_SIZE / Math.max(pictureWidth, frameHeight));
        applySettings(image, json, Math.round(pictureWidth * scale), Math.round(frameHeight * scale));
    }

    /** Takes over the picture. */
    private static void upload(ImageElement image, NativeImage picture) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        var texture = Draw.id(Dashboard.MODID, "image_folder/" + folderTextures++);
        //#if <=1.21.1
        textures.register(texture, new DynamicTexture(picture));
        //#elif <=26.3
        textures.register(texture, new DynamicTexture(() -> "dashboard image", picture));
        //#else
        image.resources = TextureResources.from2dImage(() -> "dashboard image", picture);
        picture.close();
        textures.registerProvider(texture, new ExternalTextureProvider(image.resources));
        //#endif
        image.texture = texture;
        image.ownTexture = true;
    }

    private static void release(ImageElement image) {
        if (image.ownTexture) {
            Minecraft.getInstance().getTextureManager().release(image.texture);
            //#if >=26.4
            image.resources.close();
            //#endif
            image.ownTexture = false;
        }
        image.texture = null;
    }

    /** The name and whether it starts shown are only read the first time, since an element can not change them. */
    private static ImageElement getOrCreate(Source source, String id, JsonObject json) {
        String elementId = source.idPrefix + id;
        ImageElement image = IMAGES.get(elementId);
        if (image == null) {
            image = new ImageElement(elementId, GsonHelper.getAsString(json, "name", id),
                    GsonHelper.getAsBoolean(json, "visible", true), source);
            IMAGES.put(elementId, image);
        }
        return image;
    }

    private static void applySettings(ImageElement image, JsonObject json, int defaultWidth, int defaultHeight) {
        image.width = Math.max(1, GsonHelper.getAsInt(json, "width", defaultWidth));
        image.height = Math.max(1, GsonHelper.getAsInt(json, "height", defaultHeight));
        String anchor = GsonHelper.getAsString(json, "anchor", "top_left").toLowerCase(Locale.ROOT);
        image.anchorX = anchor.contains("left") ? 0 : anchor.contains("right") ? 2 : 1;
        image.anchorY = anchor.contains("top") ? 0 : anchor.contains("bottom") ? 2 : 1;
        image.offsetX = GsonHelper.getAsInt(json, "x", 0);
        image.offsetY = GsonHelper.getAsInt(json, "y", 0);
        image.opacity = Math.max(0, Math.min(1, GsonHelper.getAsFloat(json, "opacity", 1)));
        image.frames = Math.max(1, GsonHelper.getAsInt(json, "frames", 1));
        image.frameTime = Math.max(1, GsonHelper.getAsInt(json, "frametime", 1));
        image.available = true;
    }

    /** Hides or shows every picture at once, with a message above the hotbar. Saved, so it lasts. */
    public static void toggleShown() {
        DashboardConfig config = DashboardConfig.get();
        config.showImages = !config.showImages;
        DashboardConfig.save();
        Compat.actionBar(Compat.translate(
                config.showImages ? "dashboard.message.images_shown" : "dashboard.message.images_hidden"));
    }

    /** The editor still shows them, so they can be arranged while toggled off. */
    private static boolean areShown() {
        return DashboardConfig.get().showImages || HudEnv.editorOpen.getAsBoolean();
    }

    public static boolean isImage(HudElement element) {
        return IMAGES.containsKey(element.getId());
    }

    /** The shown picture under the mouse, or null. The last one wins, since it is drawn on top. */
    public static HudElement findShownImageAt(int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (!areShown()) {
            return null;
        }
        HudElement found = null;
        for (ImageElement image : IMAGES.values()) {
            if (image.available && HudLayout.isVisible(image.element)
                    && HudLayout.getBounds(image.element, screenWidth, screenHeight).contains(mouseX, mouseY)) {
                found = image.element;
            }
        }
        return found;
    }

    /** Before the rest of the HUD, so every other element is drawn over the pictures. */
    static void render(Draw draw) {
        ensureLoaded();
        if (IMAGES.isEmpty() || Compat.isHudHidden() || !areShown()) {
            return;
        }
        List<ImageElement> images = new ArrayList<>(IMAGES.values());
        for (ImageElement image : images) {
            OwnElements.render(draw, image.element, image::draw);
        }
    }
}
