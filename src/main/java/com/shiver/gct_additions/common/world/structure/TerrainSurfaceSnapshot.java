package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.Tags;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** 在原始地形生成结束时记录高度，结构定位无需再生成区块，也不受后续树木影响。 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class TerrainSurfaceSnapshot {
    private static final String KEY = "GctTerrainSurface";
    private static final Map<Chunk, int[]> HEIGHTS = Collections.synchronizedMap(new WeakHashMap<>());

    private TerrainSurfaceSnapshot() {}

    public static void capture(Chunk chunk) {
        int[] heights = new int[256];
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                heights[z * 16 + x] = DeterministicRegionStructure.findChunkSurfaceY(chunk, x, z);
            }
        }
        HEIGHTS.put(chunk, heights);
    }

    static int surfaceY(Chunk chunk, int x, int z) {
        int[] heights = HEIGHTS.get(chunk);
        // 旧区块没有原始地形快照，沿用已加载地形，避免为兼容旧档重新生成。
        return heights == null ? DeterministicRegionStructure.findChunkSurfaceY(chunk, x, z)
                : heights[(z & 15) * 16 + (x & 15)];
    }

    @SubscribeEvent
    public static void onLoad(ChunkDataEvent.Load event) {
        int[] heights = event.getData().getIntArray(KEY);
        if (heights.length == 256) HEIGHTS.put(event.getChunk(), heights);
    }

    @SubscribeEvent
    public static void onSave(ChunkDataEvent.Save event) {
        int[] heights = HEIGHTS.get(event.getChunk());
        if (heights != null) event.getData().setIntArray(KEY, heights);
    }
}
