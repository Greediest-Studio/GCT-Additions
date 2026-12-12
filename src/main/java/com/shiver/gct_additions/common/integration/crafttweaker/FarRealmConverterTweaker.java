package com.shiver.gct_additions.common.integration.crafttweaker;

import com.shiver.gct_additions.common.recipes.FarRealmConversionRecipes;
import crafttweaker.CraftTweakerAPI;
import crafttweaker.IAction;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/** Discovered by CraftTweaker only when it is installed; common machine code never loads this class. */
@ZenRegister
@ZenClass("mods.gct_additions.FarRealmConverter")
public final class FarRealmConverterTweaker {
    private FarRealmConverterTweaker() {}

    @ZenMethod
    public static void addRecipe(String id, IIngredient input, IItemStack output) {
        addRecipe(id, input, output, FarRealmConversionRecipes.DEFAULT_ENERGY_COST);
    }

    @ZenMethod
    public static void addRecipe(String id, IIngredient input, IItemStack output, int energyCost) {
        if (id == null || id.trim().isEmpty()) {
            invalid("addRecipe requires a non-empty recipe id");
            return;
        }
        if (input == null || input.getAmount() == 0 || input.getAmount() > 1) {
            invalid("recipe " + id + " must consume exactly one item (an ingredient with wildcard amount is also allowed)");
            return;
        }
        if (input.hasTransformers() || input.hasNewTransformers()) {
            invalid("recipe " + id + " cannot use ingredient transformers; specify the complete output instead");
            return;
        }
        if (output == null || energyCost < 0 || energyCost > FarRealmConversionRecipes.MAX_ENERGY_COST) {
            invalid("recipe " + id + " needs a non-empty output and an energy cost between 0 and "
                    + FarRealmConversionRecipes.MAX_ENERGY_COST);
            return;
        }
        ItemStack nativeOutput = CraftTweakerMC.getItemStack(output);
        if (nativeOutput.isEmpty() || nativeOutput.getCount() > nativeOutput.getMaxStackSize()) {
            invalid("recipe " + id + " output must fit in one valid item stack");
            return;
        }
        final String recipeId = id.trim();
        final ItemStack savedOutput = nativeOutput.copy();
        CraftTweakerAPI.apply(new RegistryAction("Adding Far Realm Converter recipe " + recipeId,
                () -> FarRealmConversionRecipes.addWithDisplayInputs(recipeId,
                        stack -> !stack.isEmpty() && input.matches(CraftTweakerMC.getIItemStack(stack.copy())),
                        savedOutput.copy(), energyCost, () -> displayInputs(input))));
    }

    private static List<ItemStack> displayInputs(IIngredient input) {
        List<ItemStack> result = new ArrayList<>();
        List<IItemStack> examples = input.getItems();
        if (examples != null) {
            for (IItemStack example : examples) {
                if (example != null) result.add(CraftTweakerMC.getItemStack(example));
            }
        }
        return result;
    }

    @ZenMethod
    public static void removeRecipe(String id) {
        if (id == null || id.trim().isEmpty()) {
            invalid("removeRecipe requires a non-empty recipe id");
            return;
        }
        final String recipeId = id.trim();
        CraftTweakerAPI.apply(new RegistryAction("Removing Far Realm Converter recipe " + recipeId,
                () -> FarRealmConversionRecipes.remove(recipeId)));
    }

    @ZenMethod
    public static void removeAll() {
        CraftTweakerAPI.apply(new RegistryAction("Removing all Far Realm Converter recipes",
                FarRealmConversionRecipes::clear));
    }

    private static void invalid(String message) {
        CraftTweakerAPI.logError("[GCT Additions / Far Realm Converter] " + message);
    }

    private static final class RegistryAction implements IAction {
        private final String description;
        private final Runnable action;

        private RegistryAction(String description, Runnable action) {
            this.description = description;
            this.action = action;
        }

        @Override
        public void apply() {
            try {
                action.run();
            } catch (IllegalArgumentException exception) {
                invalid(exception.getMessage());
            }
        }

        @Override public String describe() { return description; }
    }
}
