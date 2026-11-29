package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.BlockDreamwoodLeaves;
import com.shiver.gct_additions.common.blocks.BlockDreamwoodLog;
import com.shiver.gct_additions.common.blocks.BlockReversedDreamwoodLeaves;
import com.shiver.gct_additions.common.blocks.BlockReversedDreamwoodLog;
import com.shiver.gct_additions.common.blocks.GctAdditionsAlfheimWood.Species;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.TerrainGen;

final class AlfheimTreeGenerator {
    private static final int MAX_ATTEMPTS = 9;
    private static final Species[] RAINBOW_WOODS = {
            Species.RED, Species.ORANGE, Species.YELLOW, Species.GREEN,
            Species.CYAN, Species.BLUE, Species.PURPLE
    };
    private static final Tree OAK = new Tree(Species.ELVEN_OAK, Shape.FULL_ROUND, 6, 6);
    private static final Tree SPIRITUAL = new Tree(Species.SPIRITUAL, Shape.OVAL, 9, 11);
    private static final Tree AEROFEATH = new Tree(Species.AEROFEATH, Shape.SPIRE, 9, 9);
    private static final Tree YOD = new Tree(Species.YOD, Shape.SPIRE, 12, 12);
    private static final Tree BUSH = new Tree(Species.ELVEN_BUSH, Shape.BUSH, 3, 3);
    private static final Tree DREAMWOOD = new Tree(Shape.ROUND, 7, 9);
    private static final Tree TALL_DREAMWOOD = new Tree(Shape.FULL_ROUND, 16, 18);
    private static final Tree REVERSED_DREAMWOOD = new Tree(BlockReversedDreamwoodLog.block.getDefaultState(),
            BlockReversedDreamwoodLeaves.block.getDefaultState(), Shape.ROUND, 5, 5);
    private static final Tree[] RAINBOW = rainbowTrees();

    private AlfheimTreeGenerator() {
    }

    static void generate(Random random, int blockX, int blockZ, World world) {
        BlockPos origin = new BlockPos(blockX, 0, blockZ);
        if (!TerrainGen.decorate(world, random, origin, DecorateBiomeEvent.Decorate.EventType.TREE)) {
            return;
        }
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            int x = blockX + 8 + random.nextInt(16);
            int z = blockZ + 8 + random.nextInt(16);
            BlockPos column = new BlockPos(x, 0, z);
            if (!world.isBlockLoaded(column)) {
                continue;
            }
            Biome biome = world.getBiome(column);
            ResourceLocation id = biome.getRegistryName();
            if (id == null || !Tags.MOD_ID.equals(id.getNamespace())) {
                continue;
            }
            Tree tree = selectTree(id.getPath(), attempt, random);
            if (tree == null) {
                continue;
            }
            BlockPos base = world.getHeight(column);
            if (base.getY() > 0 && world.getBlockState(base.down()).getBlock() == biome.topBlock.getBlock()) {
                tree.generate(world, random, base);
            }
        }
    }

    private static Tree selectTree(String biome, int attempt, Random random) {
        switch (biome) {
            case "dream_fields":
                return attempt < 7 ? (random.nextInt(5) < 3 ? TALL_DREAMWOOD : DREAMWOOD) : null;
            case "flower_fields":
                return attempt < 3 ? commonTree(random) : null;
            case "alfheim_plain":
                return attempt < 4 ? commonTree(random) : null;
            case "alfheim_forest":
                return attempt < 8 ? commonTree(random) : null;
            case "alfheim_plain_hill":
                return attempt < 6 ? (random.nextInt(5) < 3 ? AEROFEATH : OAK) : null;
            case "radiant_highlands":
                if (attempt >= 7) {
                    return null;
                }
                int highlandChoice = random.nextInt(12);
                return highlandChoice < 8 ? YOD : highlandChoice < 10 ? AEROFEATH : OAK;
            case "rainbow_forest":
                return random.nextInt(10) < 9 ? RAINBOW[random.nextInt(RAINBOW.length)] : commonTree(random);
            case "reversed_forest":
                return attempt < 3 ? REVERSED_DREAMWOOD : null;
            case "elven_oasis":
                return attempt < 7 ? BUSH : null;
            case "alfheim_desert_richland":
                return attempt < 2 ? OAK : null;
            default:
                return null;
        }
    }

    private static Tree commonTree(Random random) {
        int choice = random.nextInt(20);
        return choice < 11 ? OAK : choice < 19 ? SPIRITUAL : DREAMWOOD;
    }

    private static Tree[] rainbowTrees() {
        Tree[] trees = new Tree[RAINBOW_WOODS.length];
        for (int i = 0; i < trees.length; i++) {
            trees[i] = new Tree(RAINBOW_WOODS[i], Shape.IRREGULAR, 6, 14);
        }
        return trees;
    }

    private enum Shape {
        ROUND, FULL_ROUND, OVAL, SPIRE, BUSH, IRREGULAR
    }

    private static final class Tree {
        private final IBlockState log;
        private final IBlockState leaves;
        private final Shape shape;
        private final int minHeight;
        private final int maxHeight;

        private Tree(Species wood, Shape shape, int minHeight, int maxHeight) {
            this(wood.log.getDefaultState(), wood.leaves.getDefaultState(), shape, minHeight, maxHeight);
        }

        private Tree(Shape shape, int minHeight, int maxHeight) {
            this(BlockDreamwoodLog.block.getDefaultState(), BlockDreamwoodLeaves.block.getDefaultState(),
                    shape, minHeight, maxHeight);
        }

        private Tree(IBlockState log, IBlockState leaves, Shape shape, int minHeight, int maxHeight) {
            this.log = log;
            this.leaves = leaves;
            this.shape = shape;
            this.minHeight = minHeight;
            this.maxHeight = maxHeight;
        }

        private void generate(World world, Random random, BlockPos base) {
            int height = minHeight + random.nextInt(maxHeight - minHeight + 1);
            if (base.getY() + height > world.getHeight()) {
                return;
            }
            Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();
            switch (shape) {
                case ROUND:
                    ellipsoid(blocks, base.up(height - 4), 2, 4);
                    trunk(blocks, base, height - 1);
                    break;
                case FULL_ROUND:
                    double radius = height >= 16 ? 4.35 : 2.10;
                    int crownHeight = height >= 16 ? 10 : 5;
                    ellipsoid(blocks, base.up(height - crownHeight), radius, crownHeight);
                    trunk(blocks, base, height - 1);
                    break;
                case OVAL:
                    ellipsoid(blocks, base.up(height - 7), 2.20, 7);
                    trunk(blocks, base, height - 1);
                    break;
                case SPIRE:
                    spire(blocks, base, height);
                    trunk(blocks, base, height - 1);
                    break;
                case BUSH:
                    foliageDisk(blocks, base, 1, 2);
                    foliageDisk(blocks, base.up(), 2, 5);
                    foliageDisk(blocks, base.up(2), 1, 2);
                    blocks.put(base.up(), log);
                    break;
                case IRREGULAR:
                    irregular(blocks, base, height, random);
                    break;
            }

            for (Map.Entry<BlockPos, IBlockState> entry : blocks.entrySet()) {
                BlockPos pos = entry.getKey();
                boolean trunk = entry.getValue().getBlock() == log.getBlock();
                if (!world.isBlockLoaded(pos) || !canPlace(world, pos, trunk)) {
                    return;
                }
            }
            for (Map.Entry<BlockPos, IBlockState> entry : blocks.entrySet()) {
                BlockPos pos = entry.getKey();
                IBlockState existing = world.getBlockState(pos);
                if (!existing.getBlock().isLeaves(existing, world, pos)) {
                    world.setBlockState(pos, entry.getValue(), 2);
                }
            }
        }

        private boolean canPlace(World world, BlockPos pos, boolean trunk) {
            if (AlfheimVegetation.isBelowWaterSurface(world, pos)) {
                return false;
            }
            IBlockState existing = world.getBlockState(pos);
            return existing.getBlock().isAir(existing, world, pos)
                    || existing.getMaterial() == Material.PLANTS && existing.getBlock().isReplaceable(world, pos)
                    || existing.getMaterial() == Material.VINE
                    || !trunk && existing.getBlock().isLeaves(existing, world, pos);
        }

        private void trunk(Map<BlockPos, IBlockState> blocks, BlockPos base, int height) {
            for (int y = 0; y < height; y++) {
                blocks.put(base.up(y), log);
            }
        }

        private void ellipsoid(Map<BlockPos, IBlockState> blocks, BlockPos base, double radius, int height) {
            int extent = (int) Math.ceil(radius);
            for (int y = 0; y < height; y++) {
                double offset = (2.0 * (y + 0.5) - height) / height;
                int radiusSquared = (int) Math.round(radius * radius * (1.0 - offset * offset));
                foliageDisk(blocks, base.up(y), extent, radiusSquared);
            }
        }

        private void spire(Map<BlockPos, IBlockState> blocks, BlockPos base, int height) {
            int crownStart = height / 3;
            int crownHeight = height - crownStart;
            int lowerRadius = height >= 12 ? 3 : 2;
            for (int y = 0; y < crownHeight; y++) {
                double radius = (crownHeight - 1 - y) * (double) lowerRadius / (crownHeight - 1);
                foliageDisk(blocks, base.up(crownStart + y), lowerRadius, (int) Math.round(radius * radius));
            }
        }

        private void irregular(Map<BlockPos, IBlockState> blocks, BlockPos base, int height, Random random) {
            EnumFacing direction = EnumFacing.Plane.HORIZONTAL.random(random);
            BlockPos crown = base.offset(direction).up(height - 5);
            double radius = height >= 10 ? 3.25 : 2.25;
            ellipsoid(blocks, crown, radius, 5);
            EnumFacing branch = random.nextBoolean() ? direction.rotateY() : direction.rotateYCCW();
            BlockPos branchStart = base.up(height - 4);
            BlockPos branchEnd = branchStart.offset(branch, 2);
            ellipsoid(blocks, branchEnd.down(2), radius - 0.75, 4);
            trunk(blocks, base, height - 2);
            IBlockState sideLog = log.withProperty(BlockLog.LOG_AXIS,
                    direction.getAxis() == EnumFacing.Axis.X ? BlockLog.EnumAxis.X : BlockLog.EnumAxis.Z);
            blocks.put(base.offset(direction).up(height - 3), sideLog);
            blocks.put(base.offset(direction).up(height - 2), log);
            IBlockState branchLog = log.withProperty(BlockLog.LOG_AXIS,
                    branch.getAxis() == EnumFacing.Axis.X ? BlockLog.EnumAxis.X : BlockLog.EnumAxis.Z);
            blocks.put(branchStart.offset(branch), branchLog);
            blocks.put(branchEnd, branchLog);
        }

        private void foliageDisk(Map<BlockPos, IBlockState> blocks, BlockPos center, int radius, int radiusSquared) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + z * z <= radiusSquared) {
                        blocks.put(center.add(x, 0, z), leaves);
                    }
                }
            }
        }
    }
}
