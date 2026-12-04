// Example only: copy this file into your instance's scripts/ directory to enable it.
import mods.gct_additions.FarRealmConverter;

// id, one input item/ingredient, output, total Far Realm Energy cost.
// Each conversion always takes 100 game ticks (5 seconds at 20 TPS).
FarRealmConverter.addRecipe("demo_plagueflame_pearl", <minecraft:ender_pearl>, <gct_additions:plagueflame_pearl>, 100);

// Ore dictionary ingredients and normal CraftTweaker NBT conditions are supported.
// FarRealmConverter.addRecipe("demo_ore_recipe", <ore:ingotIron>, <minecraft:gold_ingot>, 1000);

// The energy argument is optional; its default is 100.
// FarRealmConverter.addRecipe("demo_default_cost", <minecraft:quartz>, <minecraft:ender_pearl>);

// Remove recipes by their unique id, or clear the entire converter recipe list.
// FarRealmConverter.removeRecipe("demo_plagueflame_pearl");
// FarRealmConverter.removeAll();
