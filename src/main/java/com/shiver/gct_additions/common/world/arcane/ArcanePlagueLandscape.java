package com.shiver.gct_additions.common.world.arcane;

import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.blocks.PlagueLandscapeBlocks;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationData.Detonation;
import com.shiver.gct_additions.common.world.biome.ArcanePlagueBiomes;
import com.shiver.gct_additions.common.world.dimension.WorldWarpedRuin;
import com.shiver.gct_additions.common.world.structure.StructureSeekAltarStructure;
import com.shiver.gct_additions.common.world.structure.WarpedRuinStructures;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** Permanent, seeded surface growth that can safely resume on already converted land. */
public final class ArcanePlagueLandscape {
    private static final int CELL_SIZE = 24;
    private static final int MAX_HEIGHT = 15;
    private static final Map<Detonation, Map<Long, Cluster>> CLUSTERS = new WeakHashMap<>();

    private ArcanePlagueLandscape() {}

    /** No world access: the conversion worker can cheaply ignore empty columns. */
    public static boolean candidate(Detonation event, int x, int z) {
        return event.plague && event.affectsColumn(x, z)
                && (rubble(event, x, z) || scar(event, x, z) || !shape(event, x, z).isEmpty());
    }

    /** Caller reserves at least 1024 reads before entering this bounded preparation. */
    @Nullable
    public static Plan prepare(WorldServer world, Chunk chunk, Detonation event, int x, int z,
            ArcaneDetonationEvents.Budget budget) {
        if (!event.plague || !event.affectsColumn(x, z) || world.provider.getDimension() != WorldWarpedRuin.DIMID
                || chunk.x != x >> 4 || chunk.z != z >> 4 || !chunk.isTerrainPopulated()
                || !ArcanePlagueBiomes.isPlagued(ArcaneBiomeAccess.getBiome(chunk, (x & 15) + (z & 15) * 16))) return null;
        Map<Integer, EnumFacing> silhouette = shape(event, x, z);
        boolean scatter = rubble(event, x, z);
        boolean fractured = scar(event, x, z) || !silhouette.isEmpty();
        if (silhouette.isEmpty() && !scatter && !fractured) return null;
        StructureBoundingBox protectedArea = new StructureBoundingBox(x - 2, 0, z - 2, x + 2, 255, z + 2);
        if (WarpedRuinStructures.reservesVillageBounds(world.getSeed(), protectedArea)
                || StructureSeekAltarStructure.terrainAnchor(world.getSeed(), x - 2, z - 2, x + 2, z + 2, 4) != null) return null;
        int ground = surface(chunk, x, z, budget);
        if (ground < 2 || ground + MAX_HEIGHT >= 254) return null;
        BlockPos supportPos = new BlockPos(x, ground, z);
        IBlockState support = chunk.getBlockState(supportPos);
        budget.reads--;
        if (!substrate(support.getBlock()) || support.getBlock().hasTileEntity(support)
                || !support.isFullCube() || support.getBlockHardness(world, supportPos) < 0.0F) return null;
        LinkedHashMap<BlockPos, IBlockState> expected = new LinkedHashMap<>();
        if (fractured) expected.put(supportPos, PlagueLandscapeBlocks.SCARRED_GROUND.getDefaultState());
        for (Map.Entry<Integer, EnumFacing> layer : silhouette.entrySet()) {
            IBlockState state = layer.getValue() == null ? PlagueLandscapeBlocks.SPINE_ROCK.getDefaultState()
                    : PlagueLandscapeBlocks.TIP.getDefaultState().withProperty(PlagueLandscapeBlocks.FACING, layer.getValue());
            expected.put(new BlockPos(x, ground + layer.getKey(), z), state);
        }
        if (silhouette.isEmpty() && scatter) {
            expected.put(supportPos.up(), PlagueLandscapeBlocks.RUBBLE.getDefaultState());
        }
        List<Change> changes = new ArrayList<>();
        for (Map.Entry<BlockPos, IBlockState> entry : expected.entrySet()) {
            IBlockState before = chunk.getBlockState(entry.getKey());
            budget.reads--;
            if (before.equals(entry.getValue())) continue;
            // Only the original natural substrate can be recolored. New spires
            // grow into air, never through buildings, liquids, ore or vegetation.
            boolean groundChange = entry.getKey().equals(supportPos);
            if (groundChange ? !substrate(before.getBlock()) : before.getMaterial() != Material.AIR) return null;
            if (before.getBlock().hasTileEntity(before) || before.getBlockHardness(world, entry.getKey()) < 0.0F) return null;
            changes.add(new Change(entry.getKey(), before, entry.getValue()));
        }
        return changes.isEmpty() ? null : new Plan(changes);
    }

    private static boolean rubble(Detonation event, int x, int z) {
        return event.randomAt(x, 709, z) < 0.009D;
    }

    private static boolean scar(Detonation event, int x, int z) {
        return event.randomAt(Math.floorDiv(x, 5), 727, Math.floorDiv(z, 5)) < 0.18D
                && event.randomAt(x, 733, z) < 0.45D;
    }

    private static int surface(Chunk chunk, int x, int z, ArcaneDetonationEvents.Budget budget) {
        int top = Math.min(254, chunk.getTopFilledSegment() + 15);
        for (int y = top; y > 1; y--) {
            IBlockState state = chunk.getBlockState(x & 15, y, z & 15);
            budget.reads--;
            Block block = state.getBlock();
            // Removing a work item or reloading its chunk must not make a new
            // spire's top into the next generation's ground level.
            if (ornament(block) || block == ArcanePlagueBlocks.ASH || state.getMaterial() == Material.AIR) continue;
            return substrate(block) ? y : -1;
        }
        return -1;
    }

    private static boolean substrate(Block block) {
        return block == ArcanePlagueBlocks.WARPRACK || block == ArcanePlagueBlocks.BOG_CRUST
                || block == ArcanePlagueBlocks.RIFT_SHALE || block == ArcanePlagueBlocks.FARSTONE
                || block == PlagueLandscapeBlocks.SCARRED_GROUND;
    }

    private static boolean ornament(Block block) {
        return block == PlagueLandscapeBlocks.SPINE_ROCK || block == PlagueLandscapeBlocks.TIP
                || block == PlagueLandscapeBlocks.RUBBLE;
    }

    /** Desired layers relative to a column's original natural ground, not its heightmap. */
    private static Map<Integer, EnumFacing> shape(Detonation event, int x, int z) {
        Map<Integer, EnumFacing> layers = new HashMap<>();
        int cellX = Math.floorDiv(x, CELL_SIZE), cellZ = Math.floorDiv(z, CELL_SIZE);
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Cluster cluster = cluster(event, cellX + dx, cellZ + dz);
            for (Spike spike : cluster.spikes) {
                if (x < spike.minX || x > spike.maxX || z < spike.minZ || z > spike.maxZ) continue;
                for (int y = 1; y <= spike.height; y++) {
                    if (!inSpike(spike, y, x, z)) continue;
                    // A solid stem wins where one spike overlaps another's cap.
                    if (y != spike.height) layers.put(y, null);
                    else if (!layers.containsKey(y)) layers.put(y, spike.facing);
                }
            }
        }
        return layers;
    }

    private static boolean inSpike(Spike spike, int y, int x, int z) {
        int centerX = spike.x + (int) Math.round(spike.leanX * y);
        int centerZ = spike.z + (int) Math.round(spike.leanZ * y);
        double radius = spike.radius * (1.0D - (y - 1.0D) / spike.height);
        double sx = x - centerX, sz = z - centerZ;
        if (sx * sx + sz * sz <= radius * radius + 0.10D) return true;
        if (y == spike.height) return false;
        // The narrowing tip can move a voxel between successive layers. Bridge
        // that step on the lower layer, including an L bend for diagonal lean,
        // so the next layer always has a face-connected support beneath it.
        int nextX = spike.x + (int) Math.round(spike.leanX * (y + 1));
        int nextZ = spike.z + (int) Math.round(spike.leanZ * (y + 1));
        return z == centerZ && x >= Math.min(centerX, nextX) && x <= Math.max(centerX, nextX)
                || x == nextX && z >= Math.min(centerZ, nextZ) && z <= Math.max(centerZ, nextZ);
    }

    private static Cluster cluster(Detonation event, int cellX, int cellZ) {
        Map<Long, Cluster> cache = CLUSTERS.computeIfAbsent(event, key -> new HashMap<>());
        long key = ChunkPos.asLong(cellX, cellZ);
        Cluster cached = cache.get(key);
        if (cached != null) return cached;
        Random random = new Random(event.seed ^ (cellX * 341873128712L) ^ (cellZ * 132897987541L) ^ 0x504c41475545524cL);
        List<Spike> spikes = new ArrayList<>();
        if (random.nextDouble() < 0.70D) {
            int anchorX = cellX * CELL_SIZE + 5 + random.nextInt(14);
            int anchorZ = cellZ * CELL_SIZE + 5 + random.nextInt(14);
            int count = 3 + random.nextInt(4);
            boolean giant = random.nextInt(12) == 0;
            double rotation = random.nextDouble() * Math.PI * 2.0D;
            for (int i = 0; i < count; i++) {
                double angle = rotation + i * 2.399963229728653D;
                double spread = i == 0 ? 0.0D : 2.0D + random.nextDouble() * 3.0D;
                int sx = anchorX + (int) Math.round(Math.cos(angle) * spread);
                int sz = anchorZ + (int) Math.round(Math.sin(angle) * spread);
                int height = i == 0 && giant ? 12 + random.nextInt(4) : 3 + random.nextInt(i == 0 ? 7 : 5);
                double radius = height >= 10 ? 2.1D : height >= 7 ? 1.65D : 1.15D;
                double lean = 0.12D + random.nextDouble() * 0.28D;
                spikes.add(new Spike(sx, sz, height, radius, Math.cos(angle) * lean, Math.sin(angle) * lean));
            }
        }
        Cluster result = new Cluster(spikes);
        cache.put(key, result);
        return result;
    }

    public static final class Plan {
        private final List<Change> changes;

        private Plan(List<Change> changes) { this.changes = changes; }

        /** A column is small enough to commit atomically within the normal budget. */
        public boolean apply(WorldServer world, Chunk chunk, ArcaneDetonationEvents.Budget budget) {
            if (!budget.available() || budget.writes < changes.size() || budget.reads < changes.size()) return false;
            if (world.getChunkProvider().getLoadedChunk(chunk.x, chunk.z) != chunk || chunk.unloadQueued) return false;
            for (Change change : changes) {
                budget.reads--;
                if (!chunk.getBlockState(change.pos).equals(change.before)) return true;
            }
            for (Change change : changes) {
                world.setBlockState(change.pos, change.after, 2);
                budget.writes--;
            }
            chunk.markDirty();
            return true;
        }
    }

    private static final class Change {
        final BlockPos pos;
        final IBlockState before, after;
        Change(BlockPos pos, IBlockState before, IBlockState after) {
            this.pos = pos;
            this.before = before;
            this.after = after;
        }
    }

    private static final class Cluster {
        final List<Spike> spikes;
        Cluster(List<Spike> spikes) { this.spikes = spikes; }
    }

    private static final class Spike {
        final int x, z, height, minX, maxX, minZ, maxZ;
        final double radius, leanX, leanZ;
        final EnumFacing facing;
        Spike(int x, int z, int height, double radius, double leanX, double leanZ) {
            this.x = x;
            this.z = z;
            this.height = height;
            this.radius = radius;
            this.leanX = leanX;
            this.leanZ = leanZ;
            int tipX = x + (int) Math.round(leanX * height);
            int tipZ = z + (int) Math.round(leanZ * height);
            int reach = (int) Math.ceil(radius);
            minX = Math.min(x, tipX) - reach;
            maxX = Math.max(x, tipX) + reach;
            minZ = Math.min(z, tipZ) - reach;
            maxZ = Math.max(z, tipZ) + reach;
            facing = Math.abs(leanX) > Math.abs(leanZ)
                    ? leanX > 0 ? EnumFacing.EAST : EnumFacing.WEST
                    : leanZ > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH;
        }
    }
}
