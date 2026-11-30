package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.common.blocks.BlockCrystalsand;
import com.shiver.gct_additions.common.blocks.BlockLunarGrass;
import com.shiver.gct_additions.common.blocks.BlockStarGrass;
import com.shiver.gct_additions.common.blocks.StarlandPlants;
import com.shiver.gct_additions.common.world.biome.StarlandBiomes;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

final class StarlandVegetation {
    private StarlandVegetation() {}

    static void generate(World world, Random random, int blockX, int blockZ) {
        for (int i = 0; i < 90; i++) {
            BlockPos column = new BlockPos(blockX + random.nextInt(16), 0, blockZ + random.nextInt(16));
            BlockPos pos = world.getTopSolidOrLiquidBlock(column);
            if (pos.getY() <= 0 || pos.getY() >= 254 || !world.isAirBlock(pos)) {
                continue;
            }
            Biome biome = world.getBiome(pos);
            Block soil = world.getBlockState(pos.down()).getBlock();
            int roll = random.nextInt(100);
            Block plant;
            if (isDesertSurface(biome, soil)) {
                if (roll >= 20) {
                    if (roll < 24 && soil == BlockCrystalsand.block && world.isAreaLoaded(pos, 1)) {
                        growCactus(world, random, pos);
                    }
                    continue;
                }
                plant = roll < 13 ? StarlandPlants.CRYSTAL_TUSSOCK : StarlandPlants.DUNE_MOONFLOWER;
            } else if (biome == StarlandBiomes.LUSH_MOONLIGHT_MOUNTAINS && soil == BlockLunarGrass.block) {
                plant = roll < 62 ? StarlandPlants.LUNA_FERN : StarlandPlants.DIFFUSA;
            } else if (soil == BlockStarGrass.block && (biome == StarlandBiomes.STARLIT_WOODLAND
                    || biome == StarlandBiomes.STAR_CLUSTER_WOODLAND || biome == StarlandBiomes.MIDNIGHT_RAINFOREST
                    || biome == StarlandBiomes.PALE_RAINFOREST)) {
                if (roll < 14 && (biome == StarlandBiomes.STARLIT_WOODLAND || biome == StarlandBiomes.STAR_CLUSTER_WOODLAND)) {
                    plant = biome == StarlandBiomes.STARLIT_WOODLAND && roll < 7 ? StarlandPlants.DIFFUSA : StarlandPlants.METERA;
                } else {
                    plant = roll < 39 ? StarlandPlants.TALLGRASS : StarlandPlants.SHORTGRASS;
                }
            } else {
                continue;
            }
            if (plant.canPlaceBlockAt(world, pos)) {
                if (plant == StarlandPlants.TALLGRASS) {
                    StarlandPlants.TALLGRASS.placeAt(world, pos, BlockDoublePlant.EnumPlantType.SYRINGA, 2);
                } else {
                    world.setBlockState(pos, plant.getDefaultState(), 2);
                }
            }
        }
    }

    private static void growCactus(World world, Random random, BlockPos pos) {
        Block cactus = StarlandPlants.CRYSTAL_CACTUS;
        int height = 1 + random.nextInt(3);
        for (int i = 0; i < height; i++, pos = pos.up()) {
            if (pos.getY() >= world.getHeight() || !world.isAirBlock(pos) || !cactus.canPlaceBlockAt(world, pos)
                    || !world.setBlockState(pos, cactus.getDefaultState(), 2)) {
                return;
            }
        }
    }

    private static boolean isDesertSurface(Biome biome, Block soil) {
        return (biome == StarlandBiomes.CRYSTAL_MOON_DESERT && soil == BlockCrystalsand.block)
                || (biome == StarlandBiomes.FLOATING_ISLAND_DESERT
                    && (soil == BlockCrystalsand.block || soil == BlockStarGrass.block));
    }
}
