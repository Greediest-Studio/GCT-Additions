package com.shiver.gct_additions.common.items;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Consumed by the spatial tear's entity interaction, rather than thrown like an ender pearl. */
public final class ItemPlagueflamePearl extends Item {
    public static final ItemPlagueflamePearl item = new ItemPlagueflamePearl();

    private ItemPlagueflamePearl() {
        setRegistryName(Tags.MOD_ID, "plagueflame_pearl");
        setTranslationKey("plagueflame_pearl");
        setCreativeTab(GctAdditionsCreativeTab.TAB);
        setMaxStackSize(16);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.translateToLocal("tooltip.gct_additions.plagueflame_pearl"));
    }
}
