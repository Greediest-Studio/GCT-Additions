package com.shiver.gct_additions.common.world.biome;

import com.shiver.gct_additions.common.blocks.WarpedRuinBlocks;
import com.shiver.gct_additions.common.entity.EntityBlueFlameBeholder.BlueFlameBeholderEntity;
import com.shiver.gct_additions.common.entity.EntityDarkerLesserShoggoth.DarkerLesserShoggothEntity;
import com.shiver.gct_additions.common.entity.EntityMixtureShoggoth.MixtureShoggothEntity;
import com.shiver.gct_additions.common.entity.EntityRemnantWandering.RemnantWanderingEntity;
import com.shiver.gct_additions.common.entity.EntityRottened.RottenedEntity;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.registries.IForgeRegistry;

public final class WarpedRuinBiomes {
    public static final Biome WASTELAND = BiomeWarped.biome;
    public static final Biome LOWLANDS = new BiomeWarped("warped_lowlands", "Fetid Lowlands", -0.32F, 0.16F, 0x555132,
            WarpedRuinBlocks.BOG_CRUST.getDefaultState())
            .addMonster(RottenedEntity.class, 18, 1, 3)
            .addMonster(RemnantWanderingEntity.class, 10, 1, 2);
    public static final Biome RIFT = new BiomeWarped("warped_rift", "Twisted Rift", 0.2F, 0.68F, 0x4C4253,
            WarpedRuinBlocks.RIFT_SHALE.getDefaultState())
            .addMonster(DarkerLesserShoggothEntity.class, 9, 1, 2)
            .addMonster(RemnantWanderingEntity.class, 12, 1, 2);
    public static final Biome INCURSION = new BiomeWarped("warped_incursion", "Far Realm Incursion", 0.63F, 0.42F, 0x51426D,
            WarpedRuinBlocks.FARSTONE.getDefaultState())
            .addMonster(BlueFlameBeholderEntity.class, 14, 1, 2)
            .addMonster(MixtureShoggothEntity.class, 2, 1, 1)
            .addMonster(RemnantWanderingEntity.class, 8, 1, 2);

    private WarpedRuinBiomes() {
    }

    static void register(IForgeRegistry<Biome> registry) {
        registry.registerAll(LOWLANDS, RIFT, INCURSION);
    }

    static void init() {
        BiomeDictionary.addTypes(LOWLANDS, BiomeDictionary.Type.SWAMP, BiomeDictionary.Type.WET, BiomeDictionary.Type.MUSHROOM);
        BiomeDictionary.addTypes(RIFT, BiomeDictionary.Type.MOUNTAIN, BiomeDictionary.Type.WASTELAND);
        BiomeDictionary.addTypes(INCURSION, BiomeDictionary.Type.MAGICAL, BiomeDictionary.Type.WASTELAND);
    }
}
