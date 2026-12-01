package com.shiver.gct_additions.common.world.dimension;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.function.BiFunction;
import net.minecraft.util.math.ChunkPos;

final class AlfheimShoreline {
    static final byte LOW_GROUND = 0;
    static final byte HIGH_GROUND = 1;
    static final byte WATER = 2;
    static final byte DRY_BASIN = 3;
    static final byte UNKNOWN = 4;
    private static final byte VISITING = 5;
    private static final int WORLD_LIMIT = 30000000;
    private static final int MAX_SEARCH_CHUNK_RADIUS = 4;
    private static final int MAX_VISITED_CELLS = 65536;

    // Raw samples never contain conclusions reached while generating another chunk.
    private final Cache<Long, byte[]> samples = CacheBuilder.newBuilder().maximumSize(1024).build();
    private final Cache<Long, byte[]> resolved = CacheBuilder.newBuilder().maximumSize(256).build();
    private final int layers;
    private final BiFunction<Integer, Integer, byte[]> sampleChunk;

    AlfheimShoreline(BiFunction<Integer, Integer, byte[]> sampleChunk) {
        this(1, sampleChunk);
    }

    AlfheimShoreline(int layers, BiFunction<Integer, Integer, byte[]> sampleChunk) {
        this.layers = layers;
        this.sampleChunk = sampleChunk;
    }

    byte[] getCachedColumns(int chunkX, int chunkZ) {
        byte[] result = resolved.getIfPresent(ChunkPos.asLong(chunkX, chunkZ));
        return result == null ? null : result.clone();
    }

    void resolve(int chunkX, int chunkZ, byte[] columns) {
        long key = ChunkPos.asLong(chunkX, chunkZ);
        byte[] result = resolved.getIfPresent(key);
        if (result != null) {
            System.arraycopy(result, 0, columns, 0, result.length);
            return;
        }
        samples.put(key, columns.clone());
        Search search = new Search(chunkX, chunkZ);
        search.sampled.put(key, columns);
        for (int cell = 0; cell < columns.length; cell++) {
            if (columns[cell] == LOW_GROUND) {
                if (search.remaining == 0) {
                    columns[cell] = UNKNOWN;
                } else {
                    search.resolveBasin(chunkX * 16 + (cell & 15), cell >> 8, chunkZ * 16 + ((cell >> 4) & 15));
                }
            }
        }
        // UNKNOWN is deliberately not a water source or a proven dry basin. Callers leave it unfilled.
        resolved.put(key, columns.clone());
    }

    private final class Search {
        private final int originChunkX;
        private final int originChunkZ;
        private final Long2ObjectOpenHashMap<byte[]> sampled = new Long2ObjectOpenHashMap<>();
        private int remaining = MAX_VISITED_CELLS;
        private boolean truncated;
        private boolean water;

        private Search(int chunkX, int chunkZ) {
            originChunkX = chunkX;
            originChunkZ = chunkZ;
        }

        private void resolveBasin(int startX, int startY, int startZ) {
            truncated = false;
            water = false;
            LongArrayList visited = new LongArrayList();
            visit(startX, startY, startZ, visited);
            for (int i = 0; i < visited.size() && !water; i++) {
                long cell = visited.getLong(i);
                int x = (int) (cell >> 38);
                int y = (int) (cell & 4095);
                int z = (int) (cell << 26 >> 38);
                visit(x - 1, y, z, visited);
                visit(x + 1, y, z, visited);
                visit(x, y, z - 1, visited);
                visit(x, y, z + 1, visited);
                if (y > 0) visit(x, y - 1, z, visited);
                if (y + 1 < layers) visit(x, y + 1, z, visited);
            }
            byte result = water ? WATER : truncated ? UNKNOWN : DRY_BASIN;
            for (int i = 0; i < visited.size(); i++) {
                long cell = visited.getLong(i);
                int x = (int) (cell >> 38);
                int y = (int) (cell & 4095);
                int z = (int) (cell << 26 >> 38);
                sampled.get(ChunkPos.asLong(x >> 4, z >> 4))[cellIndex(x, y, z)] = result;
            }
        }

        private void visit(int x, int y, int z, LongArrayList visited) {
            if (x < -WORLD_LIMIT || x >= WORLD_LIMIT || z < -WORLD_LIMIT || z >= WORLD_LIMIT) {
                return;
            }
            int chunkX = x >> 4;
            int chunkZ = z >> 4;
            if (Math.abs(chunkX - originChunkX) > MAX_SEARCH_CHUNK_RADIUS
                    || Math.abs(chunkZ - originChunkZ) > MAX_SEARCH_CHUNK_RADIUS) {
                truncated = true;
                return;
            }
            long key = ChunkPos.asLong(chunkX, chunkZ);
            byte[] cells = sampled.get(key);
            if (cells == null) {
                // Stop sampling new terrain once the per-chunk work budget is spent.
                if (remaining == 0) {
                    truncated = true;
                    return;
                }
                byte[] raw = samples.getIfPresent(key);
                if (raw == null) {
                    raw = sampleChunk.apply(chunkX, chunkZ).clone();
                    samples.put(key, raw);
                }
                cells = raw.clone();
                sampled.put(key, cells);
            }
            int index = cellIndex(x, y, z);
            if (cells[index] == WATER) {
                water = true;
            } else if (cells[index] == UNKNOWN) {
                truncated = true;
            } else if (cells[index] == LOW_GROUND) {
                if (remaining == 0) {
                    truncated = true;
                } else {
                    remaining--;
                    cells[index] = VISITING;
                    visited.add((long) x << 38 | (z & 0x3ffffffL) << 12 | y);
                }
            }
        }
    }

    static int cellIndex(int x, int y, int z) {
        return (x & 15) + (z & 15) * 16 + y * 256;
    }
}
