package com.shiver.gct_additions.common.world.arcane;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;

/** Accesses the actual chunk biome storage, including JEID/REID's full-width IDs. */
public final class ArcaneBiomeAccess {
    private static final int COLUMNS = 256;
    private static final ClassValue<Access> ACCESS = new ClassValue<Access>() {
        @Override protected Access computeValue(Class<?> type) { return new Access(type); }
    };

    private ArcaneBiomeAccess() {}

    @Nullable
    public static Biome getBiome(Chunk chunk, int index) {
        Access access = ACCESS.get(chunk.getClass());
        int id = access.getter == null ? Byte.toUnsignedInt(chunk.getBiomeArray()[index]) : access.read(chunk)[index];
        return Biome.getBiome(id);
    }

    public static boolean setBiome(Chunk chunk, int index, Biome biome) {
        int id = Biome.getIdForBiome(biome);
        if (id < 0) throw new IllegalArgumentException("Cannot store an unregistered biome: " + biome);
        Access access = ACCESS.get(chunk.getClass());
        if (access.getter != null) {
            int[] ids = access.read(chunk);
            if (ids[index] == id) return false;
            ids[index] = id;
        } else {
            requireLegacyId(id);
            byte[] ids = chunk.getBiomeArray();
            if (Byte.toUnsignedInt(ids[index]) == id) return false;
            ids[index] = (byte) id;
        }
        return true;
    }

    /** Returns an independent snapshot suitable for packets; never truncates an expanded ID. */
    public static int[] getBiomeIds(Chunk chunk) {
        Access access = ACCESS.get(chunk.getClass());
        if (access.getter != null) return access.read(chunk).clone();
        byte[] legacy = chunk.getBiomeArray();
        int[] ids = new int[COLUMNS];
        for (int i = 0; i < COLUMNS; i++) ids[i] = Byte.toUnsignedInt(legacy[i]);
        return ids;
    }

    public static void setBiomeIds(Chunk chunk, int[] ids) {
        if (ids.length != COLUMNS) throw new IllegalArgumentException("Expected 256 biome columns, got " + ids.length);
        Access access = ACCESS.get(chunk.getClass());
        if (access.getter != null) {
            if (access.setter != null) access.write(chunk, ids.clone());
            else System.arraycopy(ids, 0, access.read(chunk), 0, COLUMNS);
        } else {
            // Validate first so an unsupported ID cannot leave a partially updated chunk.
            for (int id : ids) requireLegacyId(id);
            byte[] legacy = chunk.getBiomeArray();
            for (int i = 0; i < COLUMNS; i++) legacy[i] = (byte) ids[i];
        }
    }

    private static void requireLegacyId(int id) {
        if (id < 0 || id > 255) throw new IllegalStateException(
                "Biome ID " + id + " requires expanded biome storage, but this chunk exposes only byte IDs");
    }

    private static final class Access {
        @Nullable final Method getter;
        @Nullable final Method setter;

        Access(Class<?> type) {
            getter = find(type, "getIntBiomeArray");
            setter = find(type, "setIntBiomeArray", int[].class);
            if (getter != null && getter.getReturnType() != int[].class || getter == null && setter != null) {
                throw new IllegalStateException("Unsupported expanded biome API on " + type.getName());
            }
        }

        @Nullable private static Method find(Class<?> type, String name, Class<?>... parameters) {
            try {
                Method method = type.getMethod(name, parameters);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException absent) {
                return null;
            }
        }

        int[] read(Chunk chunk) {
            try {
                int[] ids = (int[]) getter.invoke(chunk);
                if (ids == null || ids.length != COLUMNS) throw new IllegalStateException("Invalid expanded chunk biome array");
                return ids;
            } catch (IllegalAccessException | InvocationTargetException failure) {
                throw new IllegalStateException("Cannot read expanded biome storage", failure);
            }
        }

        void write(Chunk chunk, int[] ids) {
            try {
                setter.invoke(chunk, (Object) ids);
            } catch (IllegalAccessException | InvocationTargetException failure) {
                throw new IllegalStateException("Cannot write expanded biome storage", failure);
            }
        }
    }
}
