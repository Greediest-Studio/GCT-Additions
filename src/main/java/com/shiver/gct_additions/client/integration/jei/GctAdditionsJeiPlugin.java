package com.shiver.gct_additions.client.integration.jei;

import com.shiver.gct_additions.GctAdditions;
import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.blocks.BlockArcaneBomb;
import com.shiver.gct_additions.common.blocks.FarRealmMachines;
import com.shiver.gct_additions.common.blocks.FarRealmEnergyNetwork;
import com.shiver.gct_additions.common.recipes.FarRealmConversionRecipes;
import com.shiver.gct_additions.common.recipes.FarRealmConversionRecipes.Recipe;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.IRecipeRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.ingredients.IIngredientRegistry;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Loaded by JEI on the client only; common gameplay never references the optional API. */
@JEIPlugin
@SideOnly(Side.CLIENT)
public final class GctAdditionsJeiPlugin implements IModPlugin {
    private static volatile GctAdditionsJeiPlugin active;
    private final Runnable recipeChanges = this::queueRefresh;
    private final AtomicBoolean refreshQueued = new AtomicBoolean();
    private final Map<String, Recipe> shownRecipes = new LinkedHashMap<>();
    private final Map<String, FarRealmConversionRecipe> shownWrappers = new LinkedHashMap<>();
    private IIngredientRegistry ingredients;
    private volatile IJeiRuntime runtime;

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        registry.addRecipeCategories(new PlagueConversionCategory(registry.getJeiHelpers().getGuiHelper()),
                new FarRealmConversionCategory(registry.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void register(IModRegistry registry) {
        if (active != null) {
            FarRealmConversionRecipes.removeChangeListener(active.recipeChanges);
            active.runtime = null;
        }
        active = this;
        ingredients = registry.getIngredientRegistry();
        shownRecipes.clear();
        shownWrappers.clear();
        collectRecipes();
        registry.addRecipes(PlagueConversionRecipe.all(), PlagueConversionCategory.UID);
        registry.addRecipes(shownWrappers.values(), FarRealmConversionCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(BlockArcaneBomb.block), PlagueConversionCategory.UID);
        registry.addIngredientInfo(new ItemStack(BlockArcaneBomb.block), VanillaTypes.ITEM,
                "jei.gct_additions.arcane_bomb.info");
        registry.addRecipeCatalyst(new ItemStack(ArcanePlagueBlocks.BLUEFLAME_LAVA), PlagueConversionCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(FarRealmMachines.CONVERTER), FarRealmConversionCategory.UID);
        registry.addIngredientInfo(new ItemStack(FarRealmMachines.CONVERTER), VanillaTypes.ITEM,
                "jei.gct_additions.far_realm_converter.info");
        registry.addIngredientInfo(new ItemStack(FarRealmMachines.ENERGY_EXTRACTOR), VanillaTypes.ITEM,
                "jei.gct_additions.far_realm_extractor.info");
        registry.addIngredientInfo(new ItemStack(FarRealmMachines.PORTAL_DIFFUSER), VanillaTypes.ITEM,
                "jei.gct_additions.far_realm_diffuser.info");
        registry.addIngredientInfo(new ItemStack(FarRealmEnergyNetwork.TRANSMITTER), VanillaTypes.ITEM,
                "jei.gct_additions.far_realm_transmitter.info");
        registry.addIngredientInfo(new ItemStack(FarRealmEnergyNetwork.RECEIVER), VanillaTypes.ITEM,
                "jei.gct_additions.far_realm_receiver.info");
        registry.addIngredientInfo(new ItemStack(FarRealmEnergyNetwork.RELAY), VanillaTypes.ITEM,
                "jei.gct_additions.far_realm_relay.info");
        FarRealmConversionRecipes.addChangeListener(recipeChanges);
    }

    private void collectRecipes() {
        Collection<ItemStack> available = ingredients.getAllIngredients(VanillaTypes.ITEM);
        for (Recipe recipe : FarRealmConversionRecipes.all()) {
            FarRealmConversionRecipe wrapper = display(recipe, available);
            shownRecipes.put(recipe.id, recipe);
            if (wrapper != null) shownWrappers.put(recipe.id, wrapper);
        }
    }

    private FarRealmConversionRecipe display(Recipe recipe, Collection<ItemStack> available) {
        try {
            FarRealmConversionRecipe wrapper = new FarRealmConversionRecipe(recipe, available);
            if (wrapper.hasInputs()) return wrapper;
            GctAdditions.LOGGER.warn("JEI cannot display Far Realm Converter recipe {}: no matching input samples", recipe.id);
        } catch (RuntimeException exception) {
            GctAdditions.LOGGER.warn("JEI could not display Far Realm Converter recipe " + recipe.id, exception);
        }
        return null;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        refreshRecipes();
    }

    private void queueRefresh() {
        if (runtime == null || !refreshQueued.compareAndSet(false, true)) return;
        Minecraft.getMinecraft().addScheduledTask(() -> {
            refreshQueued.set(false);
            if (active == this && runtime != null) refreshRecipes();
        });
    }

    /** Update only replaced/removed recipes, preserving JEI's identities and avoiding duplicate pages. */
    @SuppressWarnings("deprecation")
    private void refreshRecipes() {
        if (runtime == null) return;
        Map<String, Recipe> current = new LinkedHashMap<>();
        for (Recipe recipe : FarRealmConversionRecipes.all()) current.put(recipe.id, recipe);
        IRecipeRegistry registry = runtime.getRecipeRegistry();
        for (String id : new java.util.ArrayList<>(shownRecipes.keySet())) {
            if (shownRecipes.get(id) == current.get(id)) continue;
            FarRealmConversionRecipe old = shownWrappers.remove(id);
            if (old != null) registry.removeRecipe(old, FarRealmConversionCategory.UID);
            shownRecipes.remove(id);
        }
        Collection<ItemStack> available = ingredients.getAllIngredients(VanillaTypes.ITEM);
        for (Recipe recipe : current.values()) {
            if (shownRecipes.get(recipe.id) == recipe) continue;
            FarRealmConversionRecipe wrapper = display(recipe, available);
            shownRecipes.put(recipe.id, recipe);
            if (wrapper != null) {
                shownWrappers.put(recipe.id, wrapper);
                registry.addRecipe(wrapper, FarRealmConversionCategory.UID);
            }
        }
    }
}
