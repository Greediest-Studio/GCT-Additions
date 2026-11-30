package com.shiver.gct_additions.common.world.biome;

import com.shiver.gct_additions.common.blocks.BlockCrystalsand;
import com.shiver.gct_additions.common.blocks.BlockCrystalsandstone;
import com.shiver.gct_additions.common.blocks.BlockLunarGrass;
import com.shiver.gct_additions.common.blocks.BlockLunarSoil;
import com.shiver.gct_additions.common.blocks.BlockStarGrass;
import com.shiver.gct_additions.common.blocks.BlockStarSoil;
import com.shiver.gct_additions.common.blocks.StarlandStone;
import com.shiver.gct_additions.common.entity.starland.StarlandEntities;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.registries.IForgeRegistry;

public final class StarlandBiomes extends Biome {
    public static final StarlandBiomes STARLIT_WOODLAND = new StarlandBiomes("starlit_woodland", "Starlit Woodland",
            0.29F, 0.12F, 0.52F, 0.55F, BlockStarGrass.block, BlockStarSoil.block, true);
    public static final StarlandBiomes STAR_CLUSTER_WOODLAND = new StarlandBiomes("star_cluster_woodland",
            "Star Cluster Woodland", 0.32F, 0.1F, 0.5F, 0.6F, BlockStarGrass.block, BlockStarSoil.block, true);
    public static final StarlandBiomes MOONLIGHT_MOUNTAINS = new StarlandBiomes("moonlight_mountains",
            "Moonlight Mountains", 1.22F, 0.78F, 0.32F, 0.4F, StarlandStone.MOONDEW_BEDROCK,
            StarlandStone.POROUS_MOONDEW_ROCK, false);
    public static final StarlandBiomes MOONLIGHT_CLIFFS = new StarlandBiomes("moonlight_cliffs",
            "Moonlight Cliffs", 1.75F, 1.25F, 0.26F, 0.4F, StarlandStone.WEATHERED_MOONDEW_BEDROCK,
            StarlandStone.POROUS_MOONDEW_ROCK, false);
    public static final StarlandBiomes LUSH_MOONLIGHT_MOUNTAINS = new StarlandBiomes("lush_moonlight_mountains",
            "Lush Moonlight Mountains", 1.1F, 0.63F, 0.5F, 0.7F, BlockLunarGrass.block, BlockLunarSoil.block, true);
    public static final StarlandBiomes CRYSTAL_MOON_DESERT = new StarlandBiomes("crystal_moon_desert",
            "Crystal Moon Desert", 0.25F, 0.08F, 1.0F, 0.0F, BlockCrystalsand.block, BlockCrystalsandstone.block, false);
    public static final StarlandBiomes FLOATING_ISLAND_DESERT = new StarlandBiomes("floating_island_desert",
            "Floating Island Desert", 0.24F, 0.09F, 0.95F, 0.0F, BlockCrystalsand.block,
            BlockCrystalsandstone.block, false);
    public static final StarlandBiomes MIDNIGHT_RAINFOREST = new StarlandBiomes("midnight_rainforest",
            "Midnight Rainforest", 0.45F, 0.43F, 0.78F, 0.94F, BlockStarGrass.block, BlockStarSoil.block, true);
    public static final StarlandBiomes PALE_RAINFOREST = new StarlandBiomes("pale_rainforest",
            "Pale Rainforest", 0.48F, 0.49F, 0.58F, 0.9F, BlockStarGrass.block, BlockStarSoil.block, true);

    private static final StarlandBiomes[] ALL = {STARLIT_WOODLAND, STAR_CLUSTER_WOODLAND, MOONLIGHT_MOUNTAINS,
            MOONLIGHT_CLIFFS, LUSH_MOONLIGHT_MOUNTAINS, CRYSTAL_MOON_DESERT, FLOATING_ISLAND_DESERT,
            MIDNIGHT_RAINFOREST, PALE_RAINFOREST};

    private StarlandBiomes(String id, String name, float elevation, float variation, float temperature,
            float rainfall, Block surface, Block ground, boolean animals) {
        super(properties(name, elevation, variation, temperature, rainfall));
        setRegistryName(id);
        this.topBlock = surface.getDefaultState();
        this.fillerBlock = ground.getDefaultState();
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
        if (animals) {
            this.spawnableCreatureList.add(new SpawnListEntry(EntityPig.class, 10, 2, 4));
            this.spawnableCreatureList.add(new SpawnListEntry(EntityCow.class, 8, 2, 4));
            this.spawnableCreatureList.add(new SpawnListEntry(EntitySheep.class, 12, 2, 4));
            this.spawnableCreatureList.add(new SpawnListEntry(EntityChicken.class, 10, 2, 4));
        }
    }

    private static BiomeProperties properties(String name, float elevation, float variation, float temperature,
            float rainfall) {
        BiomeProperties properties = new BiomeProperties(name).setBaseHeight(elevation).setHeightVariation(variation)
                .setTemperature(temperature).setRainfall(rainfall);
        return rainfall == 0.0F ? properties.setRainDisabled() : properties;
    }

    // The dimension owns decoration so Overworld ores and vegetation do not mix with the custom surface.
    @Override
    public void decorate(World world, Random random, BlockPos origin) {}

    public static StarlandBiomes[] values() {
        return ALL.clone();
    }

    public static void register(IForgeRegistry<Biome> registry) {
        registry.registerAll(ALL);
    }

    public static void init() {
        StarlandEntities.registerSpawns(ALL, new Biome[] { STARLIT_WOODLAND, STAR_CLUSTER_WOODLAND });
        BiomeDictionary.addTypes(STARLIT_WOODLAND, Type.FOREST, Type.MAGICAL);
        BiomeDictionary.addTypes(STAR_CLUSTER_WOODLAND, Type.FOREST, Type.MAGICAL, Type.RARE);
        BiomeDictionary.addTypes(MOONLIGHT_MOUNTAINS, Type.MOUNTAIN, Type.MAGICAL);
        BiomeDictionary.addTypes(MOONLIGHT_CLIFFS, Type.MOUNTAIN, Type.COLD, Type.MAGICAL);
        BiomeDictionary.addTypes(LUSH_MOONLIGHT_MOUNTAINS, Type.MOUNTAIN, Type.LUSH, Type.MAGICAL);
        BiomeDictionary.addTypes(CRYSTAL_MOON_DESERT, Type.SANDY, Type.DRY, Type.MAGICAL);
        BiomeDictionary.addTypes(FLOATING_ISLAND_DESERT, Type.SANDY, Type.DRY, Type.MAGICAL);
        BiomeDictionary.addTypes(MIDNIGHT_RAINFOREST, Type.FOREST, Type.JUNGLE, Type.WET, Type.MAGICAL);
        BiomeDictionary.addTypes(PALE_RAINFOREST, Type.FOREST, Type.JUNGLE, Type.WET, Type.MAGICAL, Type.RARE);
    }
}
