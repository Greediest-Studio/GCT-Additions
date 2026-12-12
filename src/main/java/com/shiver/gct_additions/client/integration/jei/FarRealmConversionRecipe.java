package com.shiver.gct_additions.client.integration.jei;

import com.shiver.gct_additions.common.recipes.FarRealmConversionRecipes.Recipe;
import com.shiver.gct_additions.common.tile.TileEntityFarRealmConverter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A display snapshot; matching and crafting remain in the common recipe registry. */
@SideOnly(Side.CLIENT)
public final class FarRealmConversionRecipe implements IRecipeWrapper {
    private final List<ItemStack> inputs;
    private final ItemStack output;
    private final int energyCost;

    public FarRealmConversionRecipe(Recipe recipe, Collection<ItemStack> availableItems) {
        inputs = resolveInputs(recipe, availableItems);
        output = recipe.getOutput();
        energyCost = recipe.energyCost;
    }

    public boolean hasInputs() { return !inputs.isEmpty(); }

    private static List<ItemStack> resolveInputs(Recipe recipe, Collection<ItemStack> availableItems) {
        List<ItemStack> result = new ArrayList<>();
        List<ItemStack> samples = recipe.getDisplayInputs();
        Collection<ItemStack> candidates = samples.isEmpty() ? availableItems : samples;
        for (ItemStack candidate : candidates) {
            if (candidate == null || candidate.isEmpty()) continue;
            if (candidate.getMetadata() == OreDictionary.WILDCARD_VALUE) {
                boolean expanded = false;
                for (ItemStack available : availableItems) {
                    if (available.isEmpty() || available.getItem() != candidate.getItem()
                            || available.getMetadata() == OreDictionary.WILDCARD_VALUE) continue;
                    ItemStack variant = available.copy();
                    if (candidate.hasTagCompound()) variant.setTagCompound(candidate.getTagCompound().copy());
                    expanded |= addInput(result, recipe, variant);
                }
                if (!expanded) {
                    ItemStack base = candidate.copy();
                    base.setItemDamage(0);
                    addInput(result, recipe, base);
                }
            } else {
                addInput(result, recipe, candidate);
            }
        }
        return result;
    }

    private static boolean addInput(List<ItemStack> result, Recipe recipe, ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        if (!recipe.matches(copy)) return false;
        for (ItemStack existing : result) if (ItemStack.areItemStacksEqual(existing, copy)) return true;
        result.add(copy);
        return true;
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        List<ItemStack> copies = new ArrayList<>();
        for (ItemStack input : inputs) copies.add(input.copy());
        ingredients.setInputLists(VanillaTypes.ITEM, Collections.singletonList(copies));
        ingredients.setOutput(VanillaTypes.ITEM, output.copy());
    }

    @Override
    public void drawInfo(Minecraft minecraft, int width, int height, int mouseX, int mouseY) {
        int y = 42;
        String[] lines = {
                I18n.format("jei.gct_additions.far_realm_converter.time", TileEntityFarRealmConverter.PROCESS_TICKS / 20),
                I18n.format("jei.gct_additions.far_realm_converter.energy", energyCost),
                I18n.format("jei.gct_additions.far_realm_converter.pause")
        };
        for (String line : lines) {
            for (String wrapped : minecraft.fontRenderer.listFormattedStringToWidth(line, width - 8)) {
                minecraft.fontRenderer.drawString(wrapped, 4, y, 0x404040);
                y += minecraft.fontRenderer.FONT_HEIGHT + 2;
            }
        }
    }
}
