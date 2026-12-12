package com.shiver.gct_additions.client.integration.jei;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.FarRealmMachines;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmConverter;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IDrawableAnimated;
import mezz.jei.api.gui.IDrawableStatic;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class FarRealmConversionCategory implements IRecipeCategory<FarRealmConversionRecipe> {
    public static final String UID = Tags.MOD_ID + ".far_realm_conversion";
    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableStatic slot;
    private final IDrawableStatic arrow;
    private final IDrawableAnimated progress;

    public FarRealmConversionCategory(IGuiHelper gui) {
        background = gui.createBlankDrawable(160, 94);
        icon = gui.createDrawableIngredient(new ItemStack(FarRealmMachines.CONVERTER));
        slot = gui.getSlotDrawable();
        ResourceLocation furnace = new ResourceLocation("minecraft", "textures/gui/container/furnace.png");
        arrow = gui.createDrawable(furnace, 79, 34, 24, 17);
        progress = gui.createAnimatedDrawable(gui.createDrawable(furnace, 176, 14, 24, 17),
                TileEntityFarRealmConverter.PROCESS_TICKS, IDrawableAnimated.StartDirection.LEFT, false);
    }

    @Override public String getUid() { return UID; }
    @Override public String getTitle() { return I18n.format("jei.gct_additions.far_realm_converter"); }
    @Override public String getModName() { return Tags.MOD_NAME; }
    @Override public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }

    @Override public void drawExtras(Minecraft minecraft) {
        slot.draw(minecraft, 21, 13);
        slot.draw(minecraft, 119, 13);
        arrow.draw(minecraft, 68, 14);
        progress.draw(minecraft, 68, 14);
    }

    @Override
    public void setRecipe(IRecipeLayout layout, FarRealmConversionRecipe recipe, IIngredients ingredients) {
        layout.getItemStacks().init(0, true, 21, 13);
        layout.getItemStacks().init(1, false, 119, 13);
        layout.getItemStacks().set(ingredients);
    }
}
