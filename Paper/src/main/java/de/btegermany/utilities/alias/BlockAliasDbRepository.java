package de.btegermany.utilities.alias;

import de.btegermany.utilities.util.Database;
import org.slf4j.Logger;

import javax.annotation.Nonnull;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class BlockAliasDbRepository implements BlockAliasRepository {
    private final Database database;
    private final Logger logger;

    public BlockAliasDbRepository(Database database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    @Override
    public @Nonnull Result addSync(BlockAlias blockAlias) {
        try (PreparedStatement preparedStatement = this.database.getConnection().prepareStatement("INSERT INTO blockalias (player_uuid, alias, referenced) VALUES (?, ?, ?)")) {
            preparedStatement.setString(1, blockAlias.playerUuid().toString());
            preparedStatement.setString(2, blockAlias.alias());
            preparedStatement.setString(3, blockAlias.referenced());

            int rows = this.database.executeUpdateSync(preparedStatement);
            if (rows == 1) {
                return Result.success();
            }
            this.logger.error("Failed to add BlockAlias {}. Row count: {}", blockAlias, rows);
            return Result.failed();

        } catch (SQLException e) {
            if (e instanceof SQLIntegrityConstraintViolationException) {
                return Result.failed(new BlockAliasRepository.AlreadyExistsReason());
            }
            throw new RuntimeException(e);
        }
    }

    @Override
    public @Nonnull Result removeSync(UUID playerUuid, String alias) {
        try (PreparedStatement preparedStatement = this.database.getConnection().prepareStatement("DELETE FROM blockalias WHERE player_uuid = ? and alias = ?")) {
            preparedStatement.setString(1, playerUuid.toString());
            preparedStatement.setString(2, alias);

            int rows = this.database.executeUpdateSync(preparedStatement);
            if (rows == 1) {
                return Result.success();
            }
            if (rows == 0) {
                return Result.failed(new BlockAliasRepository.NotFoundReason());
            }
            this.logger.error("Failed to add BlockAlias {} for {}. Row count: {}", alias, playerUuid, rows);
            return Result.failed();

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public @Nonnull CompletableFuture<Set<BlockAlias>> listByPlayer(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (PreparedStatement preparedStatement = this.database.getConnection().prepareStatement("SELECT player_uuid, alias, referenced FROM blockalias WHERE player_uuid = ?")) {
                preparedStatement.setString(1, playerUuid.toString());

                ResultSet resultSet = this.database.executeQuerySync(preparedStatement);
                Set<BlockAlias> blockAliases = new HashSet<>();
                while (resultSet.next()) {
                    blockAliases.add(new BlockAlias(
                            UUID.fromString(resultSet.getString("player_uuid")),
                            resultSet.getString("alias"),
                            resultSet.getString("referenced")
                    ));
                }
                return blockAliases;

            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
