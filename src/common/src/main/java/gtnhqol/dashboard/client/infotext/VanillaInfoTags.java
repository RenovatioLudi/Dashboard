package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.mixin.FoodDataAccessor;
import gtnhqol.dashboard.infotext.InfoTags;
import gtnhqol.dashboard.mixin.BiomeAccessor;
import gtnhqol.dashboard.mixin.ConnectionAccessor;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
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
    private static final int TICKS_PER_HOUR = 1000;
    private static final int MAX_LIGHT = 15;
    /** What Minecraft's push and ground friction make of a speed of 1, in blocks per tick. */
    private static final double BLOCKS_PER_SPEED = 0.98 / (1 - 0.546);
    private static final double JUMP_GRAVITY = 0.08;
    private static final double JUMP_DRAG = 0.98;
    /** From a player's yaw 0, which looks south, turning right. */
    private static final String[] FINE_DIRECTIONS = { "south", "south_west", "west", "north_west", "north",
            "north_east", "east", "south_east" };
    private static final Set<String> HORSES = Set.of("minecraft:horse", "minecraft:donkey", "minecraft:mule",
            "minecraft:skeleton_horse", "minecraft:zombie_horse");
    private static final DateTimeFormatter REAL_TIME_12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    /** AppleSkin sends the exhaustion Minecraft keeps on the server. */
    static boolean appleSkin;
    private static ItemStack lookedBlock;
    private static int lookedBlockTick = -1;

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
        player("eye_y", "position", 1, player -> player.getEyeY());
        player("in_chunk_x", "position", 1, player -> Mth.floor(player.getX()) & 15);
        player("in_chunk_z", "position", 1, player -> Mth.floor(player.getZ()) & 15);
        player("yaw", "position", 1, player -> Mth.wrapDegrees(player.getYRot()));
        player("pitch", "position", 1, player -> player.getXRot());
        player("facing", "position", 1, VanillaInfoTags::getFacing);
        player("fine_facing", "position", 1, VanillaInfoTags::getFineFacing);
        player("facing_name", "position", 1, player -> direction(getFacing(player)));
        player("fine_facing_name", "position", 1, player -> direction(getFineFacing(player)));
        player("facing_short", "position", 1, player -> direction("short." + getFacing(player)));
        player("fine_facing_short", "position", 1, player -> direction("short." + getFineFacing(player)));
        player("compass", "position", 1, VanillaInfoTags::getCompass);
        player("speed", "position", 2, VanillaInfoTags::getSpeed);
        player("horizontal_speed", "position", 2,
                player -> perSecond(Math.hypot(player.getX() - player.xo, player.getZ() - player.zo)));
        player("speed_x", "position", 2, player -> perSecond(Math.abs(player.getX() - player.xo)));
        player("speed_y", "position", 2, player -> perSecond(Math.abs(player.getY() - player.yo)));
        player("speed_z", "position", 2, player -> perSecond(Math.abs(player.getZ() - player.zo)));

        player("biome", "world", 10, VanillaInfoTags::getBiomeName);
        player("biome_id", "world", 10, VanillaInfoTags::getBiomeId);
        player("dimension", "world", 20, VanillaInfoTags::getDimensionName);
        player("dimension_id", "world", 20, VanillaInfoTags::getDimensionId);
        player("difficulty", "world", 20,
                player -> level(player).getDifficulty().name().toLowerCase(Locale.ROOT));
        player("difficulty_id", "world", 20, player -> level(player).getDifficulty().getId());
        player("hardcore", "world", 20, player -> Minecraft.getInstance().level.getLevelData().isHardcore());
        player("light", "world", 5, player -> getLight(player, LightLayer.BLOCK, false));
        player("sky_light", "world", 5, player -> getLight(player, LightLayer.SKY, false));
        player("sun_light", "world", 5, player -> getSunLight(player, false));
        player("total_light", "world", 5, player -> getTotalLight(player, false));
        player("head_light", "world", 5, player -> getLight(player, LightLayer.BLOCK, true));
        player("head_sun_light", "world", 5, player -> getSunLight(player, true));
        player("head_total_light", "world", 5, player -> getTotalLight(player, true));
        player("weather", "world", 20,
                player -> level(player).isThundering() ? "thunder" : level(player).isRaining() ? "rain" : "clear");
        player("raining", "world", 10, player -> level(player).isRaining()
                && biome(player).value().hasPrecipitation() && !canSnow(player));
        player("snowing", "world", 10, player -> level(player).isRaining() && canSnow(player));
        player("thundering", "world", 10,
                player -> level(player).isThundering() && biome(player).value().hasPrecipitation());
        player("moon_phase", "world", 20, VanillaInfoTags::getMoonPhase);
        player("moon_name", "world", 20,
                player -> Compat.translate("dashboard.info_text.moon." + getMoonPhase(player)));
        player("temperature", "world", 10, VanillaInfoTags::getTemperature);
        player("biome_temperature", "world", 10, player -> biome(player).value().getBaseTemperature());
        player("rainfall", "world", 10, VanillaInfoTags::getRainfall);
        player("can_snow", "world", 10, VanillaInfoTags::canSnow);
        player("slime_chunk", "world", 20, VanillaInfoTags::isSlimeChunk);

        player("look_block", "look", 2, player -> {
            ItemStack block = getLookedBlock(player);
            return block != null ? block.getHoverName().getString() : "";
        });
        player("look_block_id", "look", 2, player -> getItemId(getLookedBlock(player)));
        player("look_distance", "look", 2, VanillaInfoTags::getLookDistance);
        player("look_light", "look", 5, player -> getLookLight(player, LightLayer.BLOCK));
        player("look_sky_light", "look", 5, player -> getLookLight(player, LightLayer.SKY));
        player("look_name", "look", 2, VanillaInfoTags::getLookName);
        player("look_id", "look", 2, VanillaInfoTags::getLookId);
        player("look_number_id", "look", 2, VanillaInfoTags::getLookNumberId);
        player("look_meta", "look", 2, VanillaInfoTags::getLookMeta);
        // Comparators keep their output on the server, so it does not count
        player("look_power", "look", 2, player -> {
            BlockHitResult look = getLook();
            return look != null ? level(player).getBestNeighborSignal(look.getBlockPos()) : 0;
        });
        player("look_strong_power", "look", 2, player -> {
            BlockHitResult look = getLook();
            return look != null ? level(player).getDirectSignalTo(look.getBlockPos()) : 0;
        });
        player("look_power_out", "look", 2, VanillaInfoTags::getStrongPowerOut);

        player("day", "time", 20, player -> getDayTime(player) / TICKS_PER_DAY);
        player("day_time", "time", 1, player -> getDayTime(player) % TICKS_PER_DAY);
        player("is_day", "time", 10, VanillaInfoTags::isDay);
        player("is_night", "time", 10, player -> !isDay(player));
        player("year", "time", 20, player -> getDayTime(player) / TICKS_PER_DAY / DAYS_PER_YEAR + 1);
        player("time_24", "time", 10, player -> getTimeOfDay(getDayTime(player), false));
        player("time_12", "time", 10, player -> getTimeOfDay(getDayTime(player), true));
        player("hour", "time", 10, player -> getHour(getDayTime(player)));
        player("minute", "time", 10, player -> getMinute(getDayTime(player)));
        player("world_age", "time", 20, player -> level(player).getGameTime() / TICKS_PER_SECOND);
        InfoTags.register("minecraft:real_time", "time", 20, () -> LocalTime.now().format(REAL_TIME));
        InfoTags.register("minecraft:real_time_12", "time", 20, () -> LocalTime.now().format(REAL_TIME_12));
        InfoTags.register("minecraft:real_date", "time", 100, () -> LocalDate.now().format(REAL_DATE));
        InfoTags.register("minecraft:real_day_of_week", "time", 100,
                () -> LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        player("play_time", "time", 20, player -> (System.currentTimeMillis() - joinedAt) / 1000);

        player("health", "player", 2, player -> player.getHealth());
        player("max_health", "player", 2, player -> player.getMaxHealth());
        player("food", "player", 2, player -> player.getFoodData().getFoodLevel());
        player("saturation", "player", 2, player -> player.getFoodData().getSaturationLevel());
        player("exhaustion", "player", 2, player -> appleSkin
                ? ((FoodDataAccessor) player.getFoodData()).dashboard$exhaustion() : null);
        player("absorption", "player", 2, player -> player.getAbsorptionAmount());
        // Counted like Minecraft's own air bar: 10 when full
        player("air", "player", 2, player -> Math.max(0,
                Mth.ceil((player.getAirSupply() - 2) * AIR_BUBBLES / (double) FULL_AIR)));
        player("air_ticks", "player", 2, player -> player.getAirSupply());
        player("armor", "player", 5, player -> player.getArmorValue());
        player("xp_level", "player", 5, player -> player.experienceLevel);
        player("xp_total", "player", 5, player -> player.totalExperience);
        player("xp_progress", "player", 5, player -> player.experienceProgress);
        player("xp_this_level", "player", 5, VanillaInfoTags::getXpThisLevel);
        player("xp_until_next", "player", 5,
                player -> player.getXpNeededForNextLevel() - getXpThisLevel(player));
        player("xp_cap", "player", 5, player -> player.getXpNeededForNextLevel());
        player("score", "player", 5, player -> player.getScore());
        player("alive", "player", 2, player -> player.isAlive());
        player("burning", "player", 2, player -> player.isOnFire());
        player("wet", "player", 2, player -> player.isInWaterOrRain());
        player("eating", "player", 2, VanillaInfoTags::isEating);
        player("invisible", "player", 2, player -> player.isInvisible());
        player("invulnerable", "player", 5, player -> player.getAbilities().invulnerable);
        player("gamemode", "player", 20, player -> {
            String mode = Minecraft.getInstance().gameMode.getPlayerMode().getName();
            return Character.toUpperCase(mode.charAt(0)) + mode.substring(1);
        });
        player("gamemode_id", "player", 20,
                player -> Minecraft.getInstance().gameMode.getPlayerMode().getId());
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

        player("riding_horse", "movement", 2, player -> getHorse(player) != null);
        player("mount_speed", "movement", 5, VanillaInfoTags::getHorseSpeed);
        player("mount_jump", "movement", 5, VanillaInfoTags::getHorseJump);

        item("held", "held", 2, player -> player.getMainHandItem());
        player("held_count", "held", 2, player -> player.getMainHandItem().getCount());
        player("held_total", "held", 5, VanillaInfoTags::getHeldTotal);

        for (int i = 0; i < ARMOR.length; i++) {
            EquipmentSlot slot = ARMOR[i];
            item(ARMOR_NAMES[i], "armor", 5, player -> player.getItemBySlot(slot));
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
        InfoTags.register("minecraft:memory_allocated", "debug", 20,
                () -> Runtime.getRuntime().totalMemory() / BYTES_PER_MB);
        InfoTags.register("minecraft:resource_pack", "debug", 100, VanillaInfoTags::getResourcePack);
        player("entities", "debug", 20, player -> Minecraft.getInstance().level.getEntityCount());
        InfoTags.register("minecraft:entities_rendered", "debug", 20, VanillaInfoTags::getRenderedEntities);
        player("loaded_chunks", "debug", 20,
                player -> Minecraft.getInstance().level.getChunkSource().getLoadedChunksCount());

        player("server_name", "server", 100, player -> getServerName());
        player("server_address", "server", 100, player -> {
            ServerData server = getServer();
            return server != null ? server.ip : "";
        });
        player("server_ip", "server", 100, player -> {
            InetSocketAddress server = getConnectedAddress(player);
            return server != null && server.getAddress() != null ? server.getAddress().getHostAddress() : "";
        });
        player("server_port", "server", 100, player -> {
            InetSocketAddress server = getConnectedAddress(player);
            return server != null ? server.getPort() : "";
        });
        player("ping", "server", 20, VanillaInfoTags::getPing);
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

    /** The tags every item has, starting with its name, like held_id. */
    private static void item(String name, String group, int refreshTicks, Function<LocalPlayer, ItemStack> item) {
        player(name + "_name", group, refreshTicks, player -> {
            ItemStack stack = item.apply(player);
            return stack.isEmpty() ? "" : stack.getHoverName().getString();
        });
        player(name + "_id", group, refreshTicks, player -> getItemId(item.apply(player)));
        player(name + "_number_id", group, refreshTicks, player -> {
            ItemStack stack = item.apply(player);
            return stack.isEmpty() ? 0 : BuiltInRegistries.ITEM.getId(stack.getItem());
        });
        // 1.7.10's variant number. On a tool or armor it was the wear, other variants are their own items now
        player(name + "_meta", group, refreshTicks, player -> item.apply(player).getDamageValue());
        player(name + "_durability", group, refreshTicks, player -> getDurability(item.apply(player)));
        player(name + "_max_durability", group, refreshTicks, player -> getMaxDurability(item.apply(player)));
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
        return !level(player).dimensionType().hasFixedTime() && getSkyDarken(level(player)) < 4;
        //#else
        return level(player).isBrightOutside();
        //#endif
    }

    /** 0 to 23. Minecraft's day starts at 6 in the morning. */
    private static int getHour(long worldTime) {
        return (int) (worldTime % TICKS_PER_DAY / TICKS_PER_HOUR + 6) % 24;
    }

    private static int getMinute(long worldTime) {
        return (int) (worldTime % TICKS_PER_HOUR * 60 / TICKS_PER_HOUR);
    }

    private static boolean canSnow(LocalPlayer player) {
        return biome(player).value().hasPrecipitation() && getTemperature(player) < SNOW_TEMPERATURE;
    }

    /** At your feet, or at your eyes. */
    private static int getLight(LocalPlayer player, LightLayer type, boolean atHead) {
        BlockPos pos = atHead ? BlockPos.containing(player.getX(), player.getEyeY(), player.getZ())
                : player.blockPosition();
        return level(player).getBrightness(type, pos);
    }

    /** Sky light as it is right now, darker at night and in rain. */
    private static int getSunLight(LocalPlayer player, boolean atHead) {
        return Math.max(0, Math.min(MAX_LIGHT,
                getLight(player, LightLayer.SKY, atHead) - getSkyDarken(level(player))));
    }

    /** How much darker the sky makes its light: 0 by day, more at night and in rain. */
    private static int getSkyDarken(Level level) {
        //#if <=1.21.1
        // The client's level only works this out when it is made, so work it out like Level.updateSkyBrightness
        double rain = 1 - level.getRainLevel(1) * 5 / 16.0;
        double thunder = 1 - level.getThunderLevel(1) * 5 / 16.0;
        double sun = 0.5 + 2 * Mth.clamp((double) Mth.cos(level.getTimeOfDay(1) * ((float) Math.PI * 2)), -0.25, 0.25);
        return (int) ((1 - sun * rain * thunder) * 11);
        //#else
        return level.getSkyDarken();
        //#endif
    }

    /** The brighter of block light and sun light, like Minecraft uses for mob spawning. */
    private static int getTotalLight(LocalPlayer player, boolean atHead) {
        return Math.max(getLight(player, LightLayer.BLOCK, atHead), getSunLight(player, atHead));
    }

    private static String getFacing(LocalPlayer player) {
        return player.getDirection().getName();
    }

    /** Like {@link #getFacing}, with the four ways in between too, like north_west. */
    private static String getFineFacing(LocalPlayer player) {
        return FINE_DIRECTIONS[Mth.floor(player.getYRot() * FINE_DIRECTIONS.length / 360 + 0.5)
                & (FINE_DIRECTIONS.length - 1)];
    }

    private static String direction(String key) {
        return Compat.translate("dashboard.info_text.direction." + key);
    }

    /** The way you look in red between its neighbours. Halfway between two directions, just those. */
    private static String getCompass(LocalPlayer player) {
        int halfDirections = FINE_DIRECTIONS.length * 2;
        int step = Mth.floor(player.getYRot() * halfDirections / 360 + 0.5) & (halfDirections - 1);
        int direction = step / 2;
        String left = getShortDirection(direction - 1);
        String middle = getShortDirection(direction);
        String right = getShortDirection(direction + 1);
        if (step % 2 == 0) {
            return left + "   \u00A7c" + middle + "\u00A7r   " + right;
        }
        return String.format("   %2s   %2s   ", middle, right);
    }

    private static String getShortDirection(int index) {
        return direction("short." + FINE_DIRECTIONS[index & (FINE_DIRECTIONS.length - 1)]);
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

    /** The mob, player or other entity you look at, null while looking at a block or air. */
    private static Entity getLookedEntity() {
        return Minecraft.getInstance().hitResult instanceof EntityHitResult look ? look.getEntity() : null;
    }

    private static String getLookName(LocalPlayer player) {
        Entity entity = getLookedEntity();
        if (entity != null) {
            return entity.getName().getString();
        }
        ItemStack item = getLookedBlock(player);
        if (item != null) {
            return item.getHoverName().getString();
        }
        BlockState state = getLookedState(player);
        return state != null ? state.getBlock().getName().getString() : "";
    }

    /** Its id, like minecraft:stone or minecraft:zombie. Players have none, like in 1.7.10. */
    private static String getLookId(LocalPlayer player) {
        Entity entity = getLookedEntity();
        if (entity != null) {
            return entity instanceof Player ? ""
                    : BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        }
        BlockState state = getLookedState(player);
        return state != null ? BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString() : "";
    }

    private static int getLookNumberId(LocalPlayer player) {
        Entity entity = getLookedEntity();
        if (entity != null) {
            return entity.getId();
        }
        BlockState state = getLookedState(player);
        return state != null ? BuiltInRegistries.BLOCK.getId(state.getBlock()) : 0;
    }

    /**
     * The number a block state holds, like a crop's age or redstone dust's power, which 1.7.10 kept in the block's
     * variant number. 0 without one.
     */
    private static int getLookMeta(LocalPlayer player) {
        BlockState state = getLookedState(player);
        if (state != null) {
            for (Property<?> property : state.getProperties()) {
                if (property instanceof IntegerProperty number) {
                    return state.getValue(number);
                }
            }
        }
        return 0;
    }

    /** What the block itself powers strongly, on its strongest side. */
    private static int getStrongPowerOut(LocalPlayer player) {
        BlockHitResult look = getLook();
        int power = 0;
        if (look != null) {
            BlockPos pos = look.getBlockPos();
            BlockState state = level(player).getBlockState(pos);
            for (Direction side : Direction.values()) {
                power = Math.max(power, state.getDirectSignal(level(player), pos, side));
            }
        }
        return power;
    }

    private static BlockState getLookedState(LocalPlayer player) {
        BlockHitResult look = getLook();
        return look != null ? level(player).getBlockState(look.getBlockPos()) : null;
    }

    private static BlockHitResult getLook() {
        HitResult look = Minecraft.getInstance().hitResult;
        return look instanceof BlockHitResult block && look.getType() == HitResult.Type.BLOCK ? block : null;
    }

    /**
     * The block you look at as the item middle click would give, so mod blocks get their real name. Null while not
     * looking at a block, or when that block has no item.
     */
    static ItemStack getLookedBlock(LocalPlayer player) {
        int tick = InfoTags.tick.getAsInt();
        if (lookedBlockTick != tick) {
            lookedBlock = findLookedBlock(player);
            lookedBlockTick = tick;
        }
        return lookedBlock;
    }

    private static ItemStack findLookedBlock(LocalPlayer player) {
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

    /** Null on servers that do not send their seed. */
    private static Boolean isSlimeChunk(LocalPlayer player) {
        // Your own world's in singleplayer, else what the server sent
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        Long seed = server != null ? (Long) server.overworld().getSeed() : ServerInfoTags.getSeed();
        if (seed == null) {
            return null;
        }
        return WorldgenRandom.seedSlimeChunk(Mth.floor(player.getX()) >> 4, Mth.floor(player.getZ()) >> 4,
                seed, SLIME_SEED).nextInt(SLIME_CHANCE) == 0;
    }

    /** From blocks moved in the last tick. */
    private static double perSecond(double blocksPerTick) {
        return blocksPerTick * TICKS_PER_SECOND;
    }

    private static LivingEntity getHorse(LocalPlayer player) {
        return player.getVehicle() instanceof LivingEntity mount
                && HORSES.contains(BuiltInRegistries.ENTITY_TYPE.getKey(mount.getType()).toString()) ? mount : null;
    }

    /** Galloping on flat ground, in blocks per second. 0 when not on a horse. */
    private static double getHorseSpeed(LocalPlayer player) {
        LivingEntity horse = getHorse(player);
        return horse != null ? perSecond(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * BLOCKS_PER_SPEED) : 0;
    }

    /** How many blocks high a full jump goes, slowed down each tick like Minecraft does. 0 when not on a horse. */
    private static double getHorseJump(LocalPlayer player) {
        LivingEntity horse = getHorse(player);
        double height = 0;
        double upwards = horse != null ? horse.getAttributeValue(Attributes.JUMP_STRENGTH) : 0;
        while (upwards > 0) {
            height += upwards;
            upwards = (upwards - JUMP_GRAVITY) * JUMP_DRAG;
        }
        return height;
    }

    private static int getXpThisLevel(LocalPlayer player) {
        return Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }

    /** Drinking counts too, drawing a bow and blocking do not. */
    private static boolean isEating(LocalPlayer player) {
        if (!player.isUsingItem()) {
            return false;
        }
        String action = player.getUseItem().getUseAnimation().name();
        return action.equals("EAT") || action.equals("DRINK");
    }

    static Integer getPing(LocalPlayer player) {
        PlayerInfo info = player.connection.getPlayerInfo(player.getUUID());
        return info != null ? info.getLatency() : null;
    }

    /** The first number of F3's entity line. */
    private static Object getRenderedEntities() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        //#if >=26.4
        return mc.levelExtractor.getRenderedEntityCount();
        //#elif 26.2 26.3
        return firstNumber(mc.levelExtractor.entityStatistics());
        //#else
        return firstNumber(mc.levelRenderer.getEntityStatistics());
        //#endif
    }

    /** F3 writes the line as "E: drawn/loaded, ...". */
    private static Object firstNumber(String stats) {
        int start = stats == null ? -1 : stats.indexOf(' ') + 1;
        int end = stats == null ? -1 : stats.indexOf('/');
        try {
            return start > 0 && end > start ? Integer.parseInt(stats.substring(start, end)) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Where the connection really goes, null in singleplayer. */
    private static InetSocketAddress getConnectedAddress(LocalPlayer player) {
        SocketAddress address = player.connection.getConnection().getRemoteAddress();
        return address instanceof InetSocketAddress server ? server : null;
    }

    /** The top pack you picked, which wins over the others. Minecraft lists them from the bottom up. */
    private static String getResourcePack() {
        List<Pack> picked = new ArrayList<>(Minecraft.getInstance().getResourcePackRepository().getSelectedPacks());
        for (int i = picked.size() - 1; i >= 0; i--) {
            // NeoForge lists every mod's own pack, as mod/<id>, which is not one you picked
            if (!picked.get(i).isRequired() && !picked.get(i).getId().startsWith("mod/")) {
                return picked.get(i).getTitle().getString();
            }
        }
        return "Default";
    }

    /** Blocks per second, from how far you moved in the last tick. */
    private static double getSpeed(LocalPlayer player) {
        double x = player.getX() - player.xo;
        double y = player.getY() - player.yo;
        double z = player.getZ() - player.zo;
        return Math.sqrt(x * x + y * y + z * z) * TICKS_PER_SECOND;
    }

    /** Uses left, 0 for no item or one without durability. */
    private static int getDurability(ItemStack stack) {
        return stack.isDamageableItem() ? stack.getMaxDamage() - stack.getDamageValue() : 0;
    }

    private static int getMaxDurability(ItemStack stack) {
        return stack.isDamageableItem() ? stack.getMaxDamage() : 0;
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
