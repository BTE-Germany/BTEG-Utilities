package de.btegermany.utilities.util.worldedit;


import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extension.factory.BlockFactory;
import com.sk89q.worldedit.extension.factory.parser.DefaultBlockParser;
import com.sk89q.worldedit.extension.input.ParserContext;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockType;
import com.sk89q.worldedit.world.block.BlockTypes;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;


public class Converter {
    private Converter() {}
    private static ParserContext defaultParserContext;

    /**
     * If there is a player it's recommended to use {@link #getBlockType(String pattern, Player player)}
     */
    public static BlockType getBlockType(String pattern) {
        return getBlockType(pattern, null);
    }

    public static BlockType getBlockType(@NotNull String pattern, Player player) {
        ParserContext parserContext = getParserContext();
        if (player != null) {
            if (pattern.equalsIgnoreCase("hand")) {
                return BlockTypes.parse(player.getInventory().getItemInMainHand().getType().toString());
            }
            parserContext = getParserContextWithActor(player);
        }
        return getBlockFactory().parseFromInput(normalizeBrackets(pattern), parserContext).getBlockType();
    }

    /**
     * Parses a block pattern, keeping any block states attached with the WorldEdit/FAWE bracket
     * syntax (e.g. {@code stone_stairs[facing=east,half=top]}), unlike {@link #getBlockType}
     * which discards them.
     */
    public static BaseBlock getBaseBlock(@NotNull String pattern, Player player) {
        ParserContext parserContext = getParserContext();
        if (player != null) {
            if (pattern.equalsIgnoreCase("hand")) {
                return BlockTypes.parse(player.getInventory().getItemInMainHand().getType().toString()).getDefaultState().toBaseBlock();
            }
            parserContext = getParserContextWithActor(player);
        }
        return getBlockFactory().parseFromInput(normalizeBrackets(pattern), parserContext);
    }

    /**
     * Like {@link #getBaseBlock(String pattern, Player player)}, but returns just the
     * {@link BlockState} (block type plus any attached block states), without NBT data.
     */
    public static BlockState getBlockState(@NotNull String pattern, Player player) {
        return Converter.getBaseBlock(pattern, player).toImmutableState();
    }

    /**
     * Just like WorldEdit/FAWE's own commands, the trailing {@code ]} of a block state pattern
     * (e.g. {@code stone_stairs[facing=east}) can be left out - WorldEdit's own parser is strict
     * about this and would otherwise reject the pattern with a "missing-rbracket" error, so we
     * add it back before parsing if it's missing.
     */
    private static String normalizeBrackets(String pattern) {
        int openBracket = pattern.indexOf('[');
        if (openBracket >= 0 && pattern.indexOf(']', openBracket) < 0) {
            return pattern + "]";
        }
        return pattern;
    }

    /**
     * Returns tab-completion suggestions for a (partial) block pattern, covering block IDs as
     * well as the WorldEdit/FAWE block state bracket syntax (property keys and values), e.g.
     * suggesting {@code stone_stairs[facing=} for input {@code stone_stairs[faci}. Filters out
     * internal/non-placeable entries like {@code __reserved__} that WorldEdit's registry exposes
     * but that aren't actual usable blocks. Does not return player aliases.
     */
    public static List<String> getBlockSuggestions(String pattern) {
        return getBlockSuggestions(pattern, null);
    }

    /**
     * Same as {@link #getBlockSuggestions(String)}, but returns player aliases too
     */
    public static List<String> getBlockSuggestions(String pattern, Player player) {
        ParserContext parserContext = (player == null) ? getParserContext() : getParserContextWithActor(player);

        return getBlockFactory().getSuggestions(pattern, parserContext).stream()
                .filter(suggestion -> !suggestion.contains("__reserved__"))
                .toList();
    }

    /**
     * Same as {@link #getBlockSuggestions(String)}, but returns built-in block names only
     */
    public static List<String> getBlockSuggestionsDefault(String pattern) {
        return new DefaultBlockParser(WorldEdit.getInstance()).getSuggestions(pattern, getParserContext())
                .filter(suggestion -> !suggestion.contains("__reserved__"))
                .toList();
    }

    private static ParserContext getParserContext() {
        if (defaultParserContext == null) {
            defaultParserContext = new ParserContext();
            defaultParserContext.setRestricted(false);
        }
        return defaultParserContext;
    }

    private static ParserContext getParserContextWithActor(Player player) {
        ParserContext parserContext = new ParserContext();
        parserContext.setActor(BukkitAdapter.adapt(player));
        return parserContext;
    }

    private static BlockFactory getBlockFactory() {
        return WorldEdit.getInstance().getBlockFactory();
    }

}


