package gtnhqol.dashboard.client.infotext;

import gtnhqol.dashboard.infotext.InfoTags;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

/** The other players near you, closest first, as minecraft: tags. */
final class NearbyPlayerInfoTags {

    private static final String GROUP = "nearby_players";
    private static final int REFRESH_TICKS = 10;
    private static final int NUMBERED = 10;

    private static List<Player> nearby = new ArrayList<>();
    private static int foundTick;
    private static boolean isFound;

    private NearbyPlayerInfoTags() {
    }

    static void register() {
        VanillaInfoTags.player("nearby_player_count", GROUP, REFRESH_TICKS, player -> getNearby(player).size());
        for (int number = 1; number <= NUMBERED; number++) {
            int place = number;
            String prefix = "nearby_player_" + number;
            String group = number == 1 ? GROUP : null;
            VanillaInfoTags.player(prefix + "_name", group, REFRESH_TICKS, player -> {
                Player other = getNearbyAt(player, place);
                return other != null ? other.getScoreboardName() : "";
            });
            VanillaInfoTags.player(prefix + "_distance", group, REFRESH_TICKS, player -> {
                Player other = getNearbyAt(player, place);
                return other != null ? player.distanceTo(other) : 0;
            });
        }
    }

    /** Counted from 1. Null when fewer players are near. */
    private static Player getNearbyAt(LocalPlayer player, int number) {
        List<Player> players = getNearby(player);
        return number <= players.size() ? players.get(number - 1) : null;
    }

    /**
     * The players your game has loaded, about as far as you can see, closest first. Sneaking players and spectators are left out, like
     * their name tags. Found once per tick for all the tags.
     */
    private static List<Player> getNearby(LocalPlayer player) {
        int tick = InfoTags.tick.getAsInt();
        if (isFound && foundTick == tick) {
            return nearby;
        }
        List<Player> found = new ArrayList<>();
        for (Player other : Minecraft.getInstance().level.players()) {
            if (other != player && !other.isShiftKeyDown() && !other.isSpectator()) {
                found.add(other);
            }
        }
        found.sort(Comparator.comparingDouble(player::distanceToSqr));
        nearby = found;
        foundTick = tick;
        isFound = true;
        return nearby;
    }
}
