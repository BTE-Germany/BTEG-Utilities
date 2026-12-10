package de.btegermany.utilities.util;

import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

public final class SoundPlayer {

    // Same category vanilla uses for the experience orb pickup
    private static final SoundCategory CATEGORY = SoundCategory.PLAYERS;

    private SoundPlayer() {
    }

    public static void play(Player player, Sound sound) {
        player.playSound(player.getLocation(), sound, CATEGORY, 1, 1);
    }

    public static void playSuccess(Player player) {
        play(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
    }
}
