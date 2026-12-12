package com.shiver.gct_additions.client.integration.jei;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.BlockArcaneBomb;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public final class PlagueConversionCategory implements IRecipeCategory<PlagueConversionRecipe> {
    public static final String UID = Tags.MOD_ID + ".plague_conversion";
    static final int WIDTH = 160;
    static final int HEIGHT = 127;
    static final int LEFT = 37;
    static final int RIGHT = WIDTH - LEFT;
    private static final int SLOT_Y = 48;
    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;
    private final IDrawable arrow;

    public PlagueConversionCategory(IGuiHelper gui) {
        background = gui.createBlankDrawable(WIDTH, HEIGHT);
        slot = gui.getSlotDrawable();
        icon = gui.createDrawableIngredient(new ItemStack(BlockArcaneBomb.block));
        arrow = gui.createDrawable(new ResourceLocation("minecraft", "textures/gui/container/furnace.png"), 79, 34, 24, 17);
    }

    @Override public String getUid() { return UID; }
    @Override public String getTitle() { return I18n.format("jei.gct_additions.plague_conversion"); }
    @Override public String getModName() { return Tags.MOD_NAME; }
    @Override public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void drawExtras(Minecraft minecraft) {
        arrow.draw(minecraft, (WIDTH - arrow.getWidth()) / 2, 17);
        slot.draw(minecraft, LEFT - 9, SLOT_Y);
        slot.draw(minecraft, RIGHT - 9, SLOT_Y);
    }

    @Override
    public void setRecipe(IRecipeLayout layout, PlagueConversionRecipe recipe, IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        stacks.init(0, true, LEFT - 9, SLOT_Y);
        stacks.init(1, false, RIGHT - 9, SLOT_Y);
        stacks.set(0, ingredients.getInputs(VanillaTypes.ITEM).get(0));
        stacks.set(1, ingredients.getOutputs(VanillaTypes.ITEM).get(0));
    }
}
