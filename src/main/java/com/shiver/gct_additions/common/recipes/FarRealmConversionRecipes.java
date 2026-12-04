package com.shiver.gct_additions.common.recipes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;

/** Script-configurable, single-item transformations. Recipes never mutate caller-owned stacks. */
public final class FarRealmConversionRecipes {
    public static final int DEFAULT_ENERGY_COST = 100;
    public static final int MAX_ENERGY_COST = 1000000;
    private static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();

    private FarRealmConversionRecipes() {}

    public static synchronized void add(String id, Predicate<ItemStack> matcher, ItemStack output, int energyCost) {
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("A converter recipe needs an ID");
        if (matcher == null) throw new IllegalArgumentException("A converter recipe needs an input");
        if (output == null || output.isEmpty() || output.getCount() > output.getMaxStackSize()) {
            throw new IllegalArgumentException("Converter output must be a nonempty, legal item stack");
        }
        if (energyCost < 0 || energyCost > MAX_ENERGY_COST) {
            throw new IllegalArgumentException("Converter energy cost must be between 0 and " + MAX_ENERGY_COST);
        }
        RECIPES.put(id, new Recipe(id, matcher, output, energyCost));
    }

    public static synchronized boolean remove(String id) { return RECIPES.remove(id) != null; }
    public static synchronized void clear() { RECIPES.clear(); }
    public static synchronized List<Recipe> all() { return new ArrayList<>(RECIPES.values()); }

    @Nullable
    public static synchronized Recipe find(ItemStack input) {
        if (input == null || input.isEmpty()) return null;
        for (Recipe recipe : RECIPES.values()) if (recipe.matches(input)) return recipe;
        return null;
    }

    public static final class Recipe {
        public final String id;
        public final int energyCost;
        private final Predicate<ItemStack> matcher;
        private final ItemStack output;
        private Recipe(String id, Predicate<ItemStack> matcher, ItemStack output, int energyCost) {
            this.id = id;
            this.matcher = matcher;
            this.output = output.copy();
            this.energyCost = energyCost;
        }
        public ItemStack getOutput() { return output.copy(); }
        public boolean matches(ItemStack input) { return input != null && !input.isEmpty() && matcher.test(input.copy()); }
    }
}
