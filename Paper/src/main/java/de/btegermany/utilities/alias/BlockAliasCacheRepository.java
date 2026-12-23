package de.btegermany.utilities.alias;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import javax.annotation.Nonnull;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public class BlockAliasCacheRepository implements BlockAliasRepository {
    private final BlockAliasRepository persistence;
    private final Cache<UUID, Set<BlockAlias>> cache = Caffeine.newBuilder()
            .expireAfterAccess(5, TimeUnit.MINUTES)
            .build();

    public BlockAliasCacheRepository(BlockAliasRepository persistence) {
        this.persistence = persistence;
    }

    @Override
    public synchronized @Nonnull Result addSync(BlockAlias blockAlias) {
        Set<BlockAlias> cachedAliases = this.cache.get(blockAlias.playerUuid(), this.loadData());

        Result persistenceResult = this.persistence.addSync(blockAlias);
        if (!persistenceResult.isSuccess()) {
            return persistenceResult;
        }

        cachedAliases.add(blockAlias);
        this.cache.put(blockAlias.playerUuid(), cachedAliases);
        return Result.success();
    }

    @Override
    public synchronized @Nonnull Result removeSync(UUID playerUuid, String alias) {
        Result persistenceResult = this.persistence.removeSync(playerUuid, alias);
        if (!persistenceResult.isSuccess()) {
            return persistenceResult;
        }

        this.cache.invalidate(playerUuid);
        return Result.success();
    }

    @Override
    public @Nonnull CompletableFuture<Set<BlockAlias>> listByPlayer(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() ->
                this.cache.get(playerUuid, this.loadData())
        );
    }

    private Function<UUID, Set<BlockAlias>> loadData() {
        return playerUuid -> {
            try {
                return this.persistence.listByPlayer(playerUuid).get();
            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException(e);
            }
        };
    }
}
