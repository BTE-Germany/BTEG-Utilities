package de.btegermany.utilities.alias;

import org.bukkit.entity.Player;

import javax.annotation.Nonnull;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface BlockAliasRepository {
    @Nonnull Result addSync(BlockAlias blockAlias);
    default CompletableFuture<Result> addAsync(BlockAlias blockAlias) {
        return CompletableFuture.supplyAsync(() -> addSync(blockAlias));
    }

    @Nonnull Result removeSync(UUID playerUuid, String alias);
    default CompletableFuture<Result> removeAsync(UUID playerUuid, String alias) {
        return CompletableFuture.supplyAsync(() -> removeSync(playerUuid, alias));
    }

    default @Nonnull Result removeSync(Player player, String alias) {
        return removeSync(player.getUniqueId(), alias);
    }
    default @Nonnull CompletableFuture<Result> removeAsync(Player player, String alias) {
        return removeAsync(player.getUniqueId(), alias);
    }

    @Nonnull CompletableFuture<Set<BlockAlias>> listByPlayer(UUID playerUuid);

    default @Nonnull CompletableFuture<Set<BlockAlias>> listByPlayer(Player player) {
        return listByPlayer(player.getUniqueId());
    }


    class Result {
        private final boolean success;
        private final Object reason;

        private Result(boolean success, Object reason) {
            this.success = success;
            this.reason = reason;
        }

        public static Result success() {
            return new Result(true, null);
        }

        public static Result failed(Object reason) {
            return new Result(false, reason);
        }

        public static Result failed() {
            return failed(null);
        }

        public boolean isSuccess() {
            return success;
        }

        public Object getReason() {
            return reason;
        }
    }


    record AlreadyExistsReason() {}
    record NotFoundReason() {}
}
