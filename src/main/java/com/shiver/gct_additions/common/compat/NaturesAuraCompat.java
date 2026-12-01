package com.shiver.gct_additions.common.compat;

import java.lang.reflect.Method;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

public final class NaturesAuraCompat {
    private static final String MOD_ID = "naturesaura";
    private static final int DEFAULT_RADIUS = 1;
    private static final String AURA_CHUNK_CLASS = "de.ellpeck.naturesaura.api.aura.chunk.IAuraChunk";

    private static boolean initialized;
    private static Method getHighestSpotMethod;
    private static Method getAuraChunkMethod;
    private static Method drainAuraMethod;

    private NaturesAuraCompat() {
    }

    private static boolean ensureInitialized() {
        if (initialized) {
            return drainAuraMethod != null;
        }
        initialized = true;
        try {
            Class<?> auraChunkClass = Class.forName(AURA_CHUNK_CLASS);
            getHighestSpotMethod = auraChunkClass.getMethod("getHighestSpot", World.class, BlockPos.class, int.class,
                    BlockPos.class);
            getAuraChunkMethod = auraChunkClass.getMethod("getAuraChunk", World.class, BlockPos.class);
            drainAuraMethod = auraChunkClass.getMethod("drainAura", BlockPos.class, int.class);
            return true;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            getHighestSpotMethod = null;
            getAuraChunkMethod = null;
            drainAuraMethod = null;
            return false;
        }
    }

    public static void drainAura(World world, BlockPos pos, int amount) {
        if (world.isRemote || amount <= 0 || !Loader.isModLoaded(MOD_ID) || !ensureInitialized()) {
            return;
        }

        try {
            int remaining = amount;
            while (remaining > 0) {
                BlockPos drainSpot = (BlockPos) getHighestSpotMethod.invoke(null, world, pos, DEFAULT_RADIUS, pos);
                if (drainSpot == null) {
                    return;
                }
                Object auraChunk = getAuraChunkMethod.invoke(null, world, drainSpot);
                if (auraChunk == null) {
                    return;
                }
                Object result = drainAuraMethod.invoke(auraChunk, drainSpot, remaining);
                int drained = result instanceof Integer ? ((Integer) result).intValue() : 0;
                if (drained <= 0) {
                    return;
                }
                remaining -= drained;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }
    }
}
