package com.shiver.gct_additions.common.world.biome;

import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.event.RegistryEvent;

public final class GctAdditionsBiomes {
    private GctAdditionsBiomes() {
    }

    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        event.getRegistry().registerAll(
                BiomeDarkerRealm.biome,
                BiomeWarped.biome,
                BiomeBloodyplain.biome,
                BiomeCurruptplain.biome,
                BiomeManaForest.biome,
                BiomeEverheavenWaste.biome,
                BiomeAlfheimPlain.biome,
                BiomeManaForestHill.biome,
                BiomeAlfheimPlainHill.biome,
                BiomeAlfheimDesert.biome,
                BiomeAlfheimDesertHill.biome,
                BiomeAlfheimDesertRichland.biome,
                BiomeAlfheimForest.biome,
                BiomeReversedForest.biome,
                BiomeAriesForest.biome,
                BiomeTaurusPlataeu.biome,
                BiomeGeminiValley.biome,
                BiomeCancerHills.biome,
                BiomeLeoBadlands.biome,
                BiomeVirgoPlain.biome,
                BiomeCapricornsCliffs.biome,
                BiomeAquariusIceplain.biome,
                BiomePiscesOcean.biome,
                BiomeSagittariusDenseforest.biome,
                BiomeScorpioDesert.biome,
                BiomeLibraIsland.biome,
                BiomeVoidPlain.biome,
                BiomeVoidHill.biome,
                BiomeNowhere.biome,
                BiomeOrderPlain.biome,
                BiomeOrderPlateu.biome,
                BiomeOrderBasin.biome,
                BiomeAlfheimVariants.DREAM_FIELDS,
                BiomeAlfheimVariants.FLOWER_FIELDS,
                BiomeAlfheimVariants.ELVEN_OASIS,
                BiomeAlfheimVariants.ELVEN_SEA,
                BiomeAlfheimVariants.RADIANT_HIGHLANDS,
                BiomeAlfheimVariants.RAINBOW_FOREST,
                BiomeAlfheimVariants.ELVEN_RIVER
        );
        StarlandBiomes.register(event.getRegistry());
        event.getRegistry().register(BiomeDarkerRealmGrove.biome);
        WarpedRuinBiomes.register(event.getRegistry());
        ArcanePlagueBiomes.register(event.getRegistry());
        BiomeDictionary.addTypes(BiomeAlfheimVariants.ELVEN_SEA, BiomeDictionary.Type.OCEAN,
                BiomeDictionary.Type.WATER, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeAlfheimVariants.ELVEN_RIVER, BiomeDictionary.Type.RIVER,
                BiomeDictionary.Type.WATER, BiomeDictionary.Type.MAGICAL);
    }

    public static void init() {
        StarlandBiomes.init();
        WarpedRuinBiomes.init();
        ArcanePlagueBiomes.init();
        BiomeManager.addBiome(BiomeManager.BiomeType.WARM, new BiomeManager.BiomeEntry(BiomeManaForest.biome, 8));
        BiomeManager.addBiome(BiomeManager.BiomeType.WARM, new BiomeManager.BiomeEntry(BiomeManaForestHill.biome, 2));
        BiomeDictionary.addTypes(BiomeDarkerRealm.biome, BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.DRY);
        BiomeDictionary.addTypes(BiomeDarkerRealmGrove.biome, BiomeDictionary.Type.LUSH,
                BiomeDictionary.Type.WET, BiomeDictionary.Type.MUSHROOM);
        BiomeDictionary.addTypes(BiomeWarped.biome, BiomeDictionary.Type.HOT, BiomeDictionary.Type.PLAINS,
                BiomeDictionary.Type.SAVANNA, BiomeDictionary.Type.DRY);
        BiomeDictionary.addTypes(BiomeBloodyplain.biome, BiomeDictionary.Type.WASTELAND);
        BiomeDictionary.addTypes(BiomeCurruptplain.biome, BiomeDictionary.Type.WASTELAND);
        BiomeDictionary.addTypes(BiomeManaForest.biome, BiomeDictionary.Type.FOREST);
        BiomeDictionary.addTypes(BiomeEverheavenWaste.biome, BiomeDictionary.Type.WASTELAND,
                BiomeDictionary.Type.VOID, BiomeDictionary.Type.DEAD);
        BiomeDictionary.addTypes(BiomeAlfheimPlain.biome, BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeManaForestHill.biome, BiomeDictionary.Type.FOREST);
        BiomeDictionary.addTypes(BiomeAlfheimPlainHill.biome, BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeAlfheimDesert.biome, BiomeDictionary.Type.SANDY, BiomeDictionary.Type.DRY);
        BiomeDictionary.addTypes(BiomeAlfheimDesertHill.biome, BiomeDictionary.Type.SANDY, BiomeDictionary.Type.DRY);
        BiomeDictionary.addTypes(BiomeAlfheimDesertRichland.biome, BiomeDictionary.Type.SANDY, BiomeDictionary.Type.DRY);
        BiomeDictionary.addTypes(BiomeAlfheimForest.biome, BiomeDictionary.Type.MAGICAL, BiomeDictionary.Type.FOREST);
        BiomeDictionary.addTypes(BiomeReversedForest.biome, BiomeDictionary.Type.FOREST,
                BiomeDictionary.Type.MUSHROOM, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeAlfheimVariants.DREAM_FIELDS, BiomeDictionary.Type.PLAINS,
                BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeAlfheimVariants.FLOWER_FIELDS, BiomeDictionary.Type.PLAINS,
                BiomeDictionary.Type.LUSH, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeAlfheimVariants.ELVEN_OASIS, BiomeDictionary.Type.HOT,
                BiomeDictionary.Type.LUSH, BiomeDictionary.Type.SANDY);
        BiomeDictionary.addTypes(BiomeAlfheimVariants.RADIANT_HIGHLANDS, BiomeDictionary.Type.HILLS,
                BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeAlfheimVariants.RAINBOW_FOREST, BiomeDictionary.Type.FOREST,
                BiomeDictionary.Type.LUSH, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeAriesForest.biome, BiomeDictionary.Type.FOREST);
        BiomeDictionary.addTypes(BiomeCancerHills.biome, BiomeDictionary.Type.HILLS);
        BiomeDictionary.addTypes(BiomeLeoBadlands.biome, BiomeDictionary.Type.WASTELAND);
        BiomeDictionary.addTypes(BiomeVirgoPlain.biome, BiomeDictionary.Type.PLAINS);
        BiomeDictionary.addTypes(BiomeCapricornsCliffs.biome, BiomeDictionary.Type.MOUNTAIN);
        BiomeDictionary.addTypes(BiomeAquariusIceplain.biome, BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.COLD);
        BiomeDictionary.addTypes(BiomePiscesOcean.biome, BiomeDictionary.Type.OCEAN);
        BiomeDictionary.addTypes(BiomeSagittariusDenseforest.biome, BiomeDictionary.Type.FOREST);
        BiomeDictionary.addTypes(BiomeScorpioDesert.biome, BiomeDictionary.Type.WASTELAND);
        BiomeDictionary.addTypes(BiomeLibraIsland.biome, BiomeDictionary.Type.WASTELAND);
        BiomeDictionary.addTypes(BiomeTaurusPlataeu.biome, BiomeDictionary.Type.HILLS);
        BiomeDictionary.addTypes(BiomeGeminiValley.biome, BiomeDictionary.Type.PLAINS);
        BiomeDictionary.addTypes(BiomeOrderPlain.biome, BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeOrderPlateu.biome, BiomeDictionary.Type.HILLS, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(BiomeOrderBasin.biome, BiomeDictionary.Type.PLAINS, BiomeDictionary.Type.MAGICAL);
        BiomeVoidPlain.init();
        BiomeVoidHill.init();
        BiomeNowhere.init();
    }
}
