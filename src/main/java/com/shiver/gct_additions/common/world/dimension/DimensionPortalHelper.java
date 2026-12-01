package com.shiver.gct_additions.common.world.dimension;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import com.shiver.gct_additions.Tags;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class DimensionPortalHelper {
    private static final List<Map<WorldServer, ? extends Teleporter>> CACHES = new CopyOnWriteArrayList<>();
    static final int PORTAL_SEARCH_RADIUS = 32;
    private static final long CACHE_EXPIRY_TICKS = 6000L;

    private DimensionPortalHelper() {
    }

    static <T extends Teleporter> T getOrCreateTeleporter(Map<WorldServer, T> cache, WorldServer world,
            Function<WorldServer, T> factory) {
        synchronized (cache) {
            T existing = cache.get(world);
            if (existing == null) {
                existing = factory.apply(world);
                cache.put(world, existing);
            }
            return existing;
        }
    }

    static <T extends Teleporter> Map<WorldServer, T> createTeleporterCache() {
        Map<WorldServer, T> cache = new WeakHashMap<>();
        CACHES.add(cache);
        return cache;
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            return;
        }
        for (Map<WorldServer, ? extends Teleporter> cache : CACHES) {
            synchronized (cache) {
                cache.remove(event.getWorld());
            }
        }
    }

    @Nullable
    static BlockPos findOrCacheExistingPortal(Teleporter teleporter, WorldServer world,
            Long2ObjectMap<Teleporter.PortalPosition> destinationCoordinateCache, Block portalBlock, Entity entityIn) {
        int j = MathHelper.floor(entityIn.posX);
        int k = MathHelper.floor(entityIn.posZ);
        long key = ChunkPos.asLong(j, k);
        long worldTime = world.getTotalWorldTime();

        if (destinationCoordinateCache.containsKey(key)) {
            Teleporter.PortalPosition cached = destinationCoordinateCache.get(key);
            if (cached != null && world.getChunkProvider().isChunkGeneratedAt(cached.getX() >> 4, cached.getZ() >> 4)
                    && world.getBlockState(cached).getBlock() == portalBlock) {
                cached.lastUpdateTime = worldTime;
                return cached;
            }
            destinationCoordinateCache.remove(key);
        }

        if (destinationCoordinateCache.size() > 64) {
            pruneStaleEntries(destinationCoordinateCache, worldTime);
        }

        BlockPos origin = new BlockPos(entityIn);
        int minChunkX = (j - PORTAL_SEARCH_RADIUS) >> 4;
        int maxChunkX = (j + PORTAL_SEARCH_RADIUS) >> 4;
        int minChunkZ = (k - PORTAL_SEARCH_RADIUS) >> 4;
        int maxChunkZ = (k + PORTAL_SEARCH_RADIUS) >> 4;

        double bestDistSq = -1.0D;
        BlockPos bestPos = null;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!world.getChunkProvider().isChunkGeneratedAt(cx, cz)) {
                    continue;
                }
                Chunk chunk = world.getChunk(cx, cz);
                ExtendedBlockStorage[] storage = chunk.getBlockStorageArray();
                int startX = Math.max(j - PORTAL_SEARCH_RADIUS, cx << 4);
                int endX = Math.min(j + PORTAL_SEARCH_RADIUS, (cx << 4) + 15);
                int startZ = Math.max(k - PORTAL_SEARCH_RADIUS, cz << 4);
                int endZ = Math.min(k + PORTAL_SEARCH_RADIUS, (cz << 4) + 15);

                for (int sec = storage.length - 1; sec >= 0; sec--) {
                    ExtendedBlockStorage section = storage[sec];
                    if (section == Chunk.NULL_BLOCK_STORAGE) {
                        continue;
                    }
                    int baseY = sec << 4;
                    for (int bx = startX; bx <= endX; bx++) {
                        int lx = bx & 15;
                        for (int bz = startZ; bz <= endZ; bz++) {
                            int lz = bz & 15;
                            for (int ly = 15; ly >= 0; ly--) {
                                if (section.get(lx, ly, lz).getBlock() == portalBlock) {
                                    int by = baseY + ly;
                                    while (by > 0 && chunk.getBlockState(bx, by - 1, bz).getBlock() == portalBlock) {
                                        by--;
                                    }
                                    BlockPos portalBottom = new BlockPos(bx, by, bz);
                                    double distSq = portalBottom.distanceSq(origin);
                                    if (bestDistSq < 0.0D || distSq < bestDistSq) {
                                        bestDistSq = distSq;
                                        bestPos = portalBottom;
                                    }
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }

        if (bestPos != null) {
            destinationCoordinateCache.put(key, teleporter.new PortalPosition(bestPos, worldTime));
        }
        return bestPos;
    }

    private static void pruneStaleEntries(Long2ObjectMap<Teleporter.PortalPosition> cache, long worldTime) {
        long cutoff = worldTime - CACHE_EXPIRY_TICKS;
        ObjectIterator<Teleporter.PortalPosition> it = cache.values().iterator();
        while (it.hasNext()) {
            Teleporter.PortalPosition pos = it.next();
            if (pos == null || pos.lastUpdateTime < cutoff) {
                it.remove();
            }
        }
    }
}
