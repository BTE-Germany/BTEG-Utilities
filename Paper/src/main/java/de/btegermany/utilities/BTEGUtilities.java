package de.btegermany.utilities;

import co.aikar.commands.PaperCommandManager;
import com.sk89q.worldedit.WorldEdit;
import de.btegermany.utilities.alias.*;
import de.btegermany.utilities.commands.*;
import de.btegermany.utilities.events.FadeFormEvent;
import de.btegermany.utilities.events.PlayerJoinLeaveGamemode;
import de.btegermany.utilities.events.PlayerTeleport;
import de.btegermany.utilities.events.PluginMessageListener;
import de.btegermany.utilities.events.SchematicTabCompleteListener;
import de.btegermany.utilities.util.Database;
import de.btegermany.utilities.util.DndPlayersRegistry;
import de.btegermany.utilities.util.UtilitiesPlaceholderExpansion;
import de.btegermany.utilities.util.worldedit.Converter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Collections;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

public final class BTEGUtilities extends JavaPlugin {

    public static final String PLUGIN_CHANNEL = "bteg:utilities";
    public static final String PREFIX = "ᾠ§7 ";

    private final Database database = new Database();
    private final DndPlayersRegistry dndPlayersRegistry = new DndPlayersRegistry();
    private final BlockAliasRepository blockAliasRepository = new BlockAliasCacheRepository(new BlockAliasDbRepository(database, getSLF4JLogger()));

    @Override
    public void onEnable() {
        File configFile = new File(getDataFolder(), "config.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(configFile);

        this.database.connect(config);

        getServer().getPluginManager().registerEvents(new PlayerJoinLeaveGamemode(this.dndPlayersRegistry), this);
        getServer().getPluginManager().registerEvents(new FadeFormEvent(), this);
        getServer().getPluginManager().registerEvents(new PlayerTeleport(), this);
        getServer().getPluginManager().registerEvents(new SchematicTabCompleteListener(), this);

        Objects.requireNonNull(getCommand("cover")).setExecutor(new CoverCommand());
        Objects.requireNonNull(getCommand("lidar")).setExecutor(new LidarCommand());
        Objects.requireNonNull(getCommand("rail")).setExecutor(new RailCommand());
        Objects.requireNonNull(getCommand("/side")).setExecutor(new SideCommand());
        Objects.requireNonNull(getCommand("speed")).setExecutor(new SpeedCommand());
        Objects.requireNonNull(getCommand("cleanup")).setExecutor(new CleanUpCommand());
        Objects.requireNonNull(getCommand("connect")).setExecutor(new ConnectCommand());
        Objects.requireNonNull(getCommand("regionfile")).setExecutor(new RegionFileCommand());
        Objects.requireNonNull(getCommand("surfaceline")).setExecutor(new SurfaceLineCommand());
        Objects.requireNonNull(getCommand("surfaceconnect")).setExecutor(new SurfaceConnectCommand());
        Objects.requireNonNull(getCommand("skew")).setExecutor(new SkewCommand());
        Objects.requireNonNull(getCommand("curb")).setExecutor(new CurbCommand());
        Objects.requireNonNull(getCommand("arch")).setExecutor(new ArchCommand());
        Objects.requireNonNull(getCommand("addnorm")).setExecutor(new TreePackCommand(this));
        Objects.requireNonNull(getCommand("autoexpand")).setExecutor(new AutoExpandCommand());
        Objects.requireNonNull(getCommand("gradient")).setExecutor(new GradientCommand());

        PaperCommandManager commandManager = new PaperCommandManager(this);
        this.registerCommandCompletions(commandManager);
        commandManager.registerCommand(new BlockAliasCommand(this.blockAliasRepository));

        this.getServer().getMessenger().registerIncomingPluginChannel(this, PLUGIN_CHANNEL, new PluginMessageListener(this, this.dndPlayersRegistry));
        this.getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new UtilitiesPlaceholderExpansion(this.dndPlayersRegistry).register();
        }

        if (Bukkit.getPluginManager().isPluginEnabled("FastAsyncWorldEdit")) {
            WorldEdit.getInstance().getBlockFactory().register(new AliasBlockInputParser(this.blockAliasRepository));
        }

        getComponentLogger().info(Component.text("Plugin enabled!", NamedTextColor.BLUE));
    }

    // temporary, will be moved to a better location when using Core
    private void registerCommandCompletions(PaperCommandManager commandManager) {
        commandManager.getCommandCompletions().registerAsyncCompletion("blocks", context ->
                Converter.getBlockSuggestionsDefault(context.getInput()));

        commandManager.getCommandCompletions().registerAsyncCompletion("aliases", context ->  {
            if (!context.getIssuer().isPlayer()) {
                return Collections.emptyList();
            }
            Player player = context.getPlayer();

            try {
                return this.blockAliasRepository.listByPlayer(player).get()
                        .stream().map(BlockAlias::alias)
                        .collect(Collectors.toSet());

            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public void onDisable() {
        this.database.disconnect();
        getComponentLogger().info(Component.text("Plugin disabled!", NamedTextColor.BLUE));
    }


    public static BTEGUtilities getPlugin() {
        return getPlugin(BTEGUtilities.class);
    }

}