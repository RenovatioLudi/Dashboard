package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.infotext.InfoTags;
import gtnhqol.dashboard.mixin.BiomeAccessor;
import gtnhqol.dashboard.mixin.ConnectionAccessor;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif

/** Minecraft's own values, as minecraft: tags. */
final class VanillaInfoTags {

    private static final int TICKS_PER_DAY = 24000;
    private static final int DAYS_PER_YEAR = 365;
    private static final int TICKS_PER_SECOND = 20;
    /** Minecraft's own numbers for slime chunks: 1 in 10 chunks, picked by this seed. */
    private static final long SLIME_SEED = 987234911L;
    private static final int SLIME_CHANCE = 10;
    private static final float SNOW_TEMPERATURE = 0.15F;
    private static final int FULL_AIR = 300;
    private static final int AIR_BUBBLES = 10;
    private static final int STORAGE_SLOTS = 36;
    private static final EquipmentSlot[] ARMOR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET };
    private static final String[] ARMOR_NAMES = { "helmet", "chestplate", "leggings", "boots" };
    private static final DateTimeFormatter REAL_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter REAL_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final long BYTES_PER_MB = 1024 * 1024;

    private static ClientPacketListener connection;
    private static long joinedAt = System.currentTimeMillis();
    /** The biome's climate has no getter for its rainfall. */
    private static Field climate;

    private VanillaInfoTags() {
    }

    static void register() {
        player("x", "position", 1, player -> Mth.floor(player.getX()));
        player("y", "position", 1, player -> Mth.floor(player.getY()));
        player("z", "position", 1, player -> Mth.floor(player.getZ()));
        player("chunk_x", "position", 1, player -> Mth.floor(player.getX()) >> 4);
        player("chunk_z", "position", 1, player -> Mth.floor(player.getZ()) >> 4);
        player("exact_x", "position", 1, player -> player.getX());
        player("exact_y", "position", 1, player -> player.getY());
        player("exact_z", "position", 1, player -> player.getZ());
        player("in_chunk_x", "position", 1, player -> Mth.floor(player.getX()) & 15);
        player("in_chunk_z", "position", 1, player -> Mth.floor(player.getZ()) & 15);
        player("yaw", "position", 1, player -> Mth.wrapDegrees(player.getYRot()));
        player("pitch", "position", 1, player -> player.getXRot());
        player("facing", "position", 1, player -> player.getDirection().getName());
        player("speed", "position", 2, VanillaInfoTags::getSpeed);

        player("biome", "world", 10, VanillaInfoTags::getBiomeName);
        player("biome_id", "world", 10, VanillaInfoTags::getBiomeId);
        player("dimension", "world", 20, VanillaInfoTags::getDimensionName);
        player("dimension_id", "world", 20, VanillaInfoTags::getDimensionId);
        player("difficulty", "world", 20,
                player -> level(player).getDifficulty().name().toLowerCase(Locale.ROOT));
        player("light", "world", 5, player -> level(player).getBrightness(LightLayer.BLOCK, player.blockPosition()));
        player("sky_light", "world", 5,
                player -> level(player).getBrightness(LightLayer.SKY, player.blockPosition()));
        player("weather", "world", 20,
                player -> level(player).isThundering() ? "thunder" : level(player).isRaining() ? "rain" : "clear");
        player("moon_phase", "world", 20, VanillaInfoTags::getMoonPhase);
        player("moon_name", "world", 20,
                player -> Compat.translate("dashboard.info_text.moon." + getMoonPhase(player)));
        player("temperature", "world", 10, VanillaInfoTags::getTemperature);
        player("rainfall", "world", 10, VanillaInfoTags::getRainfall);
        player("can_snow", "world", 10, player -> biome(player).value().hasPrecipitation()
                && getTemperature(player) < SNOW_TEMPERATURE);
        player("slime_chunk", "world", 20, VanillaInfoTags::isSlimeChunk);

        player("look_block", "look", 2, player -> {
            ItemStack block = getLookedBlock(player);
            return block != null ? block.getHoverName().getString() : "";
        });
        player("look_block_id", "look", 2, player -> getItemId(getLookedBlock(player)));
        player("look_distance", "look", 2, VanillaInfoTags::getLookDistance);
        player("look_light", "look", 5, player -> getLookLight(player, LightLayer.BLOCK));
        player("look_sky_light", "look", 5, player -> getLookLight(player, LightLayer.SKY));

        player("day", "time", 20, player -> getDayTime(player) / TICKS_PER_DAY);
        player("day_time", "time", 1, player -> getDayTime(player) % TICKS_PER_DAY);
        player("is_day", "time", 10, VanillaInfoTags::isDay);
        player("is_night", "time", 10, player -> !isDay(player));
        player("year", "time", 20, player -> getDayTime(player) / TICKS_PER_DAY / DAYS_PER_YEAR + 1);
        player("time_24", "time", 10, player -> getTimeOfDay(getDayTime(player), false));
        player("time_12", "time", 10, player -> getTimeOfDay(getDayTime(player), true));
        InfoTags.register("minecraft:real_time", "time", 20, () -> LocalTime.now().format(REAL_TIME));
        InfoTags.register("minecraft:real_date", "time", 100, () -> LocalDate.now().format(REAL_DATE));
        InfoTags.register("minecraft:real_day_of_week", "time", 100,
                () -> LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        player("play_time", "time", 20, player -> (System.currentTimeMillis() - joinedAt) / 1000);

        player("health", "player", 2, player -> player.getHealth());
        player("max_health", "player", 2, player -> player.getMaxHealth());
        player("food", "player", 2, player -> player.getFoodData().getFoodLevel());
        player("saturation", "player", 2, player -> player.getFoodData().getSaturationLevel());
        player("absorption", "player", 2, player -> player.getAbsorptionAmount());
        // Counted like Minecraft's own air bar: 10 when full
        player("air", "player", 2, player -> Math.max(0,
                Mth.ceil((player.getAirSupply() - 2) * AIR_BUBBLES / (double) FULL_AIR)));
        player("armor", "player", 5, player -> player.getArmorValue());
        player("xp_level", "player", 5, player -> player.experienceLevel);
        player("xp_total", "player", 5, player -> player.totalExperience);
        player("xp_progress", "player", 5, player -> player.experienceProgress);
        player("gamemode", "player", 20, player -> Minecraft.getInstance().gameMode.getPlayerMode().getName());
        InfoTags.register("minecraft:username", "player", 200, () -> Minecraft.getInstance().getUser().getName());

        player("sneaking", "movement", 1, player -> player.isShiftKeyDown());
        player("sprinting", "movement", 1, player -> player.isSprinting());
        player("flying", "movement", 1, player -> player.getAbilities().flying);
        player("on_ground", "movement", 1, player -> player.onGround());
        player("in_water", "movement", 1, player -> player.isInWater());
        player("riding", "movement", 1, player -> player.isPassenger());
        player("mount_name", "movement", 5, player -> {
            Entity mount = player.getVehicle();
            return mount != null ? mount.getName().getString() : "";
        });
        // What you ride when it has health, like a horse. 0 on foot or in a minecart
        player("mount_health", "movement", 2,
                player -> player.getVehicle() instanceof LivingEntity mount ? mount.getHealth() : 0);
        player("mount_max_health", "movement", 2,
                player -> player.getVehicle() instanceof LivingEntity mount ? mount.getMaxHealth() : 0);

        player("held_name", "held", 2, player -> {
            ItemStack held = player.getMainHandItem();
            return held.isEmpty() ? "" : held.getHoverName().getString();
        });
        player("held_id", "held", 2, player -> getItemId(player.getMainHandItem()));
        player("held_count", "held", 2, player -> player.getMainHandItem().getCount());
        player("held_total", "held", 5, VanillaInfoTags::getHeldTotal);
        player("held_durability", "held", 2, player -> getDurability(player.getMainHandItem()));
        player("held_max_durability", "held", 2, player -> getMaxDurability(player.getMainHandItem()));

        for (int i = 0; i < ARMOR.length; i++) {
            EquipmentSlot slot = ARMOR[i];
            player(ARMOR_NAMES[i] + "_durability", "armor", 5,
                    player -> getDurability(player.getItemBySlot(slot)));
            player(ARMOR_NAMES[i] + "_max_durability", "armor", 5,
                    player -> getMaxDurability(player.getItemBySlot(slot)));
        }

        player("free_slots", "inventory", 5, VanillaInfoTags::getFreeSlots);
        //#if <=1.21.1
        player("hotbar_slot", "inventory", 1, player -> player.getInventory().selected + 1);
        //#else
        player("hotbar_slot", "inventory", 1, player -> player.getInventory().getSelectedSlot() + 1);
        //#endif

        InfoTags.register("minecraft:fps", "debug", 20, () -> Minecraft.getInstance().getFps());
        InfoTags.register("minecraft:memory_used", "debug", 20, () -> {
            Runtime runtime = Runtime.getRuntime();
            return (runtime.totalMemory() - runtime.freeMemory()) / BYTES_PER_MB;
        });
        InfoTags.register("minecraft:memory_max", "debug", 200,
                () -> Runtime.getRuntime().maxMemory() / BYTES_PER_MB);
        player("entities", "debug", 20, player -> Minecraft.getInstance().level.getEntityCount());

        player("server_name", "server", 100, player -> getServerName());
        player("server_address", "server", 100, player -> {
            ServerData server = getServer();
            return server != null ? server.ip : "";
        });
        player("ping", "server", 20, player -> {
            PlayerInfo info = player.connection.getPlayerInfo(player.getUUID());
            return info != null ? info.getLatency() : null;
        });
        player("players", "server", 20, player -> player.connection.getOnlinePlayers().size());
        player("view_distance", "server", 100,
                player -> ((ConnectionAccessor) player.connection).dashboard$serverChunkRadius());
    }

    /** Only known in a world, so null outside one. Without a group it works, but is left out of the Tags box. */
    static void player(String name, String group, int refreshTicks, Function<LocalPlayer, Object> value) {
        InfoTags.register("minecraft:" + name, group, refreshTicks, () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.player != null && mc.level != null ? value.apply(mc.player) : null;
        });
    }

    /** Called every client tick, to count the play time from joining a world or server. */
    static void tick() {
        ClientPacketListener current = Minecraft.getInstance().getConnection();
        if (current != connection) {
            connection = current;
            joinedAt = System.currentTimeMillis();
        }
    }

    /** The player is always in the client's level, whose name for it differs between versions. */
    private static Level level(LocalPlayer player) {
        return Minecraft.getInstance().level;
    }

    private static long getDayTime(LocalPlayer player) {
        //#if <=1.21.1
        return level(player).getDayTime();
        //#else
        return level(player).getOverworldClockTime();
        //#endif
    }

    private static boolean isDay(LocalPlayer player) {
        //#if <=1.21.1
        return level(player).isDay();
        //#else
        return level(player).isBrightOutside();
        //#endif
    }

    private static int getMoonPhase(LocalPlayer player) {
        return (int) Math.floorMod(getDayTime(player) / TICKS_PER_DAY, 8L);
    }

    private static String getTimeOfDay(long worldTime, boolean twelveHours) {
        int ticks = (int) (worldTime % TICKS_PER_DAY);
        int hours = (ticks / 1000 + 6) % 24;
        int minutes = ticks % 1000 * 60 / 1000;
        if (!twelveHours) {
            return String.format("%02d:%02d", hours, minutes);
        }
        int shownHours = hours % 12 == 0 ? 12 : hours % 12;
        return String.format("%02d:%02d %s", shownHours, minutes, hours < 12 ? "AM" : "PM");
    }

    private static Holder<Biome> biome(LocalPlayer player) {
        return level(player).getBiome(player.blockPosition());
    }

    /** Null for a biome without an id. */
    private static String getBiomeId(LocalPlayer player) {
        //#if <=1.21.1
        return biome(player).unwrapKey().map(key -> key.location().toString()).orElse(null);
        //#else
        return biome(player).unwrapKey().map(key -> key.identifier().toString()).orElse(null);
        //#endif
    }

    private static String getBiomeName(LocalPlayer player) {
        String id = getBiomeId(player);
        if (id == null) {
            return null;
        }
        String key = "biome." + id.replace(':', '.').replace('/', '.');
        String name = Compat.translate(key);
        return name.equals(key) ? titled(id.substring(id.indexOf(':') + 1)) : name;
    }

    private static String getDimensionKey(LocalPlayer player) {
        //#if <=1.21.1
        ResourceLocation id = level(player).dimension().location();
        //#else
        Identifier id = level(player).dimension().identifier();
        //#endif
        return id.toString();
    }

    /** Like 1.7.10's names: Overworld, Nether and The End. */
    private static String getDimensionName(LocalPlayer player) {
        String id = getDimensionKey(player);
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "The End";
            default -> titled(id.substring(id.indexOf(':') + 1));
        };
    }

    /** 1.7.10's numbers for its own dimensions, the id for others. */
    private static Object getDimensionId(LocalPlayer player) {
        String id = getDimensionKey(player);
        return switch (id) {
            case "minecraft:overworld" -> 0;
            case "minecraft:the_nether" -> -1;
            case "minecraft:the_end" -> 1;
            default -> id;
        };
    }

    /** some_place/deep as Some Place Deep. */
    private static String titled(String path) {
        StringBuilder name = new StringBuilder();
        for (String word : path.split("[_/]")) {
            if (!word.isEmpty()) {
                name.append(name.length() > 0 ? " " : "").append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1));
            }
        }
        return name.toString();
    }

    private static float getTemperature(LocalPlayer player) {
        BiomeAccessor biome = (BiomeAccessor) (Object) biome(player).value();
        //#if <=1.21.1
        return biome.dashboard$getTemperature(player.blockPosition());
        //#else
        return biome.dashboard$getTemperature(player.blockPosition(), level(player).getSeaLevel());
        //#endif
    }

    /**
     * The downfall of the biome's climate, found by its shape since its names differ between loaders. Null when it can
     * not be read.
     */
    private static Object getRainfall(LocalPlayer player) {
        try {
            Biome biome = biome(player).value();
            if (climate == null) {
                for (Field field : Biome.class.getDeclaredFields()) {
                    if (field.getType().isRecord() && downfall(field.getType()) != null) {
                        field.setAccessible(true);
                        climate = field;
                        break;
                    }
                }
            }
            if (climate == null) {
                return null;
            }
            Object settings = climate.get(biome);
            RecordComponent downfall = downfall(settings.getClass());
            downfall.getAccessor().setAccessible(true);
            return downfall.getAccessor().invoke(settings);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** The second float of the record (the first is the temperature), or null when it is not the climate. */
    private static RecordComponent downfall(Class<?> type) {
        RecordComponent[] components = type.getRecordComponents();
        boolean climateShape = components != null && components.length == 4
                && components[0].getType() == boolean.class && components[1].getType() == float.class
                && components[3].getType() == float.class;
        return climateShape ? components[3] : null;
    }

    private static BlockHitResult getLook() {
        HitResult look = Minecraft.getInstance().hitResult;
        return look instanceof BlockHitResult block && look.getType() == HitResult.Type.BLOCK ? block : null;
    }

    /**
     * The block you look at as the item middle click would give, so mod blocks get their real name. Null while not
     * looking at a block, or when that block has no item.
     */
    private static ItemStack getLookedBlock(LocalPlayer player) {
        BlockHitResult look = getLook();
        if (look == null) {
            return null;
        }
        BlockPos pos = look.getBlockPos();
        BlockState state = level(player).getBlockState(pos);
        ItemStack stack;
        try {
            //#if 1.20.1
            stack = state.getBlock().getCloneItemStack(level(player), pos, state);
            //#elif 1.21.1
            stack = state.getBlock().getCloneItemStack(level(player), pos, state);
            //#else
            stack = state.getCloneItemStack(level(player), pos, false);
            //#endif
        } catch (RuntimeException e) {
            // Some mods' blocks throw here, they still get a plain name
            stack = new ItemStack(state.getBlock().asItem());
        }
        return stack.isEmpty() ? null : stack;
    }

    /** From your eyes to the spot you look at, null while not looking at a block. */
    private static Object getLookDistance(LocalPlayer player) {
        BlockHitResult look = getLook();
        return look != null ? look.getLocation().distanceTo(player.getEyePosition()) : null;
    }

    /**
     * In the space next to the side you look at, since a solid block's own light is always 0. Null while not looking
     * at a block.
     */
    private static Object getLookLight(LocalPlayer player, LightLayer type) {
        BlockHitResult look = getLook();
        return look != null
                ? level(player).getBrightness(type, look.getBlockPos().relative(look.getDirection()))
                : null;
    }

    /** Written like an icon wants it, like minecraft:clock. Empty without an item. */
    private static String getItemId(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Only in singleplayer, where the seed is known, so null on servers. */
    private static Boolean isSlimeChunk(LocalPlayer player) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            return null;
        }
        return WorldgenRandom.seedSlimeChunk(Mth.floor(player.getX()) >> 4, Mth.floor(player.getZ()) >> 4,
                server.overworld().getSeed(), SLIME_SEED).nextInt(SLIME_CHANCE) == 0;
    }

    /** Blocks per second, from how far you moved in the last tick. */
    private static double getSpeed(LocalPlayer player) {
        double x = player.getX() - player.xo;
        double y = player.getY() - player.yo;
        double z = player.getZ() - player.zo;
        return Math.sqrt(x * x + y * y + z * z) * TICKS_PER_SECOND;
    }

    /** Uses left, null for no item or one without durability. */
    private static Object getDurability(ItemStack stack) {
        return stack.isDamageableItem() ? stack.getMaxDamage() - stack.getDamageValue() : null;
    }

    private static Object getMaxDurability(ItemStack stack) {
        return stack.isDamageableItem() ? stack.getMaxDamage() : null;
    }

    /** All items like the held one in your inventory, the held stack included. 0 with an empty hand. */
    private static int getHeldTotal(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            //#if 1.20.1
            if (ItemStack.isSameItemSameTags(stack, held)) {
            //#else
            if (ItemStack.isSameItemSameComponents(stack, held)) {
            //#endif
                total += stack.getCount();
            }
        }
        return total;
    }

    /** Empty slots in your inventory and hotbar, armor left out. */
    private static int getFreeSlots(LocalPlayer player) {
        int free = 0;
        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                free++;
            }
        }
        return free;
    }

    /** The server you joined from the server list, null in singleplayer. */
    private static ServerData getServer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getSingleplayerServer() == null ? mc.getCurrentServer() : null;
    }

    /** The name from your server list, or the world's name in singleplayer. */
    private static String getServerName() {
        IntegratedServer world = Minecraft.getInstance().getSingleplayerServer();
        if (world != null) {
            return world.getWorldData().getLevelName();
        }
        ServerData server = getServer();
        return server != null ? server.name : "";
    }
}
