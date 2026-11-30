package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.common.blocks.BlockLunarGrass;
import com.shiver.gct_additions.common.blocks.BlockLunarSoil;
import com.shiver.gct_additions.common.blocks.BlockStarGrass;
import com.shiver.gct_additions.common.blocks.BlockStarSoil;
import com.shiver.gct_additions.common.blocks.GctAdditionsStarlandWood.Species;
import com.shiver.gct_additions.common.world.biome.StarlandBiomes;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockVine;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.TerrainGen;

public final class StarlandTrees {
    private static final int WORLDGEN_FLAGS = 2 | 16;

    private StarlandTrees() {}

    public static void decorate(World world, Random random, int blockX, int blockZ) {
        BlockPos origin = new BlockPos(blockX, 0, blockZ);
        if (!TerrainGen.decorate(world, random, origin, DecorateBiomeEvent.Decorate.EventType.TREE)) {
            return;
        }
        for (int attempt = 0; attempt < 13; attempt++) {
            BlockPos column = origin.add(8 + random.nextInt(16), 0, 8 + random.nextInt(16));
            Biome biome = world.getBiome(column);
            Species species = speciesForBiome(biome, attempt);
            if (species == null || !world.isBlockLoaded(column)) {
                continue;
            }
            BlockPos base = world.getHeight(column);
            if (world.getBlockState(base.down()).getBlock() == biome.topBlock.getBlock()) {
                grow(world, random, base, species);
            }
        }
    }

    private static Species speciesForBiome(Biome biome, int attempt) {
        if (biome == StarlandBiomes.STARLIT_WOODLAND || biome == StarlandBiomes.STAR_CLUSTER_WOODLAND) {
            return attempt < (biome == StarlandBiomes.STAR_CLUSTER_WOODLAND ? 10 : 8) ? Species.ASTRIPE : null;
        }
        if (biome == StarlandBiomes.LUSH_MOONLIGHT_MOUNTAINS) {
            return attempt < 5 ? Species.MOONSTRAIN : null;
        }
        if (biome == StarlandBiomes.MIDNIGHT_RAINFOREST) {
            return Species.LIDUES;
        }
        return biome == StarlandBiomes.PALE_RAINFOREST ? Species.FADED_LIDUES : null;
    }

    public static boolean isStarlandSoil(IBlockState state) {
        return state.getBlock() == BlockStarGrass.block || state.getBlock() == BlockStarSoil.block
                || state.getBlock() == BlockLunarGrass.block || state.getBlock() == BlockLunarSoil.block;
    }

    public static boolean grow(World world, Random random, BlockPos base, Species species) {
        BlockPos ground = base.down();
        IBlockState soil = world.getBlockState(ground);
        if (!isStarlandSoil(soil) && !soil.getBlock().canSustainPlant(soil, world, ground, EnumFacing.UP,
                (IPlantable) species.sapling)) {
            return false;
        }

        Tree tree = new Tree(species);
        int height = (species == Species.ASTRIPE ? 11 + random.nextInt(8)
                : species == Species.MOONSTRAIN ? 7 + random.nextInt(4)
                : species == Species.LIDUES ? 14 + random.nextInt(21) : 16 + random.nextInt(25))
                - (species == Species.MOONSTRAIN ? 1 : 2);
        int radius = species == Species.MOONSTRAIN ? 3 : species == Species.ASTRIPE ? 4 : 5;
        EnumFacing bend = EnumFacing.Plane.HORIZONTAL.random(random);
        BlockPos crown = base;
        BlockPos[] trunk = new BlockPos[height];
        for (int y = 0; y < height; y++) {
            crown = crown.up();
            if (species == Species.ASTRIPE && (y == height / 3 || y == height * 2 / 3)) {
                tree.blocks.put(crown.down(), tree.log);
                crown = crown.offset(bend);
                bend = bend.rotateY();
            }
            trunk[y] = crown.down();
            tree.blocks.put(trunk[y], tree.log);
            if (species.vine != null && y < height - 4) {
                tree.blocks.put(base.east().up(y), tree.log);
                tree.blocks.put(base.south().up(y), tree.log);
            }
        }
        tree.crown(crown.down(2), radius, species == Species.MOONSTRAIN ? 2 : 3);
        if (species != Species.MOONSTRAIN) {
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                BlockPos root = trunk[height - 3 - random.nextInt(4)];
                BlockPos end = tree.branch(root, side, 2 + random.nextInt(3), true);
                tree.crown(end, radius - 1, 2);
                if (species.vine != null) {
                    tree.vines(random, end, radius - 1);
                }
            }
        }
        if (species.vine != null) {
            tree.vines(random, crown.down(2), radius);
        }
        return tree.place(world, base);
    }

    private static final class Tree {
        final Species species;
        final IBlockState log;
        final IBlockState leaf;
        final Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();

        Tree(Species species) {
            this.species = species;
            this.log = species.log.getDefaultState();
            this.leaf = species.leaves.getDefaultState().withProperty(BlockLeaves.DECAYABLE, true);
        }

        BlockPos branch(BlockPos start, EnumFacing direction, int length, boolean rising) {
            IBlockState horizontal = log.withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.fromFacingAxis(direction.getAxis()));
            BlockPos pos = start;
            for (int step = 0; step < length; step++) {
                pos = pos.offset(direction);
                blocks.put(pos, horizontal);
                if (rising && step % 2 == 0) {
                    pos = pos.up();
                    blocks.put(pos, log);
                }
            }
            return pos;
        }

        void crown(BlockPos center, int radius, int halfHeight) {
            for (int y = -halfHeight; y <= halfHeight; y++) {
                int width = Math.max(radius - Math.abs(y), 1);
                for (int x = -width; x <= width; x++) {
                    for (int z = -width; z <= width; z++) {
                        if (x * x + z * z <= width * width + 1) {
                            blocks.putIfAbsent(center.add(x, y, z), leaf);
                        }
                    }
                }
            }
        }

        void vines(Random random, BlockPos center, int radius) {
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                if (random.nextInt(4) == 0) {
                    continue;
                }
                BlockPos pos = center.offset(side, radius + 1);
                IBlockState vine = species.vine.getDefaultState()
                        .withProperty(BlockVine.getPropertyFor(side.getOpposite()), true);
                for (int length = 2 + random.nextInt(7); length > 0; length--) {
                    blocks.putIfAbsent(pos, vine);
                    pos = pos.down();
                }
            }
        }

        boolean place(World world, BlockPos base) {
            for (Map.Entry<BlockPos, IBlockState> entry : blocks.entrySet()) {
                BlockPos pos = entry.getKey();
                if (pos.getY() < 1 || pos.getY() >= world.getHeight() || !world.isBlockLoaded(pos)) {
                    return false;
                }
                IBlockState existing = world.getBlockState(pos);
                if (!canReplace(world, base, pos, existing)
                        && entry.getValue().getBlock() != species.vine) {
                    return false;
                }
            }
            for (Map.Entry<BlockPos, IBlockState> entry : blocks.entrySet()) {
                BlockPos pos = entry.getKey();
                if (entry.getValue().getBlock() != species.vine || world.isAirBlock(pos)) {
                    world.setBlockState(pos, entry.getValue(), WORLDGEN_FLAGS);
                }
            }
            return true;
        }

        private boolean canReplace(World world, BlockPos base, BlockPos pos, IBlockState state) {
            return world.isAirBlock(pos) || pos.equals(base) && state.getBlock() == species.sapling
                    || state.getBlock().isLeaves(state, world, pos)
                    || state.getMaterial() == Material.VINE
                    || state.getMaterial() == Material.PLANTS && state.getBlock().isReplaceable(world, pos);
        }
    }
}
