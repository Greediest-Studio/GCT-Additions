package com.shiver.gct_additions.common.items;

import com.shiver.gct_additions.GctAdditions;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Read-only lore book: opening it never changes the held stack or creates a server container. */
public final class ItemSpellplagueOrigins extends Item {
    public static final ItemSpellplagueOrigins item = new ItemSpellplagueOrigins();

    private ItemSpellplagueOrigins() {
        setRegistryName(Tags.MOD_ID, "spellplague_origins");
        setTranslationKey("spellplague_origins");
        setCreativeTab(GctAdditionsCreativeTab.TAB);
        setMaxStackSize(1);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (world.isRemote) GctAdditions.proxy.openSpellplagueOrigins();
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(I18n.translateToLocal("tooltip.gct_additions.spellplague_origins"));
    }
}
