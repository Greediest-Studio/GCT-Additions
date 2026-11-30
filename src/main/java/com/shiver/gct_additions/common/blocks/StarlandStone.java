package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.client.GctAdditionsModels;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.registries.IForgeRegistry;

public final class StarlandStone extends Block {
    public static final Block MOONDEW_BEDROCK = new StarlandStone("moondew_bedrock", 4.0F, 15.0F);
    public static final Block WEATHERED_MOONDEW_BEDROCK =
            new StarlandStone("weathered_moondew_bedrock", 3.0F, 12.0F);
    public static final Block POROUS_MOONDEW_ROCK = new StarlandStone("porous_moondew_rock", 2.0F, 10.0F);

    private static final Block[] BLOCKS = {MOONDEW_BEDROCK, WEATHERED_MOONDEW_BEDROCK, POROUS_MOONDEW_ROCK};

    private StarlandStone(String name, float hardness, float resistance) {
        super(Material.ROCK);
        setRegistryName(name);
        setTranslationKey(name);
        setCreativeTab(GctAdditionsCreativeTab.TAB);
        setSoundType(SoundType.STONE);
        setHarvestLevel("pickaxe", 1);
        setHardness(hardness);
        setResistance(resistance);
    }

    public static void registerBlocks(IForgeRegistry<Block> registry) {
        registry.registerAll(BLOCKS);
    }

    public static void registerItems(IForgeRegistry<Item> registry) {
        for (Block block : BLOCKS) {
            registry.register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        }
    }

    @SideOnly(Side.CLIENT)
    public static void registerModels() {
        for (Block block : BLOCKS) {
            GctAdditionsModels.block(block);
        }
    }
}
