package com.shiver.gct_additions.common.world.structure;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** Bounded working set; each 512x512 region is saved independently. */
final class StructureRegionStore {
    private static final int REGION_SHIFT = 9;
    private static final int CELL_SHIFT = 6;
    private static final int MAX_LOADED_REGIONS = 128;
    private final Path directory;
    private final LinkedHashMap<Long, Region> loaded = new LinkedHashMap<>(16, 0.75F, true);

    StructureRegionStore(Path directory) {
        this.directory = directory;
    }

    boolean intersects(StructureBoundingBox candidate) {
        for (int x = candidate.minX >> REGION_SHIFT; x <= candidate.maxX >> REGION_SHIFT; x++) {
            for (int z = candidate.minZ >> REGION_SHIFT; z <= candidate.maxZ >> REGION_SHIFT; z++) {
                if (region(x, z).intersects(candidate)) return true;
            }
        }
        return false;
    }

    void add(StructureBoundingBox box) {
        // Store a crossing box in every touched region, so querying never needs a global directory.
        for (int x = box.minX >> REGION_SHIFT; x <= box.maxX >> REGION_SHIFT; x++) {
            for (int z = box.minZ >> REGION_SHIFT; z <= box.maxZ >> REGION_SHIFT; z++) {
                Region region = region(x, z);
                if (!region.contains(box)) {
                    region.add(new StructureBoundingBox(box));
                    region.dirty = true;
                }
            }
        }
    }

    private Region region(int x, int z) {
        long key = ChunkPos.asLong(x, z);
        Region region = loaded.get(key);
        if (region != null) return region;
        if (loaded.size() == MAX_LOADED_REGIONS) {
            Iterator<Map.Entry<Long, Region>> iterator = loaded.entrySet().iterator();
            Map.Entry<Long, Region> oldest = iterator.next();
            save(oldest.getKey(), oldest.getValue());
            iterator.remove();
        }
        region = new Region();
        try {
            NBTTagCompound tag = CompressedStreamTools.read(file(key).toFile());
            if (tag != null) {
                NBTTagList list = tag.getTagList("bounds", 11);
                for (int i = 0; i < list.tagCount(); i++) {
                    int[] values = list.getIntArrayAt(i);
                    if (values.length != 6) throw new IOException("Invalid structure bounds in " + file(key));
                    region.add(new StructureBoundingBox(values));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load structure region " + file(key), e);
        }
        loaded.put(key, region);
        return region;
    }

    void flush() {
        loaded.forEach(this::save);
    }

    private Path file(long key) {
        return directory.resolve("r." + (int) key + "." + (int) (key >> 32) + ".dat");
    }

    private void save(long key, Region region) {
        if (!region.dirty) return;
        Path destination = file(key);
        Path temporary = destination.resolveSibling(destination.getFileName() + ".tmp");
        try {
            Files.createDirectories(directory);
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("bounds", writeBounds(region.bounds));
            CompressedStreamTools.write(tag, temporary.toFile());
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            region.dirty = false;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save structure region " + destination, e);
        }
    }

    static NBTTagList writeBounds(List<StructureBoundingBox> boxes) {
        NBTTagList list = new NBTTagList();
        for (StructureBoundingBox box : boxes) {
            list.appendTag(new NBTTagIntArray(new int[] {
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ
            }));
        }
        return list;
    }

    private static final class Region {
        private final List<StructureBoundingBox> bounds = new ArrayList<>();
        private final Long2ObjectOpenHashMap<List<StructureBoundingBox>> index = new Long2ObjectOpenHashMap<>();
        private boolean dirty;

        private void add(StructureBoundingBox box) {
            bounds.add(box);
            for (int x = box.minX >> CELL_SHIFT; x <= box.maxX >> CELL_SHIFT; x++) {
                for (int z = box.minZ >> CELL_SHIFT; z <= box.maxZ >> CELL_SHIFT; z++) {
                    long key = ChunkPos.asLong(x, z);
                    List<StructureBoundingBox> bucket = index.get(key);
                    if (bucket == null) {
                        bucket = new ArrayList<>();
                        index.put(key, bucket);
                    }
                    bucket.add(box);
                }
            }
        }

        private boolean contains(StructureBoundingBox box) {
            List<StructureBoundingBox> bucket = index.get(ChunkPos.asLong(box.minX >> CELL_SHIFT, box.minZ >> CELL_SHIFT));
            if (bucket == null) return false;
            for (StructureBoundingBox existing : bucket) {
                if (existing.minX == box.minX && existing.minY == box.minY && existing.minZ == box.minZ
                        && existing.maxX == box.maxX && existing.maxY == box.maxY && existing.maxZ == box.maxZ) return true;
            }
            return false;
        }

        private boolean intersects(StructureBoundingBox box) {
            for (int x = box.minX >> CELL_SHIFT; x <= box.maxX >> CELL_SHIFT; x++) {
                for (int z = box.minZ >> CELL_SHIFT; z <= box.maxZ >> CELL_SHIFT; z++) {
                    List<StructureBoundingBox> bucket = index.get(ChunkPos.asLong(x, z));
                    if (bucket != null) {
                        for (StructureBoundingBox existing : bucket) {
                            if (existing.intersectsWith(box)) return true;
                        }
                    }
                }
            }
            return false;
        }
    }
}
