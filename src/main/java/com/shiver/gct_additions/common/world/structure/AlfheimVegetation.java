package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.AlfheimPlants;
import com.shiver.gct_additions.common.blocks.BlockAlfDirt;
import com.shiver.gct_additions.common.blocks.BlockAlfGrass;
import com.shiver.gct_additions.common.blocks.BlockAlfSand;
import com.shiver.gct_additions.common.blocks.BlockAlfStone;
import com.shiver.gct_additions.common.blocks.BlockReversedAlfGrass;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenLakes;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

final class AlfheimVegetation {
    private static final ResourceLocation BOTANIA_FLOWER = new ResourceLocation("botania", "flower");
    private static final BlockDoublePlant.EnumPlantType[] TALL_FLOWERS = {
            BlockDoublePlant.EnumPlantType.SUNFLOWER, BlockDoublePlant.EnumPlantType.SYRINGA,
            BlockDoublePlant.EnumPlantType.ROSE, BlockDoublePlant.EnumPlantType.PAEONIA
    };
    private static final int GENERATION_FLAGS = 2 | 16;

    private AlfheimVegetation() {}

    static void generateOasisLake(Random random, int x, int z, World world) {
        if (random.nextInt(8) != 0) {
            return;
        }
        BlockPos northwest = new BlockPos(x + random.nextInt(16), 0, z + random.nextInt(16));
        if (!world.isAreaLoaded(northwest, northwest.add(15, 0, 15), false)) {
            return;
        }
        int height = world.getHeight(northwest).getY();
        if (height < world.getSeaLevel() || height + 3 >= world.getHeight()) {
            return;
        }
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                BlockPos column = northwest.add(dx, 0, dz);
                if (!"elven_oasis".equals(biomePath(world, column))) {
                    return;
                }
                int surface = world.getHeight(column).getY();
                if (Math.abs(surface - height) > 2
                        || !isOasisSoil(world.getBlockState(column.up(surface - 1)).getBlock())) {
                    return;
                }
                for (int dy = -5; dy <= 3; dy++) {
                    BlockPos pos = column.up(height + dy);
                    if (!world.isAirBlock(pos) && !isOasisSoil(world.getBlockState(pos).getBlock())) {
                        return;
                    }
                }
            }
        }
        new WorldGenLakes(Blocks.WATER).generate(world, random, northwest.add(8, height, 8));
    }

    private static boolean isOasisSoil(Block block) {
        return block == BlockAlfSand.block || block == BlockAlfDirt.block
                || block == BlockAlfGrass.block || block == BlockAlfStone.block;
    }

    static void generate(Random random, int x, int z, World world) {
        Block mysticalFlower = ForgeRegistries.BLOCKS.getValue(BOTANIA_FLOWER);
        for (int i = 0; i < 55; i++) {
            BlockPos column = new BlockPos(x + 8 + random.nextInt(16), 0, z + 8 + random.nextInt(16));
            if (!world.isBlockLoaded(column)) {
                continue;
            }
            BlockPos pos = world.getTopSolidOrLiquidBlock(column);
            if (pos.getY() >= world.getHeight() || !world.isAirBlock(pos)
                    || isBelowWaterSurface(world, pos)) {
                continue;
            }
            Block ground = world.getBlockState(pos.down()).getBlock();
            String biome = biomePath(world, pos);
            int chance = random.nextInt(100);

            if (ground == BlockReversedAlfGrass.block && "reversed_forest".equals(biome)) {
                if (chance < 23) {
                    AlfheimPlants.placeTallGrass(world, pos, true, GENERATION_FLAGS);
                } else if (chance < 85) {
                    place(world, pos, AlfheimPlants.REVERSED_ELVEN_GRASS.getDefaultState());
                }
            } else if (ground == BlockAlfGrass.block) {
                decorateGrass(world, random, pos, biome, chance, mysticalFlower);
            } else if (ground == BlockAlfSand.block && isDesert(biome)) {
                if ("elven_oasis".equals(biome) && chance < 34) {
                    place(world, pos, AlfheimPlants.ELVEN_MOSS.getDefaultState());
                } else if (chance >= 93 && world.isAreaLoaded(pos, 1)) {
                    growCactus(world, random, pos);
                }
            }
        }
    }

    static boolean isBelowWaterSurface(World world, BlockPos pos) {
        int waterY = world.getSeaLevel() - 1;
        return pos.getY() <= waterY
                && world.getBlockState(new BlockPos(pos.getX(), waterY, pos.getZ())).getMaterial() == Material.WATER;
    }

    private static void decorateGrass(World world, Random random, BlockPos pos, String biome, int chance,
            Block mysticalFlower) {
        if ("flower_fields".equals(biome) && chance < 56) {
            if (chance < 27 && mysticalFlower != null && mysticalFlower != Blocks.AIR) {
                place(world, pos, mysticalFlower.getStateFromMeta(random.nextInt(EnumDyeColor.values().length)));
            } else if (chance < 34 && pos.getY() < world.getHeight() - 1
                    && Blocks.DOUBLE_PLANT.canPlaceBlockAt(world, pos)) {
                Blocks.DOUBLE_PLANT.placeAt(world, pos, TALL_FLOWERS[random.nextInt(TALL_FLOWERS.length)],
                        GENERATION_FLAGS);
            } else {
                BlockFlower flower = random.nextInt(10) == 0 ? Blocks.YELLOW_FLOWER : Blocks.RED_FLOWER;
                int varieties = BlockFlower.EnumFlowerType.getTypes(flower.getBlockType()).length;
                place(world, pos, flower.getStateFromMeta(random.nextInt(varieties)));
            }
        } else if ("dream_fields".equals(biome) && chance < 18) {
            place(world, pos, AlfheimPlants.MANAFIED_LILY.getDefaultState());
        } else if ("rainbow_forest".equals(biome) && chance < 22) {
            place(world, pos, AlfheimPlants.HEPTACHROMOTUS.getDefaultState());
        } else if ("elven_oasis".equals(biome) && chance < 32) {
            place(world, pos, AlfheimPlants.ELVEN_MOSS.getDefaultState());
        } else if (chance >= 56 && chance < 67 && (isPlain(biome) || isForest(biome))) {
            AlfheimPlants.placeTallGrass(world, pos, false, GENERATION_FLAGS);
        } else if (chance >= 67 && chance < 76 && (isPlain(biome) || isHighlands(biome))) {
            place(world, pos, AlfheimPlants.RATZIELUS_FERN.getDefaultState());
        } else if (chance >= 76 && chance < 85 && (isPlain(biome) || isForest(biome))) {
            place(world, pos, AlfheimPlants.CAMEALUS_FERN.getDefaultState());
        } else if (chance < 90) {
            place(world, pos, AlfheimPlants.ELVEN_GRASS.getDefaultState());
        }
    }

    private static void growCactus(World world, Random random, BlockPos pos) {
        int height = 1 + random.nextInt(3);
        for (int i = 0; i < height && pos.getY() < world.getHeight(); i++, pos = pos.up()) {
            if (!place(world, pos, AlfheimPlants.ELVEN_CACTUS.getDefaultState())) {
                return;
            }
        }
    }

    private static boolean place(World world, BlockPos pos, IBlockState state) {
        return world.isAirBlock(pos) && state.getBlock().canPlaceBlockAt(world, pos)
                && world.setBlockState(pos, state, GENERATION_FLAGS);
    }

    private static String biomePath(World world, BlockPos pos) {
        ResourceLocation name = world.getBiome(pos).getRegistryName();
        return name != null && Tags.MOD_ID.equals(name.getNamespace()) ? name.getPath() : "";
    }

    private static boolean isPlain(String biome) {
        return "alfheim_plain".equals(biome) || "dream_fields".equals(biome) || "flower_fields".equals(biome);
    }

    private static boolean isForest(String biome) {
        return "alfheim_forest".equals(biome) || "rainbow_forest".equals(biome);
    }

    private static boolean isHighlands(String biome) {
        return "alfheim_plain_hill".equals(biome) || "radiant_highlands".equals(biome);
    }

    private static boolean isDesert(String biome) {
        return "alfheim_desert".equals(biome) || "alfheim_desert_hill".equals(biome)
                || "alfheim_desert_richland".equals(biome) || "elven_oasis".equals(biome);
    }
}
