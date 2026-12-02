package com.shiver.gct_additions.common.world.biome;

import com.shiver.gct_additions.common.blocks.DarkerRealmPlants;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class BiomeDarkerRealmGrove extends BiomeDarkerRealm {
    public static final BiomeDarkerRealmGrove biome = new BiomeDarkerRealmGrove();

    private BiomeDarkerRealmGrove() {
        super("darkerrealm_grove", new BiomeProperties("Gloam Moss Grove")
                .setRainDisabled().setRainfall(0.7F).setBaseHeight(0.4F).setHeightVariation(0.2F)
                .setTemperature(0.5F).setWaterColor(0x236C62));
        topBlock = DarkerRealmPlants.MOSS.getDefaultState();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getGrassColorAtPos(BlockPos pos) {
        return 0x37886C;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getFoliageColorAtPos(BlockPos pos) {
        return 0x409478;
    }
}
