package de.btegermany.utilities.alias;

import org.bukkit.entity.Player;

import java.util.UUID;

public record BlockAlias(UUID playerUuid, String alias, String referenced) {
    public BlockAlias(Player player, String alias, String referenced) {
        this(player.getUniqueId(), alias, referenced);
    }
}