package com.shiver.gct_additions.common.world.biome;

import com.shiver.gct_additions.common.blocks.BlockAlfDirt;
import com.shiver.gct_additions.common.blocks.BlockAlfGrass;
import com.shiver.gct_additions.common.blocks.BlockAlfSand;
import net.minecraft.world.biome.Biome;

public final class BiomeAlfheimVariants extends Biome {
    public static final BiomeAlfheimVariants DREAM_FIELDS = new BiomeAlfheimVariants(
            "dream_fields", "Dream Fields", 0.10F, 0.18F, 0.5F, 0.6F, 0x457DA5, false);
    public static final BiomeAlfheimVariants FLOWER_FIELDS = new BiomeAlfheimVariants(
            "flower_fields", "Flower Fields", 0.11F, 0.16F, 0.7F, 0.7F, 0x4087BA, false);
    public static final BiomeAlfheimVariants ELVEN_OASIS = new BiomeAlfheimVariants(
            "elven_oasis", "Elven Oasis", -0.05F, 0.12F, 1.1F, 0.25F, 0x299A99, false);
    public static final BiomeAlfheimVariants ELVEN_SEA = new BiomeAlfheimVariants(
            "elven_sea", "Elven Sea", -1.90F, 0.08F, 0.6F, 0.6F, 0x286BA1, true);
    public static final BiomeAlfheimVariants RADIANT_HIGHLANDS = new BiomeAlfheimVariants(
            "radiant_highlands", "Radiant Highlands", 0.53F, 0.76F, 0.6F, 0.5F, 0x637DB1, false);
    public static final BiomeAlfheimVariants RAINBOW_FOREST = new BiomeAlfheimVariants(
            "rainbow_forest", "Rainbow Forest", 0.16F, 0.32F, 0.7F, 0.8F, 0x488DAB, false);
    public static final BiomeAlfheimVariants ELVEN_RIVER = new BiomeAlfheimVariants(
            "elven_river", "Elven River", -0.45F, 0.02F, 0.6F, 0.7F, 0x387F9D, true);

    private BiomeAlfheimVariants(String id, String name, float baseHeight, float heightVariation,
            float temperature, float rainfall, int waterColor, boolean aquatic) {
        super(new BiomeProperties(name).setBaseHeight(baseHeight).setHeightVariation(heightVariation)
                .setTemperature(temperature).setRainfall(rainfall).setWaterColor(waterColor));
        setRegistryName(id);
        this.topBlock = (aquatic ? BlockAlfSand.block : BlockAlfGrass.block).getDefaultState();
        this.fillerBlock = BlockAlfDirt.block.getDefaultState();
        this.decorator.treesPerChunk = 0;
        this.decorator.extraTreeChance = 0.0F;
        this.decorator.flowersPerChunk = 0;
        this.decorator.grassPerChunk = 0;
        this.decorator.sandPatchesPerChunk = 0;
        this.decorator.gravelPatchesPerChunk = 0;
        this.decorator.clayPerChunk = 0;
        this.decorator.generateFalls = false;
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
    }

    @Override
    public TempCategory getTempCategory() {
        return this == ELVEN_SEA ? TempCategory.OCEAN : super.getTempCategory();
    }
}
