package com.shiver.gct_additions.common.world.arcane;

import com.shiver.gct_additions.common.blocks.BlockArcaneBomb;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import com.shiver.gct_additions.common.world.dimension.WorldWarpedRuin;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** The durable event catalogue. Chunk work can be replayed safely after interruption. */
public final class ArcaneDetonationData extends WorldSavedData {
    private static final String KEY = "gct_additions_arcane_detonations";
    private final List<Detonation> events = new ArrayList<>();

    public ArcaneDetonationData(String name) { super(name); }

    @Nullable
    public static ArcaneDetonationData find(WorldServer world, boolean create) {
        MapStorage storage = world.getPerWorldStorage();
        if (storage == null) return null;
        ArcaneDetonationData data = (ArcaneDetonationData) storage.getOrLoadData(ArcaneDetonationData.class, KEY);
        if (data == null) {
            data = new ArcaneDetonationData(KEY);
            // Cache the empty, clean instance so MapStorage does not hit disk on every tick;
            // saveAllData() only persists dirty entries, so no file is written until start() marks it dirty.
            storage.setData(KEY, data);
        }
        return create || !data.events.isEmpty() ? data : null;
    }

    public static Detonation start(WorldServer world, BlockPos pos) {
        ArcaneDetonationData data = find(world, true);
        for (Detonation event : data.events) {
            if (!event.cancelled && !event.detonated && event.center.equals(pos)) return event;
        }
        Detonation event = new Detonation(UUID.randomUUID(), pos, world.getTotalWorldTime(),
                world.provider.getDimension() == WorldWarpedRuin.DIMID);
        data.events.add(event);
        world.setBlockState(pos, BlockArcaneBomb.block.getDefaultState().withProperty(BlockArcaneBomb.ARMED, true), 2);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityArcaneBomb) ((TileEntityArcaneBomb) tile).arm(event.id, event.startTime);
        world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
        data.markDirty();
        ArcaneDetonationEvents.sendSnapshot(world, event);
        return event;
    }

    public List<Detonation> getEvents() { return events; }

    @Override
    public void readFromNBT(NBTTagCompound root) {
        events.clear();
        NBTTagList list = root.getTagList("Events", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (tag.hasUniqueId("Id")) events.add(new Detonation(tag));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound root) {
        NBTTagList list = new NBTTagList();
        for (Detonation event : events) list.appendTag(event.write());
        root.setInteger("Version", 2);
        root.setTag("Events", list);
        return root;
    }

    public static final class Detonation {
        public final UUID id;
        public final BlockPos center;
        public final long startTime;
        public long detonateTime;
        public final boolean plague;
        public final boolean waveOnly;
        public final int radius;
        public final int fringe;
        public final int blastRadius;
        public final int duration;
        public final long seed;
        public final boolean deformTerrain;
        public final double surfaceFireChance;
        public boolean detonated;
        public boolean cancelled;
        public double entityWaveRadius;
        public boolean entityWaveComplete;
        public final List<RiftSite> rifts = new ArrayList<>();
        private final Map<Long, BitSet> finished = new HashMap<>();
        private final Map<Long, BitSet> terrainFinished = new HashMap<>();
        private final Map<Long, BitSet> landscapeFinished = new HashMap<>();

        Detonation(UUID id, BlockPos center, long start, boolean plague) {
            this(id, center, start, plague, false, Math.max(256, ArcaneDetonationConfig.plagueRadius),
                    Math.max(400, ArcaneDetonationConfig.conversionTicks));
        }

        Detonation(UUID id, BlockPos center, long start, boolean plague, boolean waveOnly, int radius, int duration) {
            this.id = id;
            this.center = center.toImmutable();
            startTime = start;
            detonateTime = waveOnly ? start : start + Math.max(40, ArcaneDetonationConfig.fuseTicks);
            this.plague = plague;
            this.waveOnly = waveOnly;
            this.radius = radius;
            this.duration = duration;
            fringe = waveOnly ? 0 : Math.max(0, ArcaneDetonationConfig.fringeWidth);
            blastRadius = waveOnly ? 0 : Math.max(4, ArcaneDetonationConfig.blastRadius);
            detonated = waveOnly;
            seed = id.getMostSignificantBits() ^ id.getLeastSignificantBits();
            deformTerrain = plague && ArcaneDetonationConfig.terrainAnomalies;
            surfaceFireChance = Math.max(0.0, Math.min(0.1, ArcaneDetonationConfig.surfaceFireChance));
            if (plague) planRifts();
        }

        private Detonation(NBTTagCompound tag) {
            id = tag.getUniqueId("Id");
            center = BlockPos.fromLong(tag.getLong("Center"));
            startTime = tag.getLong("Start");
            detonateTime = tag.getLong("DetonateAt");
            plague = tag.getBoolean("Plague");
            waveOnly = tag.getBoolean("WaveOnly");
            radius = Math.max(waveOnly ? 1 : 256, tag.getInteger("Radius"));
            fringe = waveOnly ? 0 : Math.max(0, tag.getInteger("Fringe"));
            blastRadius = waveOnly ? 0 : Math.max(4, tag.getInteger("BlastRadius"));
            duration = Math.max(waveOnly ? 1 : 400, tag.getInteger("Duration"));
            seed = tag.getLong("Seed");
            // Old events retain their terrain; newly created events opt in explicitly.
            deformTerrain = tag.getBoolean("DeformTerrain");
            surfaceFireChance = tag.hasKey("SurfaceFireChance") ? tag.getDouble("SurfaceFireChance") : 0.006;
            detonated = tag.getBoolean("Detonated");
            cancelled = tag.getBoolean("Cancelled");
            // Legacy detonations start tracking at their current front, rather
            // than applying a new harmful effect to an already converted region.
            entityWaveRadius = tag.hasKey("EntityWaveRadius") ? tag.getDouble("EntityWaveRadius") : -1.0D;
            entityWaveComplete = tag.getBoolean("EntityWaveComplete");
            NBTTagList chunks = tag.getTagList("Finished", 10);
            for (int i = 0; i < chunks.tagCount(); i++) {
                NBTTagCompound entry = chunks.getCompoundTagAt(i);
                finished.put(entry.getLong("Chunk"), BitSet.valueOf(entry.getByteArray("Columns")));
                terrainFinished.put(entry.getLong("Chunk"), BitSet.valueOf(entry.getByteArray("Terrain")));
                landscapeFinished.put(entry.getLong("Chunk"), BitSet.valueOf(entry.getByteArray("Landscape")));
            }
            NBTTagList sites = tag.getTagList("Rifts", 10);
            for (int i = 0; i < sites.tagCount(); i++) rifts.add(new RiftSite(sites.getCompoundTagAt(i)));
        }

        private void planRifts() {
            Random random = new Random(seed);
            int count = 10 + random.nextInt(11);
            // Keep the density of the original blast and its 24-block rift spacing.
            if (waveOnly) count = Math.max(1, (int) Math.round(count * Math.min(1.0, radius * (double) radius / 65536.0)));
            double rotation = random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < count; i++) {
                // Stratified annuli and angular separation avoid a cluster around the blast.
                double distance = radius * Math.sqrt(0.08 + 0.82 * (i + 0.25 + random.nextDouble() * 0.5) / count);
                double angle = rotation + i * 2.399963229728653;
                int x = center.getX() + (int) Math.round(Math.cos(angle) * distance);
                int z = center.getZ() + (int) Math.round(Math.sin(angle) * distance);
                rifts.add(new RiftSite(i, x, z, random.nextFloat() * 360.0F,
                        3.0F + random.nextFloat() * 2.0F, 0.3F + random.nextFloat() * 0.4F));
            }
        }

        public double waveRadius(long time) {
            if (!detonated || time < detonateTime) return 0.0;
            double fraction = Math.min(1.0, (time - detonateTime) / (double) duration);
            return plague ? Math.max(blastRadius, (radius + fringe) * fraction) : blastRadius;
        }

        public double distanceSquared(int x, int z) {
            long dx = (long) x - center.getX();
            long dz = (long) z - center.getZ();
            return dx * dx + dz * dz;
        }

        public boolean affectsColumn(int x, int z) {
            double distance = Math.sqrt(distanceSquared(x, z));
            if (!plague) return distance <= blastRadius;
            if (distance <= radius) return true;
            if (distance >= radius + fringe) return false;
            return randomAt(x, 0, z) < (radius + fringe - distance) / fringe;
        }

        public double randomAt(int x, int y, int z) {
            long value = seed ^ (x * 341873128712L) ^ (z * 132897987541L) ^ (y * 42317861L);
            value = (value ^ (value >>> 33)) * 0xff51afd7ed558ccdL;
            value = (value ^ (value >>> 33)) * 0xc4ceb9fe1a85ec53L;
            return ((value ^ (value >>> 33)) >>> 11) * 0x1.0p-53;
        }

        public BitSet columns(int chunkX, int chunkZ) {
            return finished.computeIfAbsent(ChunkPos.asLong(chunkX, chunkZ), key -> new BitSet(256));
        }

        public boolean overlapsChunk(int chunkX, int chunkZ) {
            int nearX = Math.max(chunkX * 16, Math.min(center.getX(), chunkX * 16 + 15));
            int nearZ = Math.max(chunkZ * 16, Math.min(center.getZ(), chunkZ * 16 + 15));
            double extent = plague ? radius + fringe : blastRadius;
            return distanceSquared(nearX, nearZ) <= extent * extent;
        }

        public BitSet terrainColumns(int chunkX, int chunkZ) {
            return terrainFinished.computeIfAbsent(ChunkPos.asLong(chunkX, chunkZ), key -> new BitSet(256));
        }

        public BitSet landscapeColumns(int chunkX, int chunkZ) {
            return landscapeFinished.computeIfAbsent(ChunkPos.asLong(chunkX, chunkZ), key -> new BitSet(256));
        }

        public NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Id", id);
            tag.setLong("Center", center.toLong());
            tag.setLong("Start", startTime);
            tag.setLong("DetonateAt", detonateTime);
            tag.setLong("Seed", seed);
            tag.setBoolean("DeformTerrain", deformTerrain);
            tag.setDouble("SurfaceFireChance", surfaceFireChance);
            tag.setBoolean("Plague", plague);
            tag.setBoolean("WaveOnly", waveOnly);
            tag.setBoolean("Detonated", detonated);
            tag.setBoolean("Cancelled", cancelled);
            tag.setDouble("EntityWaveRadius", entityWaveRadius);
            tag.setBoolean("EntityWaveComplete", entityWaveComplete);
            tag.setInteger("Radius", radius);
            tag.setInteger("Fringe", fringe);
            tag.setInteger("BlastRadius", blastRadius);
            tag.setInteger("Duration", duration);
            NBTTagList chunks = new NBTTagList();
            for (Map.Entry<Long, BitSet> entry : finished.entrySet()) {
                NBTTagCompound chunk = new NBTTagCompound();
                chunk.setLong("Chunk", entry.getKey());
                chunk.setByteArray("Columns", entry.getValue().toByteArray());
                long position = entry.getKey();
                chunk.setByteArray("Terrain", terrainColumns((int) position, (int) (position >> 32)).toByteArray());
                chunk.setByteArray("Landscape", landscapeColumns((int) position, (int) (position >> 32)).toByteArray());
                chunks.appendTag(chunk);
            }
            tag.setTag("Finished", chunks);
            NBTTagList sites = new NBTTagList();
            for (RiftSite site : rifts) sites.appendTag(site.write());
            tag.setTag("Rifts", sites);
            return tag;
        }
    }

    public static final class RiftSite {
        public final int index;
        public final int x;
        public final int z;
        public final float yaw;
        public final float height;
        public final float width;
        public boolean spawned;
        int searchCursor;
        @Nullable public BlockPos position;

        RiftSite(int index, int x, int z, float yaw, float height, float width) {
            this.index = index;
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            this.height = height;
            this.width = width;
        }

        private RiftSite(NBTTagCompound tag) {
            this(tag.getInteger("Index"), tag.getInteger("X"), tag.getInteger("Z"),
                    tag.getFloat("Yaw"), tag.getFloat("Height"), tag.getFloat("Width"));
            spawned = tag.getBoolean("Spawned");
            searchCursor = Math.max(0, tag.getInteger("SearchCursor"));
            position = tag.hasKey("Position", 4) ? BlockPos.fromLong(tag.getLong("Position")) : null;
        }

        private NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Index", index);
            tag.setInteger("X", x);
            tag.setInteger("Z", z);
            tag.setFloat("Yaw", yaw);
            tag.setFloat("Height", height);
            tag.setFloat("Width", width);
            tag.setBoolean("Spawned", spawned);
            tag.setInteger("SearchCursor", searchCursor);
            if (position != null) tag.setLong("Position", position.toLong());
            return tag;
        }
    }
}
