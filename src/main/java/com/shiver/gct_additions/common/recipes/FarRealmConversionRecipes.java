package com.shiver.gct_additions.common.recipes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;

/** Script-configurable, single-item transformations. Recipes never mutate caller-owned stacks. */
public final class FarRealmConversionRecipes {
    public static final int DEFAULT_ENERGY_COST = 100;
    public static final int MAX_ENERGY_COST = 1000000;
    private static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();
    private static final CopyOnWriteArrayList<Runnable> CHANGE_LISTENERS = new CopyOnWriteArrayList<>();

    private FarRealmConversionRecipes() {}

    public static void add(String id, Predicate<ItemStack> matcher, ItemStack output, int energyCost) {
        addWithDisplayInputs(id, matcher, output, energyCost, Collections::emptyList);
    }

    public static void add(String id, Predicate<ItemStack> matcher, ItemStack output, int energyCost,
            List<ItemStack> displayInputs) {
        List<ItemStack> snapshot = copyInputs(displayInputs);
        addWithDisplayInputs(id, matcher, output, energyCost, () -> snapshot);
    }

    /** Defer ore-dictionary expansion until viewers query the recipe after scripts have loaded. */
    public static void addWithDisplayInputs(String id, Predicate<ItemStack> matcher, ItemStack output, int energyCost,
            Supplier<List<ItemStack>> displayInputs) {
        if (id == null || id.trim().isEmpty()) throw new IllegalArgumentException("A converter recipe needs an ID");
        if (matcher == null) throw new IllegalArgumentException("A converter recipe needs an input");
        if (output == null || output.isEmpty() || output.getCount() > output.getMaxStackSize()) {
            throw new IllegalArgumentException("Converter output must be a nonempty, legal item stack");
        }
        if (energyCost < 0 || energyCost > MAX_ENERGY_COST) {
            throw new IllegalArgumentException("Converter energy cost must be between 0 and " + MAX_ENERGY_COST);
        }
        Recipe recipe = new Recipe(id, matcher, output, energyCost, Objects.requireNonNull(displayInputs));
        synchronized (FarRealmConversionRecipes.class) {
            RECIPES.put(id, recipe);
        }
        notifyChanges();
    }

    public static boolean remove(String id) {
        synchronized (FarRealmConversionRecipes.class) {
            if (RECIPES.remove(id) == null) return false;
        }
        notifyChanges();
        return true;
    }

    public static void clear() {
        synchronized (FarRealmConversionRecipes.class) {
            if (RECIPES.isEmpty()) return;
            RECIPES.clear();
        }
        notifyChanges();
    }

    public static void addChangeListener(Runnable listener) {
        CHANGE_LISTENERS.addIfAbsent(Objects.requireNonNull(listener));
    }

    public static void removeChangeListener(Runnable listener) {
        CHANGE_LISTENERS.remove(listener);
    }

    private static void notifyChanges() {
        for (Runnable listener : CHANGE_LISTENERS) listener.run();
    }

    private static List<ItemStack> copyInputs(List<ItemStack> inputs) {
        List<ItemStack> copies = new ArrayList<>();
        for (ItemStack input : inputs) {
            if (input == null || input.isEmpty()) continue;
            ItemStack copy = input.copy();
            copy.setCount(1);
            copies.add(copy);
        }
        return copies;
    }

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
        private final Supplier<List<ItemStack>> displayInputs;
        private Recipe(String id, Predicate<ItemStack> matcher, ItemStack output, int energyCost,
                Supplier<List<ItemStack>> displayInputs) {
            this.id = id;
            this.matcher = matcher;
            this.output = output.copy();
            this.energyCost = energyCost;
            this.displayInputs = displayInputs;
        }
        public ItemStack getOutput() { return output.copy(); }
        /** Representative stacks may have wildcard metadata. Use matches on concrete variants before display. */
        public List<ItemStack> getDisplayInputs() { return copyInputs(displayInputs.get()); }
        public boolean matches(ItemStack input) { return input != null && !input.isEmpty() && matcher.test(input.copy()); }
    }
}
