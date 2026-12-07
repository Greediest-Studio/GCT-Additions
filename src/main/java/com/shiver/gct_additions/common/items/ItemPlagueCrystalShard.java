package com.shiver.gct_additions.common.items;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import net.minecraft.item.Item;

/** Fragments left by the sustaining crystals of an activated planar tear. */
public final class ItemPlagueCrystalShard extends Item {
    public static final ItemPlagueCrystalShard item = new ItemPlagueCrystalShard();

    private ItemPlagueCrystalShard() {
        setRegistryName(Tags.MOD_ID, "plague_crystal_shard");
        setTranslationKey("plague_crystal_shard");
        setCreativeTab(GctAdditionsCreativeTab.TAB);
    }
}
