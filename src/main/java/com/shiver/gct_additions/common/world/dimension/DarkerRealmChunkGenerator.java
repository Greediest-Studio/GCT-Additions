package com.shiver.gct_additions.common.world.dimension;

import com.shiver.gct_additions.common.blocks.BlockDenseDarkstone;
import com.shiver.gct_additions.common.blocks.DarkerRealmPlants;
import com.shiver.gct_additions.common.world.biome.BiomeDarkerRealmGrove;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.MapGenCavesHell;
import net.minecraft.world.gen.NoiseGeneratorOctaves;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.terraingen.ChunkGeneratorEvent;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraftforge.fml.common.eventhandler.Event;

final class DarkerRealmChunkGenerator implements IChunkGenerator {
    static final int HEIGHT = 256;
    private static final int WATER_LEVEL = 32;
    private static final int HORIZONTAL_STEP = 4;
    private static final int VERTICAL_STEP = 8;
    private static final int HORIZONTAL_SAMPLES = 16 / HORIZONTAL_STEP + 1;
    private static final int VERTICAL_SAMPLES = HEIGHT / VERTICAL_STEP + 1;
    private static final IBlockState STONE = BlockDenseDarkstone.block.getDefaultState();
    private static final IBlockState WATER = Blocks.WATER.getDefaultState();
    private static final IBlockState BEDROCK = Blocks.BEDROCK.getDefaultState();

    private final World world;
    private final Random random;
    private final NoiseGeneratorOctaves lowDensity;
    private final NoiseGeneratorOctaves highDensity;
    private final NoiseGeneratorOctaves blendDensity;
    private final MapGenBase caves;
    private final double[] density = new double[HORIZONTAL_SAMPLES * HORIZONTAL_SAMPLES * VERTICAL_SAMPLES];
    private double[] lowNoise;
    private double[] highNoise;
    private double[] blendNoise;

    DarkerRealmChunkGenerator(World world, long seed) {
        this.world = world;
        this.world.setSeaLevel(WATER_LEVEL);
        random = new Random(seed);
        lowDensity = new NoiseGeneratorOctaves(random, 16);
        highDensity = new NoiseGeneratorOctaves(random, 16);
        blendDensity = new NoiseGeneratorOctaves(random, 8);
        caves = TerrainGen.getModdedMapGen(new DarkerCaves(), InitMapGenEvent.EventType.NETHER_CAVE);
    }

    @Override
    public Chunk generateChunk(int chunkX, int chunkZ) {
        random.setSeed(chunkX * 341873128712L + chunkZ * 132897987541L ^ world.getSeed());
        ChunkPrimer primer = new ChunkPrimer();
        fillTerrain(primer, sampleDensity(chunkX * 4, chunkZ * 4));
        caves.generate(world, chunkX, chunkZ, primer);
        Biome[] biomes = world.getBiomeProvider().getBiomes(null, chunkX * 16, chunkZ * 16, 16, 16);
        buildSurfaces(chunkX, chunkZ, primer, biomes);
        Chunk chunk = new Chunk(world, primer, chunkX, chunkZ);
        byte[] biomeIds = chunk.getBiomeArray();
        for (int i = 0; i < biomeIds.length; i++) {
            biomeIds[i] = (byte) Biome.getIdForBiome(biomes[i]);
        }
        chunk.generateSkylightMap();
        chunk.resetRelightChecks();
        return chunk;
    }

    private double[] sampleDensity(int x, int z) {
        int width = HORIZONTAL_SAMPLES;
        int height = VERTICAL_SAMPLES;
        ChunkGeneratorEvent.InitNoiseField event =
                new ChunkGeneratorEvent.InitNoiseField(this, density, x, 0, z, width, height, width);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.getResult() == Event.Result.DENY) {
            return event.getNoisefield();
        }

        lowNoise = lowDensity.generateNoiseOctaves(lowNoise, x, 0, z, width, height, width, 684.412, 2053.236, 684.412);
        highNoise = highDensity.generateNoiseOctaves(highNoise, x, 0, z, width, height, width, 684.412, 2053.236, 684.412);
        blendNoise = blendDensity.generateNoiseOctaves(blendNoise, x, 0, z, width, height, width, 8.55515, 34.2206, 8.55515);
        for (int i = 0; i < density.length; i++) {
            int y = i % height;
            int edge = Math.max(0, 4 - Math.min(y, height - 1 - y));
            double verticalBias = Math.cos(y * Math.PI * 6.0 / height) * 2.0 - edge * edge * edge * 10.0;
            double blend = (blendNoise[i] / 10.0 + 1.0) * 0.5;
            density[i] = MathHelper.clampedLerp(lowNoise[i] / 512.0, highNoise[i] / 512.0, blend) - verticalBias;
        }
        return density;
    }

    private static void fillTerrain(ChunkPrimer primer, double[] field) {
        for (int x = 0; x < 16; x++) {
            int gridX = x / HORIZONTAL_STEP;
            double blendX = (x % HORIZONTAL_STEP) / (double) HORIZONTAL_STEP;
            for (int z = 0; z < 16; z++) {
                int gridZ = z / HORIZONTAL_STEP;
                double blendZ = (z % HORIZONTAL_STEP) / (double) HORIZONTAL_STEP;
                double lower = interpolateSlice(field, gridX, gridZ, 0, blendX, blendZ);
                for (int y = 0; y < VERTICAL_SAMPLES - 1; y++) {
                    double upper = interpolateSlice(field, gridX, gridZ, y + 1, blendX, blendZ);
                    for (int step = 0; step < VERTICAL_STEP; step++) {
                        int blockY = y * VERTICAL_STEP + step;
                        if (lerp(lower, upper, step / (double) VERTICAL_STEP) > 0.0) {
                            primer.setBlockState(x, blockY, z, STONE);
                        } else if (blockY < WATER_LEVEL) {
                            primer.setBlockState(x, blockY, z, WATER);
                        }
                    }
                    lower = upper;
                }
            }
        }
    }

    private static double interpolateSlice(double[] field, int x, int z, int y, double blendX, double blendZ) {
        int near = (x * HORIZONTAL_SAMPLES + z) * VERTICAL_SAMPLES + y;
        int far = near + HORIZONTAL_SAMPLES * VERTICAL_SAMPLES;
        return lerp(lerp(field[near], field[far], blendX),
                lerp(field[near + VERTICAL_SAMPLES], field[far + VERTICAL_SAMPLES], blendX), blendZ);
    }

    private static double lerp(double start, double end, double alpha) {
        return start + (end - start) * alpha;
    }

    private void buildSurfaces(int chunkX, int chunkZ, ChunkPrimer primer, Biome[] biomes) {
        boolean replaceSurfaces = ForgeEventFactory.onReplaceBiomeBlocks(this, chunkX, chunkZ, primer, world);
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int floor = random.nextInt(5);
                int ceiling = HEIGHT - 1 - random.nextInt(5);
                for (int y = 0; y <= floor; y++) {
                    primer.setBlockState(x, y, z, BEDROCK);
                }
                for (int y = ceiling; y < HEIGHT; y++) {
                    primer.setBlockState(x, y, z, BEDROCK);
                }
                Biome biome = biomes[x + z * 16];
                if (replaceSurfaces && biome == BiomeDarkerRealmGrove.biome) {
                    for (int y = floor + 1; y < ceiling - 1; y++) {
                        if (primer.getBlockState(x, y, z) == STONE
                                && primer.getBlockState(x, y + 1, z).getBlock() == Blocks.AIR) {
                            primer.setBlockState(x, y, z, biome.topBlock);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void populate(int chunkX, int chunkZ) {
        MapGenBase.setupChunkSeed(world.getSeed(), random, chunkX, chunkZ);
        BlockPos origin = new BlockPos(chunkX * 16, 0, chunkZ * 16);
        Biome biome = world.getBiome(origin.add(16, 0, 16));
        boolean previousFalling = BlockFalling.fallInstantly;
        BlockFalling.fallInstantly = true;
        try {
            ForgeEventFactory.onChunkPopulate(true, this, world, random, chunkX, chunkZ, false);
            MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Pre(world, random, origin));
            biome.decorate(world, random, origin);
            if (TerrainGen.decorate(world, random, origin, DecorateBiomeEvent.Decorate.EventType.GRASS)) {
                growCavePlants(origin);
            }
            MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Post(world, random, origin));
            if (TerrainGen.populate(this, world, random, chunkX, chunkZ, false, PopulateChunkEvent.Populate.EventType.ANIMALS)) {
                WorldEntitySpawner.performWorldGenSpawning(world, biome, origin.getX() + 8, origin.getZ() + 8, 16, 16, random);
            }
            ForgeEventFactory.onChunkPopulate(false, this, world, random, chunkX, chunkZ, false);
        } finally {
            BlockFalling.fallInstantly = previousFalling;
        }
    }

    private void growCavePlants(BlockPos origin) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int attempt = 0; attempt < 48; attempt++) {
            int x = origin.getX() + random.nextInt(16);
            int z = origin.getZ() + random.nextInt(16);
            if (world.getBiome(pos.setPos(x, 0, z)) != BiomeDarkerRealmGrove.biome) {
                continue;
            }
            for (int y = 5; y < HEIGHT - 1; y++) {
                pos.setPos(x, y, z);
                if (world.getBlockState(pos).getBlock() == DarkerRealmPlants.MOSS && random.nextInt(3) == 0) {
                    DarkerRealmPlants.placePlant(world, new BlockPos(x, y + 1, z), random);
                }
            }
        }
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return world.getBiome(pos).getSpawnableList(type);
    }

    @Override
    public void recreateStructures(Chunk chunk, int x, int z) {}

    @Override
    public boolean generateStructures(Chunk chunk, int x, int z) {
        return false;
    }

    @Override
    public boolean isInsideStructure(World world, String name, BlockPos pos) {
        return false;
    }

    @Override
    public BlockPos getNearestStructurePos(World world, String name, BlockPos pos, boolean unexplored) {
        return null;
    }

    private static final class DarkerCaves extends MapGenCavesHell {
        @Override
        public void generate(World world, int x, int z, ChunkPrimer primer) {
            super.generate(world, x, z, new CaveSlice(primer, 0));
            super.generate(world, x, z, new CaveSlice(primer, HEIGHT / 2));
        }

        @Override
        protected void recursiveGenerate(World world, int x, int z, int targetX, int targetZ, ChunkPrimer primer) {
            if (((CaveSlice) primer).baseY != 0) {
                rand.setSeed(rand.nextLong() ^ 0x5DD86A03L);
            }
            super.recursiveGenerate(world, x, z, targetX, targetZ, primer);
        }
    }

    // The 1.12 Nether carver works in a 128-block slice and tests for vanilla rocks and liquids.
    private static final class CaveSlice extends ChunkPrimer {
        private final ChunkPrimer terrain;
        private final int baseY;

        CaveSlice(ChunkPrimer terrain, int baseY) {
            this.terrain = terrain;
            this.baseY = baseY;
        }

        @Override
        public IBlockState getBlockState(int x, int y, int z) {
            IBlockState state = terrain.getBlockState(x, baseY + y, z);
            if (state == STONE) {
                return Blocks.NETHERRACK.getDefaultState();
            }
            return state == WATER ? Blocks.LAVA.getDefaultState() : state;
        }

        @Override
        public void setBlockState(int x, int y, int z, IBlockState state) {
            terrain.setBlockState(x, baseY + y, z, state);
        }
    }
}
