package com.shiver.gct_additions.common.world.arcane;

import com.shiver.gct_additions.Tags;
import net.minecraftforge.common.config.Config;

@Config(modid = Tags.MOD_ID, name = "gct_additions/arcane_detonation")
public final class ArcaneDetonationConfig {
    @Config.Comment("Permanent plague radius in blocks. Sixteen chunks is 256 blocks.")
    @Config.RangeInt(min = 256, max = 1024)
    public static int plagueRadius = 256;
    @Config.RangeInt(min = 0, max = 64)
    public static int fringeWidth = 24;
    @Config.RangeInt(min = 4, max = 48)
    public static int blastRadius = 24;
    @Config.RangeInt(min = 40, max = 1200)
    public static int fuseTicks = 240;
    @Config.RangeInt(min = 400, max = 24000)
    public static int conversionTicks = 3600;
    @Config.Comment("New detonations can collapse or lift small natural terrain patches during conversion.")
    public static boolean terrainAnomalies = true;
    @Config.Comment("Add permanent blue-veined spire clusters, rubble and scarred stone to converted DIM55 terrain, including older plague areas as they load.")
    public static boolean plagueLandscape = true;
    @Config.Comment("Chance per converted surface column to ignite permanent bluefire on plagued stone.")
    @Config.RangeDouble(min = 0.0, max = 0.1)
    public static double surfaceFireChance = 0.006;
    @Config.RangeInt(min = 64, max = 4096)
    public static int blockChangesPerTick = 1024;
    @Config.RangeInt(min = 1024, max = 65536)
    public static int blockReadsPerTick = 16384;
    @Config.RangeInt(min = 1, max = 10)
    public static int workMillisecondsPerTick = 2;

    private ArcaneDetonationConfig() {}
}
