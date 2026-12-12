package com.shiver.gct_additions.common.world.arcane;

import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.blocks.BlockWarprack;
import com.shiver.gct_additions.common.blocks.WarpedRuinBlocks;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationData.Detonation;
import com.shiver.gct_additions.common.world.structure.StructureSeekAltarStructure;
import com.shiver.gct_additions.common.world.structure.WarpedRuinStructures;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/** Seeded local distortions. A complete column move is committed in one main-thread turn. */
public final class ArcaneTerrainAnomalies {
    private static final Map<Detonation, List<Patch>> PATCHES = new WeakHashMap<>();
    private static final IBlockState AIR = Blocks.AIR.getDefaultState();

    private ArcaneTerrainAnomalies() {}

    private static List<Patch> patches(Detonation event, long worldSeed) {
        List<Patch> cached = PATCHES.get(event);
        if (cached != null) return cached;
        List<Patch> result = new ArrayList<>();
        Random random = new Random(event.seed ^ 0x617263616e65544cL);
        int count = Math.min(96, Math.max(24, event.radius * event.radius / 2100));
        if (event.waveOnly) count = Math.max(2, Math.min(count, event.radius * event.radius / 64));
        double rotation = random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < count; i++) {
            double distance = event.radius * Math.sqrt(0.06 + 0.80 * (i + random.nextDouble()) / count);
            double angle = rotation + i * 2.399963229728653;
            int x = event.center.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = event.center.getZ() + (int) Math.round(Math.sin(angle) * distance);
            int radius = 6 + random.nextInt(6);
            if (event.waveOnly) radius = Math.min(radius, Math.max(2, event.radius / 4));
            int amount = (i & 1) == 0 ? -(4 + random.nextInt(5)) : 7 + random.nextInt(6);
            StructureBoundingBox bounds = new StructureBoundingBox(x - radius - 3, 0, z - radius - 3,
                    x + radius + 3, 255, z + radius + 3);
            if ((!event.waveOnly && distance - radius < event.blastRadius + 8)
                    || WarpedRuinStructures.reservesVillageBounds(worldSeed, bounds)
                    || StructureSeekAltarStructure.terrainAnchor(worldSeed, bounds.minX, bounds.minZ,
                            bounds.maxX, bounds.maxZ, 6) != null) continue;
            result.add(new Patch(x, z, radius, amount));
        }
        PATCHES.put(event, result);
        return result;
    }

    /** Zero for unaffected columns, negative for subsidence, positive for raised islands. */
    public static int displacement(Detonation event, long worldSeed, int x, int z) {
        if (!event.deformTerrain || !event.plague) return 0;
        for (Patch patch : patches(event, worldSeed)) {
            double dx = x - patch.x, dz = z - patch.z;
            double shape = 1.0 - (dx * dx + dz * dz) / (patch.radius * (double) patch.radius);
            if (shape <= 0.12) continue;
            if (patch.amount > 0) return 5 + (int) Math.round((patch.amount - 5) * shape);
            int shift = (int) Math.round(patch.amount * shape);
            if (shift < -1) return shift;
        }
        return 0;
    }

    static int surfaceY(Chunk chunk, int x, int z) {
        int y = Math.min(254, chunk.getTopFilledSegment() + 15);
        while (y > 1) {
            IBlockState state = chunk.getBlockState(x & 15, y, z & 15);
            if (state.getMaterial().blocksMovement() && state.getBlock() != ArcanePlagueBlocks.ASH
                    || state.getMaterial().isLiquid()) return y;
            y--;
        }
        return y;
    }

    static boolean ready(WorldServer world, Detonation event, int x, int z) {
        if (displacement(event, world.getSeed(), x, z) == 0) return true;
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Chunk neighbor = world.getChunkProvider().getLoadedChunk((x + dx) >> 4, (z + dz) >> 4);
            if (neighbor == null || !neighbor.isTerrainPopulated()) return false;
        }
        return true;
    }

    @Nullable
    static Plan prepare(WorldServer world, Chunk chunk, Detonation event, int x, int z,
            ArcaneDetonationEvents.Budget budget) {
        int shift = displacement(event, world.getSeed(), x, z);
        if (shift == 0) return null;
        int surface = surfaceY(chunk, x, z);
        budget.reads -= 32;
        if (surface < 16 || surface + Math.max(shift, 0) + 3 > 250
                || !natural(chunk.getBlockState(x & 15, surface, z & 15).getBlock())) return null;
        int thickness = shift > 0 ? 3 + (int) (event.randomAt(x, 233, z) * 3) : 3;
        int bottom = surface - thickness + 1;
        int targetBottom = bottom + shift;
        int targetTop = surface + shift;
        int minY = Math.min(bottom, targetBottom);
        int maxY = Math.max(surface + 2, targetTop + 2);
        // A deformed land column must not open the side of a liquid pool or remove
        // the support for a neighboring structure. An absent neighbor is never loaded.
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Chunk neighbor = world.getChunkProvider().getLoadedChunk((x + dx) >> 4, (z + dz) >> 4);
            if (neighbor == null || !neighbor.isTerrainPopulated()) return null;
            for (int y = minY - 1; y <= maxY; y++) {
                IBlockState state = neighbor.getBlockState((x + dx) & 15, y, (z + dz) & 15);
                budget.reads--;
                Block block = state.getBlock();
                if (state.getMaterial().isLiquid() || block.hasTileEntity(state)
                        || state.getMaterial().blocksMovement() && !natural(block)) return null;
            }
        }
        IBlockState[] surfaceStates = new IBlockState[thickness + 2];
        for (int y = bottom; y <= surface + 2; y++) {
            IBlockState state = chunk.getBlockState(x & 15, y, z & 15);
            budget.reads--;
            if (y <= surface ? !natural(state.getBlock()) : !movableCover(state)) return null;
            surfaceStates[y - bottom] = state;
        }
        LinkedHashMap<Integer, IBlockState> writes = new LinkedHashMap<>();
        if (shift > 0) {
            for (int y = surface + 1; y <= maxY; y++) {
                IBlockState state = chunk.getBlockState(x & 15, y, z & 15);
                budget.reads--;
                if (!movableCover(state)) return null;
            }
            for (int y = bottom; y <= surface + 2; y++) writes.put(y, AIR);
        } else {
            for (int y = minY; y <= surface; y++) {
                IBlockState state = chunk.getBlockState(x & 15, y, z & 15);
                budget.reads--;
                if (!natural(state.getBlock())) return null;
            }
            for (int y = targetTop + 1; y <= surface + 2; y++) writes.put(y, AIR);
        }
        for (int i = 0; i < surfaceStates.length; i++) {
            writes.put(targetBottom + i, ArcanePlagueBlocks.convert(surfaceStates[i]));
        }
        List<Change> changes = new ArrayList<>();
        for (Map.Entry<Integer, IBlockState> entry : writes.entrySet()) {
            BlockPos pos = new BlockPos(x, entry.getKey(), z);
            IBlockState before = chunk.getBlockState(pos);
            if (before != entry.getValue()) changes.add(new Change(pos, before, entry.getValue()));
        }
        return changes.isEmpty() ? null : new Plan(changes, new BlockPos(x, targetTop + 1, z), shift);
    }

    private static boolean natural(Block block) {
        return block == BlockWarprack.block || block == WarpedRuinBlocks.BOG_CRUST
                || block == WarpedRuinBlocks.RIFT_SHALE || block == WarpedRuinBlocks.FARSTONE
                || block == ArcanePlagueBlocks.WARPRACK || block == ArcanePlagueBlocks.BOG_CRUST
                || block == ArcanePlagueBlocks.RIFT_SHALE || block == ArcanePlagueBlocks.FARSTONE;
    }

    private static boolean movableCover(IBlockState state) {
        Block block = state.getBlock();
        return state.getMaterial() == Material.AIR || block == ArcanePlagueBlocks.ASH
                || block == ArcanePlagueBlocks.BOG_FUNGUS || block == ArcanePlagueBlocks.FLESH_BLOOM
                || block == ArcanePlagueBlocks.RIFT_VINE || block == WarpedRuinBlocks.BOG_FUNGUS
                || block == WarpedRuinBlocks.FLESH_BLOOM || block == WarpedRuinBlocks.RIFT_VINE;
    }

    static final class Plan {
        final List<Change> changes;
        final BlockPos surface;
        final int shift;
        Plan(List<Change> changes, BlockPos surface, int shift) {
            this.changes = changes;
            this.surface = surface;
            this.shift = shift;
        }

        boolean apply(WorldServer world, Chunk chunk, ArcaneDetonationEvents.Budget budget) {
            if (!budget.available() || budget.writes < changes.size() || budget.reads < changes.size()) return false;
            // Validate again if the prepared column yielded to the next tick.
            for (Change change : changes) {
                budget.reads--;
                if (chunk.getBlockState(change.pos) != change.before) return true;
            }
            // The loop intentionally does not yield between removing and placing a slab.
            for (Change change : changes) {
                world.setBlockState(change.pos, change.after, 2);
                budget.writes--;
            }
            if (!world.playerEntities.isEmpty() && (surface.getX() + surface.getZ() & 7) == 0) {
                world.spawnParticle(EnumParticleTypes.BLOCK_DUST, surface.getX() + 0.5, surface.getY(),
                        surface.getZ() + 0.5, 5, 0.35, 0.15, 0.35, shift > 0 ? 0.08 : 0.03,
                        Block.getStateId(ArcanePlagueBlocks.WARPRACK.getDefaultState()));
            }
            chunk.markDirty();
            return true;
        }
    }

    private static final class Change {
        final BlockPos pos;
        final IBlockState before;
        final IBlockState after;
        Change(BlockPos pos, IBlockState before, IBlockState after) {
            this.pos = pos;
            this.before = before;
            this.after = after;
        }
    }

    private static final class Patch {
        final int x, z, radius, amount;
        Patch(int x, int z, int radius, int amount) {
            this.x = x;
            this.z = z;
            this.radius = radius;
            this.amount = amount;
        }
    }
}
