package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.common.blocks.AlfheimCorals;
import com.shiver.gct_additions.common.blocks.BlockAlfDirt;
import com.shiver.gct_additions.common.blocks.BlockAlfSand;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimVariants;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

final class AlfheimSeafloor {
    private static final ResourceLocation SEAGRASS = new ResourceLocation("farmers_future_delight", "seagrass");
    private static final int DECORATION_FLAGS = 2 | 16;
    // Retain the source water when Fluidlogged API handles underwater placement.
    private static final int SEAGRASS_FLAGS = DECORATION_FLAGS | 64;

    private AlfheimSeafloor() {}

    static void generate(World world, int chunkBlockX, int chunkBlockZ) {
        Random random = new Random(world.getSeed() ^ (chunkBlockX * 341873128712L + chunkBlockZ * 132897987541L)
                ^ 42453L);
        BlockPos origin = new BlockPos(chunkBlockX, 0, chunkBlockZ);
        for (int x = 0; x < 16; x += 8) {
            for (int z = 0; z < 16; z += 8) {
                if (random.nextInt(3) == 0) {
                    BlockPos column = origin.add(x + 2 + random.nextInt(4), 0, z + 2 + random.nextInt(4));
                    placeCoralCluster(world, random, column);
                }
            }
        }

        Block seagrass = ForgeRegistries.BLOCKS.getValue(SEAGRASS);
        if (seagrass == null || seagrass == Blocks.AIR) {
            return;
        }
        for (int i = 0; i < 16; i++) {
            BlockPos column = origin.add(1 + random.nextInt(14), 0, 1 + random.nextInt(14));
            BlockPos pos = findSeafloor(world, column);
            if (pos != null && seagrass.canPlaceBlockAt(world, pos)) {
                world.setBlockState(pos, seagrass.getDefaultState(), SEAGRASS_FLAGS);
            }
        }
    }

    private static void placeCoralCluster(World world, Random random, BlockPos column) {
        BlockPos center = findSeafloor(world, column);
        if (center == null) {
            return;
        }
        IBlockState coral = AlfheimCorals.randomState(random);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int distance = Math.abs(dx) + Math.abs(dz);
                if (distance > 3 || distance > 1 && random.nextInt(distance) != 0) {
                    continue;
                }
                BlockPos floor = findSeafloor(world, column.add(dx, 0, dz));
                if (floor == null || Math.abs(center.getY() - floor.getY()) > 1) {
                    continue;
                }
                int height = 1 + random.nextInt(distance == 0 ? 3 : distance == 1 ? 2 : 1);
                for (int y = 0; y < height; y++) {
                    BlockPos pos = floor.up(y);
                    if (pos.getY() >= world.getSeaLevel() - 1 || !isSourceWater(world.getBlockState(pos))
                            || !isSourceWater(world.getBlockState(pos.up()))) {
                        break;
                    }
                    world.setBlockState(pos, coral, DECORATION_FLAGS);
                }
            }
        }
    }

    @Nullable
    private static BlockPos findSeafloor(World world, BlockPos column) {
        if (!world.isBlockLoaded(column) || world.getBiome(column) != BiomeAlfheimVariants.ELVEN_SEA) {
            return null;
        }
        BlockPos surface = column.up(world.getSeaLevel() - 1);
        if (!isSourceWater(world.getBlockState(surface))) {
            return null;
        }
        BlockPos floor = world.getTopSolidOrLiquidBlock(column);
        if (floor.getY() <= 0 || floor.getY() >= surface.getY() || !isSourceWater(world.getBlockState(floor))
                || !isSourceWater(world.getBlockState(floor.up()))) {
            return null;
        }
        Block base = world.getBlockState(floor.down()).getBlock();
        return base == BlockAlfSand.block || base == BlockAlfDirt.block ? floor : null;
    }

    private static boolean isSourceWater(IBlockState state) {
        return (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER)
                && state.getValue(BlockLiquid.LEVEL) == 0;
    }
}
