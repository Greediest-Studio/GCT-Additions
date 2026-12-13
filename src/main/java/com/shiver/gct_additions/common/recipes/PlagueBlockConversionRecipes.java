package com.shiver.gct_additions.common.recipes;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.blocks.BlockAbyssLiquid;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Native item recipes for the block-to-block changes made by the advancing plague. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PlagueBlockConversionRecipes {
    public static final String PREFIX = Tags.MOD_ID + ":plague/";

    private PlagueBlockConversionRecipes() {}

    /** Items exist by this stage; script recipe handlers run afterwards and can remove these defaults. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void register(RegistryEvent.Register<IRecipe> event) {
        registerDefaults();
    }

    public static void registerDefaults() {
        List<Map.Entry<Block, Block>> conversions = new ArrayList<>(ArcanePlagueBlocks.getConversions().entrySet());
        conversions.sort(Comparator.comparing(entry -> entry.getKey().getRegistryName().toString()));
        for (Map.Entry<Block, Block> conversion : conversions) {
            Item input = Item.getItemFromBlock(conversion.getKey());
            Item output = Item.getItemFromBlock(conversion.getValue());
            // Double slabs have no inventory item: converting their single slabs covers placement of both halves.
            if (input == Items.AIR || output == Items.AIR) continue;
            add(conversion.getKey().getRegistryName().getPath(), new ItemStack(input), new ItemStack(output));
        }

        Fluid inputFluid = ((BlockFluidClassic) BlockAbyssLiquid.block).getFluid();
        Fluid outputFluid = ((BlockFluidClassic) ArcanePlagueBlocks.BLUEFLAME_LAVA).getFluid();
        add("abyss_liquid_bucket", FluidUtil.getFilledBucket(new FluidStack(inputFluid, Fluid.BUCKET_VOLUME)),
                FluidUtil.getFilledBucket(new FluidStack(outputFluid, Fluid.BUCKET_VOLUME)));
    }

    private static void add(String name, ItemStack input, ItemStack output) {
        if (input.isEmpty() || output.isEmpty()) {
            throw new IllegalStateException("Missing inventory item for plague conversion " + name);
        }
        final ItemStack required = input.copy();
        required.setCount(1);
        FarRealmConversionRecipes.add(PREFIX + name,
                stack -> ItemStack.areItemsEqual(required, stack) && ItemStack.areItemStackTagsEqual(required, stack),
                output, FarRealmConversionRecipes.DEFAULT_ENERGY_COST, Collections.singletonList(required));
    }
}
