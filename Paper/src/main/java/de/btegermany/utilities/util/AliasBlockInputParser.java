package de.btegermany.utilities.util;

import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.extension.factory.parser.DefaultBlockParser;
import com.sk89q.worldedit.extension.input.InputParseException;
import com.sk89q.worldedit.extension.input.ParserContext;
import com.sk89q.worldedit.internal.registry.InputParser;
import com.sk89q.worldedit.world.block.BaseBlock;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.DyeColor;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class AliasBlockInputParser extends InputParser<BaseBlock> {
    // key: alias, value: referenced
    private static final Map<String, String> DEFAULT_ALIASES = Arrays.stream(DyeColor.values())
            .map(color -> color.name().toLowerCase())
            .collect(Collectors.toMap("%s_slab"::formatted, "%s_wool_slab"::formatted));

    public AliasBlockInputParser() {
        super(WorldEdit.getInstance());
    }

    @Override
    public BaseBlock parseFromInput(String input, ParserContext context) throws InputParseException {
        BlockAndProperties blockAndProperties = BlockAndProperties.fromInput(input);
        String inputBlock = blockAndProperties.block();
        String inputProperties = blockAndProperties.properties();

        Optional<BaseBlock> optionalBlockReferencedByAlias = DEFAULT_ALIASES.entrySet().stream()
                .filter(entry -> inputBlock.equalsIgnoreCase(entry.getKey()))
                .findFirst()
                .map(entry -> new DefaultBlockParser(WorldEdit.getInstance()).parseFromInput(entry.getValue() + inputProperties, context));

        return optionalBlockReferencedByAlias.orElse(null);
    }

    @Override
    public Stream<String> getSuggestions(String input, ParserContext context) {
        BlockAndProperties blockAndProperties = BlockAndProperties.fromInput(input);
        String inputBlock = blockAndProperties.block();
        String inputProperties = blockAndProperties.properties();

        DefaultBlockParser defaultBlockParser = new DefaultBlockParser(WorldEdit.getInstance());
        List<String> suggestions = new ArrayList<>(defaultBlockParser.getSuggestions(inputBlock + inputProperties, context).toList());

        DEFAULT_ALIASES.entrySet().stream()
                .filter(entry -> StringUtils.startsWithIgnoreCase(entry.getKey(), inputBlock))
                .forEach(entry -> {
                    if (inputBlock.equalsIgnoreCase(entry.getKey())) {
                        // with properties -> alias + properties
                        suggestions.addAll(
                                // get suggestions for referenced
                                defaultBlockParser.getSuggestions(entry.getValue() + inputProperties, context)
                                        // replace referenced with alias (substring instead of replace to prevent changes to properties)
                                        .map(s -> entry.getKey() + s.substring(entry.getValue().length())).toList());
                    } else {
                        // no properties -> referenced block and alias
                        suggestions.add(entry.getValue());
                        suggestions.add(entry.getKey());
                    }
                });

        return suggestions.stream();
    }

    private record BlockAndProperties(String block, String properties) {
        static BlockAndProperties fromInput(String input) {
            int splitIndex = input.indexOf("[");

            String inputBlock, inputProperties;
            if (splitIndex == -1) {
                inputBlock = input;
                inputProperties = "";
            } else {
                inputBlock = input.substring(0, splitIndex);
                inputProperties = input.substring(inputBlock.length());
            }

            return new BlockAndProperties(inputBlock, inputProperties);
        }
    }
}
