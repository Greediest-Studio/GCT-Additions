package com.shiver.gct_additions.common.world.biome;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.BlockWarprack;
import com.shiver.gct_additions.common.entity.EntityBlueFlameBeholder.BlueFlameBeholderEntity;
import com.shiver.gct_additions.common.entity.EntityRemnantWandering;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class BiomeWarped extends Biome {
    public static final BiomeWarped biome = new BiomeWarped();

    private final int fogColor;

    public BiomeWarped() {
        this("warped", "Warped Wasteland", 0.45F, 0.26F, 0x42624E, BlockWarprack.block.getDefaultState());
        addMonster(EntityRemnantWandering.RemnantWanderingEntity.class, 20, 1, 3);
        addMonster(BlueFlameBeholderEntity.class, 3, 1, 1);
    }

    BiomeWarped(String id, String name, float height, float variation, int color, IBlockState surface) {
        super(new BiomeProperties(name).setRainDisabled().setRainfall(0.0F).setBaseHeight(height)
                .setHeightVariation(variation).setTemperature(1.5F).setWaterColor(color));
        setRegistryName(Tags.MOD_ID, id);
        fogColor = color;
        topBlock = surface;
        fillerBlock = BlockWarprack.block.getDefaultState();
        decorator.treesPerChunk = 0;
        decorator.extraTreeChance = 0.0F;
        decorator.flowersPerChunk = 0;
        decorator.grassPerChunk = 0;
        decorator.deadBushPerChunk = 0;
        decorator.waterlilyPerChunk = 0;
        decorator.mushroomsPerChunk = 0;
        decorator.bigMushroomsPerChunk = 0;
        decorator.reedsPerChunk = 0;
        decorator.cactiPerChunk = 0;
        decorator.sandPatchesPerChunk = 0;
        decorator.gravelPatchesPerChunk = 0;
        decorator.clayPerChunk = 0;
        decorator.generateFalls = false;
        spawnableMonsterList.clear();
        spawnableCreatureList.clear();
        spawnableWaterCreatureList.clear();
        spawnableCaveCreatureList.clear();
    }

    BiomeWarped addMonster(Class<? extends EntityLiving> entity, int weight, int min, int max) {
        spawnableMonsterList.add(new SpawnListEntry(entity, weight, min, max));
        return this;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getGrassColorAtPos(BlockPos pos) {
        return fogColor;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getFoliageColorAtPos(BlockPos pos) {
        return fogColor;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getSkyColorByTemp(float currentTemperature) {
        return fogColor;
    }
}
