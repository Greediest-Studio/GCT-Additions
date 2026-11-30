package com.shiver.gct_additions.common.world.structure;

import com.shiver.gct_additions.common.world.dimension.WorldAlfheim;
import com.shiver.gct_additions.common.world.dimension.WorldStarland;
import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

public class GctAdditionsStructureGenerator implements IWorldGenerator {
    private final StructureFeature[] structures = {
            new StructureDIM54Portal1(),
            new StructureDIM54Portal2(),
            new StructureSeekAltarStructure(),
            new StructureStrChurch(),
            new StructureStrBar(),
            new StructureStrBlacksmith(),
            new StructureStrFarm(),
            new StructureStrFarmhouse(),
            new StructureStrHouse(),
            new StructureStrLibarary(),
            new StructureStrStorage(),
            new StructureStrTower1(),
            new StructureStrTower2(),
            new StructureHeavenStonePostSmall(),
            new StructureHeavenStonePostSmall2(),
            new StructureHeavenStonePostLarge(),
            new StructureHeavenPortal(),
            new StructureReversedDungeon(),
            new StructureElvenPost(),
            new StructureEndWitheriumComet(),
            new StructureMeteoriteBall(),
            new StructureObsidioriteBig(),
            new StructureObsidioriteMiddle(),
            new StructureObsidioriteSmall(),
            new StructureObsidioriteTiny(),
            new StructureOrder1(),
            new StructureOrder2(),
            new StructureOrderB(),
            new StructureOrderStoneRod(),
            new StructureOrderStoneRod2(),
            new StructureReditriteMeteor1(),
            new StructureReditriteMeteor2(),
            new StructureVoidBedrockRod1(),
            new StructureVoidBedrockRod2(),
            new StructureVoidBedrockRod3(),
            new StructureVoidBedrockRod4(),
            new StructureVoidBedrockRodTreasure()
    };

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator,
            IChunkProvider chunkProvider) {
        int blockX = chunkX * 16;
        int blockZ = chunkZ * 16;
        int dimensionId = world.provider.getDimension();

        if (dimensionId == WorldAlfheim.DIMID) {
            AlfheimVegetation.generateOasisLake(new Random(random.nextLong()), blockX, blockZ, world);
        }
        for (StructureFeature structure : structures) {
            structure.generateWorld(random, blockX, blockZ, world, dimensionId, chunkGenerator, chunkProvider);
        }
        GctAdditionsTreeGenerator.generate(random, blockX, blockZ, world, dimensionId);
        GctAdditionsOreGenerator.generate(random, blockX, blockZ, world, dimensionId);
        if (dimensionId == WorldStarland.DIMID) {
            StarlandTrees.decorate(world, random, blockX, blockZ);
            StarlandVegetation.generate(world, random, blockX, blockZ);
        }
        if (dimensionId == WorldAlfheim.DIMID) {
            AlfheimVegetation.generate(random, blockX, blockZ, world);
            AlfheimSeafloor.generate(world, blockX, blockZ);
        }
    }
}
