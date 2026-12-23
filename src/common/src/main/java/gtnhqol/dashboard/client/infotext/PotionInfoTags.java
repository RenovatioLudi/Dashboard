package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.client.StatusEffects;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.hud.EffectMath;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif

/**
 * The effects on you, as minecraft: tags. Every effect gets its time and level by name, like {speed_time}. Only the
 * examples are listed in the Tags box, since mods add many effects.
 */
final class PotionInfoTags {

    private static final String GROUP = "potions";
    private static final int REFRESH_TICKS = 5;
    private static final int TICKS_PER_SECOND = 20;
    /** The most 1.7.10 told the client, so an infinite effect passes {if speed_time > 0}. */
    private static final int INFINITE_TICKS = 32767;
    /** The effect listed as the example in the Tags box. */
    private static final String EXAMPLE = "minecraft:speed";
    /** By the name its tags use, and by id. */
    private static final Map<String, MobEffect> BY_NAME = new HashMap<>();

    private PotionInfoTags() {
    }

    /** By the name its tags use, like speed, or by its id. Null when there is no such effect. */
    static MobEffect findEffect(String nameOrId) {
        return BY_NAME.get(nameOrId);
    }

    /** After every mod's effects are in. */
    static void register() {
        VanillaInfoTags.player("potion_count", GROUP, REFRESH_TICKS, player -> player.getActiveEffects().size());
        VanillaInfoTags.player("potions", GROUP, REFRESH_TICKS, player -> getList(player, false));
        VanillaInfoTags.player("potion_ids", GROUP, REFRESH_TICKS, player -> getList(player, true));
        // Minecraft's effects first, so they get the plain names
        for (boolean vanilla : new boolean[] { true, false }) {
            for (MobEffect effect : BuiltInRegistries.MOB_EFFECT) {
                //#if <=1.21.1
                ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
                //#else
                Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
                //#endif
                if (id == null || id.getNamespace().equals("minecraft") != vanilla) {
                    continue;
                }
                // With its mod's name in front when the plain name is taken
                String name = id.getPath().replaceAll("[^a-z0-9]+", "_");
                if (BY_NAME.containsKey(name)) {
                    name = id.getNamespace().replaceAll("[^a-z0-9]+", "_") + "_" + name;
                }
                BY_NAME.put(name, effect);
                BY_NAME.put(id.toString(), effect);
                registerEffect(name, id.toString(), id.toString().equals(EXAMPLE) ? GROUP : null);
            }
        }
    }

    private static void registerEffect(String name, String id, String group) {
        VanillaInfoTags.player(name + "_time", group, REFRESH_TICKS,
                player -> getEffect(player, id,
                        effect -> (effect.isInfiniteDuration() ? INFINITE_TICKS : effect.getDuration())
                                / TICKS_PER_SECOND));
        VanillaInfoTags.player(name + "_level", group, REFRESH_TICKS,
                player -> getEffect(player, id, effect -> effect.getAmplifier() + 1));
    }

    private static MobEffect type(MobEffectInstance instance) {
        //#if 1.20.1
        return instance.getEffect();
        //#else
        return instance.getEffect().value();
        //#endif
    }

    /** 0 while the effect is not on you, so ifs like {if speed_time > 0} work. */
    private static int getEffect(LocalPlayer player, String id, ToIntFunction<MobEffectInstance> value) {
        MobEffect wanted = BY_NAME.get(id);
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (type(instance) == wanted) {
                return value.applyAsInt(instance);
            }
        }
        return 0;
    }

    /** Like "Speed II 1:30, Haste 0:45", or with ids like "Speed (minecraft:speed)". */
    private static String getList(LocalPlayer player, boolean ids) {
        List<String> shown = new ArrayList<>();
        for (MobEffectInstance instance : StatusEffects.activeEffects(player)) {
            MobEffect type = type(instance);
            String name = type.getDisplayName().getString();
            if (ids) {
                shown.add(name + " (" + BuiltInRegistries.MOB_EFFECT.getKey(type) + ")");
                continue;
            }
            int level = instance.getAmplifier() + 1;
            String levelText = level > 1 ? " " + EffectMath.roman(level) : "";
            String time = instance.isInfiniteDuration() ? Compat.translate("dashboard.status_effects.infinite")
                    : EffectMath.time(instance.getDuration());
            shown.add(name + levelText + " " + time);
        }
        return String.join(", ", shown);
    }
}
