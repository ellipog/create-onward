package com.zurrtum.create.foundation.item;

import com.zurrtum.create.foundation.fluid.FluidInventoryCache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Finds the inventory caches that look at a block, so that a change to its inventory reaches all of them. A block can
 * have any number of caches, one for every machine and side that reads it. Only used on the server thread.
 */
public class BlockCaches {
    private static final Map<ServerLevel, BlockCaches> LEVELS = new WeakHashMap<>();
    private static final int MIN_CLEANUP_SIZE = 256;

    private final Map<BlockPos, List<WeakReference<Cache>>> caches = new HashMap<>();
    private int cleanupSize = MIN_CLEANUP_SIZE;

    public interface Cache {
        void invalidate();
    }

    public static void add(InventoryCache cache) {
        LEVELS.computeIfAbsent(cache.world, level -> new BlockCaches()).add(cache.pos, cache);
    }

    public static void add(FluidInventoryCache cache) {
        LEVELS.computeIfAbsent(cache.world, level -> new BlockCaches()).add(cache.pos, cache);
    }

    public static void invalidate(@Nullable Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        BlockCaches blockCaches = LEVELS.get(level);
        if (blockCaches == null) {
            return;
        }
        List<WeakReference<Cache>> caches = blockCaches.caches.get(pos);
        if (caches == null) {
            return;
        }
        for (WeakReference<Cache> reference : caches) {
            Cache cache = reference.get();
            if (cache != null) {
                cache.invalidate();
            }
        }
    }

    private void add(BlockPos pos, Cache cache) {
        if (caches.size() >= cleanupSize) {
            caches.values().removeIf(references -> {
                references.removeIf(reference -> reference.refersTo(null));
                return references.isEmpty();
            });
            cleanupSize = Math.max(MIN_CLEANUP_SIZE, caches.size() * 2);
        }
        List<WeakReference<Cache>> references = caches.computeIfAbsent(pos.immutable(), key -> new ArrayList<>(1));
        references.removeIf(reference -> reference.refersTo(null));
        references.add(new WeakReference<>(cache));
    }
}
