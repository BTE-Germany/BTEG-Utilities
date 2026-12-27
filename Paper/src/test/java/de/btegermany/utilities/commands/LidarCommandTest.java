package de.btegermany.utilities.commands;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import de.btegermany.utilities.util.worldedit.SelectionEditSession;
import de.btegermany.utilities.util.worldedit.WorldEditUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LidarCommandTest {

    private static final BlockVector3 BLOCK_POS = BlockVector3.at(0, 64, 0);

    @Test
    void regeneratesThroughTheSessionBoundEditSession() throws Exception {
        Fixture f = new Fixture(Material.STONE);

        try (MockedStatic<WorldEditUtil> worldEditUtil = mockStatic(WorldEditUtil.class)) {
            stubSelection(worldEditUtil, f.session);
            new LidarCommand().onCommand(f.player, lidarCommand(), "lidar", new String[0]);
        }

        // The regeneration has to be recorded in the EditSession owned by the player's
        // LocalSession, so the wrapper's single history entry is what //undo reverts.
        verify(f.editSession).setBlockChangeLimit(-1L);
        verify(f.editSession).enableQueue();
        verify(f.worldEditWorld, times(1)).regenerate(f.region, f.editSession);
        verify(f.editSession, atLeastOnce()).flushQueue();
        // No second, empty EditSession may be remembered on top of the real one.
        verifyNoInteractions(f.localSession);
    }

    @Test
    void saveModeAlsoRecordsOnlyTheSessionBoundEditSession() throws Exception {
        Fixture f = new Fixture(Material.OAK_LEAVES);

        try (MockedStatic<WorldEditUtil> worldEditUtil = mockStatic(WorldEditUtil.class)) {
            stubSelection(worldEditUtil, f.session);
            new LidarCommand().onCommand(f.player, lidarCommand(), "lidar", new String[]{"save"});
        }

        verify(f.editSession).setBlockChangeLimit(-1L);
        verify(f.worldEditWorld, times(1)).regenerate(f.region, f.editSession);
        verify(f.editSession, atLeastOnce()).flushQueue();
        // The save path still cleans the regenerated surface and restores saved blocks.
        verify(f.block, atLeastOnce()).setType(Material.AIR);
        verify(f.block, atLeastOnce()).setType(Material.OAK_LEAVES);
        verifyNoInteractions(f.localSession);
    }

    @SuppressWarnings("unchecked")
    private static void stubSelection(MockedStatic<WorldEditUtil> worldEditUtil, SelectionEditSession session) {
        worldEditUtil.when(() -> WorldEditUtil.findSelection(any(Player.class), any(Consumer.class)))
                .thenAnswer(invocation -> {
                    invocation.<Consumer<SelectionEditSession>>getArgument(1).accept(session);
                    return null;
                });
    }

    private static Command lidarCommand() {
        Command command = mock(Command.class);
        when(command.getName()).thenReturn("lidar");
        return command;
    }

    private static final class Fixture {
        final Player player = mock(Player.class);
        final World world = mock(World.class);
        final Block block = mock(Block.class);
        final BlockData blockData = mock(BlockData.class);
        final Region region = mock(Region.class);
        final EditSession editSession = mock(EditSession.class);
        final LocalSession localSession = mock(LocalSession.class);
        final com.sk89q.worldedit.world.World worldEditWorld = mock(com.sk89q.worldedit.world.World.class);
        final SelectionEditSession session;

        Fixture(Material material) {
            when(player.hasPermission("bteg.lidar")).thenReturn(true);
            when(player.getWorld()).thenReturn(world);
            when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenReturn(block);
            when(world.getHighestBlockYAt(anyInt(), anyInt())).thenReturn(65);
            when(block.getBlockData()).thenReturn(blockData);
            when(blockData.getMaterial()).thenReturn(material);
            when(block.getType()).thenReturn(material);
            when(block.getX()).thenReturn(0);
            when(block.getY()).thenReturn(64);
            when(block.getZ()).thenReturn(0);
            Location location = mock(Location.class);
            when(location.getBlockX()).thenReturn(0);
            when(location.getBlockZ()).thenReturn(0);
            when(block.getLocation()).thenReturn(location);

            when(region.getMinimumPoint()).thenReturn(BLOCK_POS);
            when(region.getMaximumPoint()).thenReturn(BLOCK_POS);
            when(region.contains(any(BlockVector3.class))).thenReturn(true);
            when(region.getWorld()).thenReturn(worldEditWorld);

            session = new SelectionEditSession(player, region, editSession, localSession, new HashMap<>());
        }
    }
}
