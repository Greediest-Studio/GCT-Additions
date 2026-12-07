package com.shiver.gct_additions.common.world.biome;

import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.entity.EntityBeholder;
import com.shiver.gct_additions.common.entity.EntityBlueFlameBeholder.BlueFlameBeholderEntity;
import com.shiver.gct_additions.common.entity.EntityRemnantWandering.RemnantWanderingEntity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.registries.IForgeRegistry;

/** Event-created biome overlays; no entries are added to natural biome generation. */
public final class ArcanePlagueBiomes {
    public static final Biome WASTELAND = plagued("spellscarred_wasteland", "Spellscarred Wasteland",
            WarpedRuinBiomes.WASTELAND, 0x315F87);
    public static final Biome LOWLANDS = plagued("plagued_lowlands", "Plagued Lowlands",
            WarpedRuinBiomes.LOWLANDS, 0x2F6077);
    public static final Biome RIFT = plagued("spellscarred_rift", "Spellscarred Rift", WarpedRuinBiomes.RIFT, 0x426C9B);
    public static final Biome INCURSION = plagued("plagued_incursion", "Plagued Incursion",
            WarpedRuinBiomes.INCURSION, 0x4F538F);

    private ArcanePlagueBiomes() {}

    private static Biome plagued(String id, String name, Biome original, int color) {
        Biome biome = new BiomeWarped(id, name, original.getBaseHeight(), original.getHeightVariation(), color,
                ArcanePlagueBlocks.convert(original.topBlock));
        biome.fillerBlock = ArcanePlagueBlocks.convert(original.fillerBlock);
        for (EnumCreatureType type : EnumCreatureType.values()) {
            for (Biome.SpawnListEntry entry : original.getSpawnableList(type)) {
                if (entry.entityClass == RemnantWanderingEntity.class) continue;
                biome.getSpawnableList(type).add(entry.entityClass == EntityBeholder.class
                        ? new Biome.SpawnListEntry(BlueFlameBeholderEntity.class, entry.itemWeight,
                                entry.minGroupCount, entry.maxGroupCount)
                        : entry);
            }
        }
        return biome;
    }

    public static void register(IForgeRegistry<Biome> registry) {
        registry.registerAll(WASTELAND, LOWLANDS, RIFT, INCURSION);
    }

    public static void init() {
        BiomeDictionary.addTypes(WASTELAND, BiomeDictionary.Type.WASTELAND, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(LOWLANDS, BiomeDictionary.Type.SWAMP, BiomeDictionary.Type.WET,
                BiomeDictionary.Type.MUSHROOM, BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(RIFT, BiomeDictionary.Type.MOUNTAIN, BiomeDictionary.Type.WASTELAND,
                BiomeDictionary.Type.MAGICAL);
        BiomeDictionary.addTypes(INCURSION, BiomeDictionary.Type.WASTELAND, BiomeDictionary.Type.MAGICAL);
    }

    public static Biome convert(Biome original) {
        if (original == WarpedRuinBiomes.WASTELAND) return WASTELAND;
        if (original == WarpedRuinBiomes.LOWLANDS) return LOWLANDS;
        if (original == WarpedRuinBiomes.RIFT) return RIFT;
        if (original == WarpedRuinBiomes.INCURSION) return INCURSION;
        return original;
    }

    public static boolean isPlagued(Biome biome) {
        return biome == WASTELAND || biome == LOWLANDS || biome == RIFT || biome == INCURSION;
    }
}
