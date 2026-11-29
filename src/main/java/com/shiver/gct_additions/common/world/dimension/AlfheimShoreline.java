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
  private static final byte DRY_BASIN = 3;
  private static final byte VISITING = 4;
  private static final int WORLD_LIMIT = 30000000;

  private final Cache<Long, byte[]> columnsByChunk = CacheBuilder.newBuilder().maximumSize(1024).build();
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
    return columnsByChunk.getIfPresent(ChunkPos.asLong(chunkX, chunkZ));
  }

  void resolve(int chunkX, int chunkZ, byte[] columns) {
    long chunk = ChunkPos.asLong(chunkX, chunkZ);
    columnsByChunk.put(chunk, columns);
    for (int cell = 0; cell < columns.length; cell++) {
      if (columns[cell] == LOW_GROUND) {
        int y = cell >> 8;
        int x = chunkX * 16 + (cell & 15);
        int z = chunkZ * 16 + ((cell >> 4) & 15);
        resolveBasin(chunk, columns, x, y, z);
      }
    }
  }

  private void resolveBasin(long chunk, byte[] columns, int startX, int startY, int startZ) {
    // Flood spaces with a face-connected path to generated water.
    // Keep the sampled arrays alive for this search even if it outgrows the shared cache.
    Long2ObjectOpenHashMap<byte[]> sampled = new Long2ObjectOpenHashMap<>();
    sampled.put(chunk, columns);
    LongArrayList visited = new LongArrayList();
    visit(startX, startY, startZ, sampled, visited);
    byte result = LOW_GROUND;
    try {
      for (int i = 0; i < visited.size(); i++) {
        long cell = visited.getLong(i);
        int x = (int) (cell >> 38);
        int y = (int) (cell & 4095);
        int z = (int) (cell << 26 >> 38);
        if (visit(x - 1, y, z, sampled, visited) || visit(x + 1, y, z, sampled, visited)
            || visit(x, y, z - 1, sampled, visited) || visit(x, y, z + 1, sampled, visited)
            || y > 0 && visit(x, y - 1, z, sampled, visited)
            || y + 1 < layers && visit(x, y + 1, z, sampled, visited)) {
          result = WATER;
          return;
        }
      }
      result = DRY_BASIN;
    } finally {
      for (int i = 0; i < visited.size(); i++) {
        long cell = visited.getLong(i);
        int x = (int) (cell >> 38);
        int y = (int) (cell & 4095);
        int z = (int) (cell << 26 >> 38);
        sampled.get(ChunkPos.asLong(x >> 4, z >> 4))[cellIndex(x, y, z)] = result;
      }
    }
  }

  private boolean visit(int x, int y, int z, Long2ObjectOpenHashMap<byte[]> sampled, LongArrayList visited) {
    if (x < -WORLD_LIMIT || x >= WORLD_LIMIT || z < -WORLD_LIMIT || z >= WORLD_LIMIT) {
      return false;
    }
    int chunkX = x >> 4;
    int chunkZ = z >> 4;
    long chunk = ChunkPos.asLong(chunkX, chunkZ);
    byte[] columns = sampled.get(chunk);
    if (columns == null) {
      columns = getCachedColumns(chunkX, chunkZ);
      if (columns == null) {
        columns = sampleChunk.apply(chunkX, chunkZ);
        columnsByChunk.put(chunk, columns);
      }
      sampled.put(chunk, columns);
    }
    int cell = cellIndex(x, y, z);
    if (columns[cell] == LOW_GROUND) {
      visited.add((long) x << 38 | (z & 0x3ffffffL) << 12 | y);
      columns[cell] = VISITING;
    }
    return columns[cell] == WATER;
  }

  static int cellIndex(int x, int y, int z) {
    return (x & 15) + (z & 15) * 16 + y * 256;
  }
}
