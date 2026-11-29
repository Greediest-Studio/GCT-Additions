package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class AlfheimCorals {
    private static final Block[] CORALS = {
            coral("mist_coral"),
            coral("ilumin_coral"),
            coral("lapis_coral"),
            coral("spiritual_coral"),
            coral("crimson_coral"),
            coral("dream_coral")
    };

    private AlfheimCorals() {}

    public static IBlockState randomState(Random random) {
        return CORALS[random.nextInt(CORALS.length)].getDefaultState();
    }

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(CORALS);
    }

    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block coral : CORALS) {
            event.getRegistry().register(new ItemBlock(coral).setRegistryName(coral.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerModels() {
        for (Block coral : CORALS) {
            GctAdditionsModels.block(coral);
        }
    }

    private static Block coral(String id) {
        return new CoralBlock(id);
    }

    private static final class CoralBlock extends Block {
        private CoralBlock(String id) {
            super(Material.ROCK);
            setSoundType(SoundType.STONE);
            setHardness(1.0F);
            setResistance(2.0F);
            setHarvestLevel("pickaxe", 0);
            setCreativeTab(GctAdditionsCreativeTab.TAB);
            setTranslationKey(id);
            setRegistryName(Tags.MOD_ID, id);
        }
    }
}
