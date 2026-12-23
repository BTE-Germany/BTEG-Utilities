package de.btegermany.utilities.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import com.sk89q.worldedit.extension.input.InputParseException;
import de.btegermany.utilities.BTEGUtilities;
import de.btegermany.utilities.alias.BlockAlias;
import de.btegermany.utilities.alias.BlockAliasRepository;
import de.btegermany.utilities.util.worldedit.Converter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.Optional;


@CommandAlias("blockalias")
public class BlockAliasCommand extends BaseCommand {
    private final BlockAliasRepository repository;

    public BlockAliasCommand(BlockAliasRepository repository) {
        this.repository = repository;
    }

    @Subcommand("add")
    @Syntax("<referenced (original) block> <alias>")
    @CommandCompletion("@blocks @nothing")
    public void onAliasAdd(Player player, String referenced, String alias) {
        try {
            Converter.getBlockType(referenced);
        } catch (InputParseException e) {
            player.sendMessage(Component.text("Ungültiger Block.", NamedTextColor.RED));
            return;
        }

        BlockAlias blockAlias = new BlockAlias(player, alias, referenced);
        this.repository.addAsync(blockAlias).thenAccept(result -> {
            if (result.isSuccess()) {
                player.sendMessage(Component.text("Der Alias wurde hinzugefügt.", NamedTextColor.GRAY));
                return;
            }
            if (result.getReason() instanceof BlockAliasRepository.AlreadyExistsReason) {
                player.sendMessage(Component.text("Dieser Alias existiert bereits.", NamedTextColor.RED));
                return;
            }
            player.sendMessage(Component.text("Ein unbekannter Fehler ist aufgetreten.", NamedTextColor.RED));
        });
    }

    @Subcommand("remove")
    @Syntax("<alias>")
    @CommandCompletion("@aliases")
    public void onAliasRemove(Player player, String alias) {
        this.repository.removeAsync(player, alias).thenAccept(result -> {
            if (result.isSuccess()) {
                player.sendMessage(Component.text("Der Alias wurde gelöscht.", NamedTextColor.GRAY));
                return;
            }
            if (result.getReason() instanceof BlockAliasRepository.NotFoundReason) {
                player.sendMessage(Component.text("Unbekannter Alias.", NamedTextColor.RED));
                return;
            }
            player.sendMessage(Component.text("Ein unbekannter Fehler ist aufgetreten.", NamedTextColor.RED));
        });
    }

    @Subcommand("info")
    @Syntax("<alias>")
    @CommandCompletion("@aliases")
    public void onAliasInfo(Player player, String alias) {
        this.repository.listByPlayer(player).thenAccept(aliases -> {
            Optional<BlockAlias> aliasOptional = aliases.stream()
                    .filter(blockAlias -> blockAlias.alias().equalsIgnoreCase(alias))
                    .findFirst();

            if (aliasOptional.isEmpty()) {
                player.sendMessage(Component.text("Unbekannter Alias.", NamedTextColor.RED));
                return;
            }
            BlockAlias blockAlias = aliasOptional.get();

            player.sendMessage(BTEGUtilities.PREFIX + "Alias '%s' -> '%s'".formatted(blockAlias.alias(), blockAlias.referenced()));
        });
    }

    @HelpCommand
    public void onHelp(Player player) {
        player.sendMessage(BTEGUtilities.PREFIX + "Manage personal aliases for blocks: /blockalias add <referenced (original) block> <alias>, /blockalias remove <alias>, /blockalias info <alias>");
    }
}
