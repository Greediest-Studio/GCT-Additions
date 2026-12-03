package com.shiver.gct_additions.common.world.dimension;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.shiver.gct_additions.common.blocks.BlockAbyssLiquid;
import com.shiver.gct_additions.common.blocks.BlockWarprack;
import com.shiver.gct_additions.common.blocks.WarpedRuinBlocks;
import com.shiver.gct_additions.common.world.arcane.ArcaneBiomeAccess;
import com.shiver.gct_additions.common.world.biome.WarpedRuinBiomes;
import com.shiver.gct_additions.common.world.structure.TerrainSurfaceSnapshot;
import com.shiver.gct_additions.common.world.structure.StructureSeekAltarStructure;
import com.shiver.gct_additions.common.world.structure.WarpedRuinStructures;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.MapGenCaves;
import net.minecraft.world.gen.MapGenRavine;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.terraingen.TerrainGen;

final class WarpedRuinChunkGenerator implements IChunkGenerator {
    static final int SEA_LEVEL = 63;
    private static final int BLEND_RADIUS = 8;
    private static final int SAMPLE_WIDTH = 16 + BLEND_RADIUS * 2;
    private static final IBlockState ROCK = BlockWarprack.block.getDefaultState();
    private static final IBlockState FLUID = BlockAbyssLiquid.block.getDefaultState();
    private static final IBlockState AIR = Blocks.AIR.getDefaultState();
    private static final IBlockState LAVA = Blocks.LAVA.getDefaultState();

    private final World world;
    private final long seed;
    private final NoiseGeneratorPerlin broad;
    private final NoiseGeneratorPerlin detail;
    private final NoiseGeneratorPerlin folds;
    private final NoiseGeneratorPerlin islands;
    private final MapGenBase caves;
    private final MapGenBase ravines;
    private final Cache<Long, Terrain> heightCache = CacheBuilder.newBuilder().maximumSize(160).build();

    WarpedRuinChunkGenerator(World world, long seed) {
        this.world = world;
        this.seed = seed;
        world.setSeaLevel(SEA_LEVEL);
        Random random = new Random(seed);
        broad = new NoiseGeneratorPerlin(random, 2);
        detail = new NoiseGeneratorPerlin(random, 2);
        folds = new NoiseGeneratorPerlin(random, 1);
        islands = new NoiseGeneratorPerlin(random, 1);
        caves = TerrainGen.getModdedMapGen(new MapGenCaves() {
            @Override
            protected boolean isOceanBlock(ChunkPrimer primer, int x, int y, int z, int chunkX, int chunkZ) {
                return primer.getBlockState(x, y, z) == FLUID || super.isOceanBlock(primer, x, y, z, chunkX, chunkZ);
            }

            @Override
            protected void digBlock(ChunkPrimer primer, int x, int y, int z, int chunkX, int chunkZ,
                    boolean foundTop, IBlockState state, IBlockState above) {
                carveRock(primer, x, y, z, chunkX, chunkZ, state, above);
            }
        }, InitMapGenEvent.EventType.CAVE);
        ravines = TerrainGen.getModdedMapGen(new MapGenRavine() {
            @Override
            protected boolean isOceanBlock(ChunkPrimer primer, int x, int y, int z, int chunkX, int chunkZ) {
                return primer.getBlockState(x, y, z) == FLUID || super.isOceanBlock(primer, x, y, z, chunkX, chunkZ);
            }

            @Override
            protected void digBlock(ChunkPrimer primer, int x, int y, int z, int chunkX, int chunkZ, boolean foundTop) {
                carveRock(primer, x, y, z, chunkX, chunkZ, primer.getBlockState(x, y, z), primer.getBlockState(x, y + 1, z));
            }
        }, InitMapGenEvent.EventType.RAVINE);
    }

    private void carveRock(ChunkPrimer primer, int x, int y, int z, int chunkX, int chunkZ,
            IBlockState state, IBlockState above) {
        Terrain terrain = terrainAt(chunkX, chunkZ);
        int column = x + z * 16;
        if (terrain.altarPad[column] && y >= terrain.surface[column] - 7) {
            return;
        }
        if (state == ROCK && above != FLUID && !touchesNeighborPool(x, y, z, chunkX, chunkZ)) {
            primer.setBlockState(x, y, z, y <= 10 ? LAVA : AIR);
        }
    }

    private boolean touchesNeighborPool(int x, int y, int z, int chunkX, int chunkZ) {
        if (y >= SEA_LEVEL) {
            return false;
        }
        return (x == 0 && terrainAt(chunkX - 1, chunkZ).surface[15 + z * 16] < y)
                || (x == 15 && terrainAt(chunkX + 1, chunkZ).surface[z * 16] < y)
                || (z == 0 && terrainAt(chunkX, chunkZ - 1).surface[x + 15 * 16] < y)
                || (z == 15 && terrainAt(chunkX, chunkZ + 1).surface[x] < y);
    }

    @Override
    public Chunk generateChunk(int chunkX, int chunkZ) {
        Terrain terrain = terrainAt(chunkX, chunkZ);
        ChunkPrimer primer = new ChunkPrimer();
        Random random = new Random(seed ^ (chunkX * 341873128712L + chunkZ * 132897987541L));
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int surface = terrain.surface[x + z * 16];
                int bedrock = random.nextInt(4);
                for (int y = 0; y <= surface; y++) {
                    primer.setBlockState(x, y, z, y <= bedrock ? Blocks.BEDROCK.getDefaultState() : ROCK);
                }
                for (int y = surface + 1; y < SEA_LEVEL; y++) {
                    primer.setBlockState(x, y, z, FLUID);
                }
            }
        }
        caves.generate(world, chunkX, chunkZ, primer);
        ravines.generate(world, chunkX, chunkZ, primer);
        if (ForgeEventFactory.onReplaceBiomeBlocks(this, chunkX, chunkZ, primer, world)) {
            applySurface(primer, terrain);
        }
        Map<BlockPos, ResourceLocation> chests =
                WarpedRuinStructures.generateTerrain(world, chunkX, chunkZ, primer, this::sampleDrySurface);
        addIslands(primer, terrain);

        Chunk chunk = new Chunk(world, primer, chunkX, chunkZ);
        for (int i = 0; i < 256; i++) {
            ArcaneBiomeAccess.setBiome(chunk, i, terrain.biomes[i]);
        }
        chunk.generateSkylightMap();
        WarpedRuinStructures.configureTiles(chunk, chests);
        TerrainSurfaceSnapshot.capture(chunk);
        return chunk;
    }

    private Terrain terrainAt(int chunkX, int chunkZ) {
        long key = ChunkPos.asLong(chunkX, chunkZ);
        Terrain cached = heightCache.getIfPresent(key);
        if (cached != null) {
            return cached;
        }
        int startX = chunkX * 16;
        int startZ = chunkZ * 16;
        Biome[] biomes = world.getBiomeProvider().getBiomes(null, startX, startZ, 16, 16);
        Biome[] neighbors = world.getBiomeProvider().getBiomes(null, startX - BLEND_RADIUS,
                startZ - BLEND_RADIUS, SAMPLE_WIDTH, SAMPLE_WIDTH, false);
        BlockPos altar = StructureSeekAltarStructure.terrainAnchor(world.getSeed(),
                startX, startZ, startX + 15, startZ + 15, 12);
        Terrain terrain = new Terrain(biomes);
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                sampleColumn(terrain, neighbors, x, z, startX + x, startZ + z, altar);
            }
        }
        heightCache.put(key, terrain);
        return terrain;
    }

    private void sampleColumn(Terrain terrain, Biome[] neighbors, int x, int z, int worldX, int worldZ, BlockPos altar) {
        double coarse = broad.getValue(worldX / 190.0, worldZ / 190.0);
        double fine = detail.getValue(worldX / 36.0, worldZ / 36.0);
        double fracture = folds.getValue(worldX / 82.0 + fine * 0.24, worldZ / 82.0 - fine * 0.21);
        double channel = 1.0 - MathHelper.clamp(Math.abs(fracture) * 4.7, 0.0, 1.0);
        double ridge = Math.abs(fracture);
        double terrace = 79.0 + coarse * 7.0;
        // Keep broad, walkable shelves with short slopes between them.
        double shelf = Math.floor(terrace / 6.0) * 6.0;
        double edge = (terrace - shelf) / 6.0;
        double ramp = MathHelper.clamp((edge - 0.32) / 0.36, 0.0, 1.0);
        double wasteland = shelf + ramp * ramp * (3.0 - 2.0 * ramp) * 6.0 + fine * 1.8;
        double lowlands = 58.0 + coarse * 3.5 + fine * 4.0 + ridge * ridge * 23.0;
        double rift = 101.0 + coarse * 8.0 + fine * 5.0 - channel * channel * 58.0;
        double incursion = 88.0 + coarse * 11.0 + fine * 6.0 + ridge * 14.0;

        double blended = 0.0;
        int incursionWeight = 0;
        // Soften relief across biome transitions using the exact column-scale biome map.
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                int weight = (3 - Math.abs(dx)) * (3 - Math.abs(dz));
                int index = x + BLEND_RADIUS + dx * 4 + (z + BLEND_RADIUS + dz * 4) * SAMPLE_WIDTH;
                Biome biome = neighbors[index];
                if (biome == WarpedRuinBiomes.LOWLANDS) {
                    blended += lowlands * weight;
                } else if (biome == WarpedRuinBiomes.RIFT) {
                    blended += rift * weight;
                } else if (biome == WarpedRuinBiomes.INCURSION) {
                    blended += incursion * weight;
                    incursionWeight += weight;
                } else {
                    blended += wasteland * weight;
                }
            }
        }
        int column = x + z * 16;
        double height = blended / 81.0;
        double altarWeight = 0.0;
        if (altar != null) {
            int distanceX = Math.max(altar.getX() - worldX,
                    worldX - (altar.getX() + StructureSeekAltarStructure.SIZE_X - 1));
            int distanceZ = Math.max(altar.getZ() - worldZ,
                    worldZ - (altar.getZ() + StructureSeekAltarStructure.SIZE_Z - 1));
            int distance = Math.max(0, Math.max(distanceX, distanceZ));
            double skirt = MathHelper.clamp(distance / 12.0, 0.0, 1.0);
            altarWeight = 1.0 - skirt * skirt * (3.0 - 2.0 * skirt);
            int centerX = altar.getX() + StructureSeekAltarStructure.SIZE_X / 2;
            int centerZ = altar.getZ() + StructureSeekAltarStructure.SIZE_Z / 2;
            double altarHeight = Math.max(SEA_LEVEL + 6, 79.0
                    + broad.getValue(centerX / 190.0, centerZ / 190.0) * 7.0);
            height = height * (1.0 - altarWeight) + Math.floor(altarHeight) * altarWeight;
            terrain.altarPad[column] = distance <= 2;
        }
        int surface = MathHelper.clamp(MathHelper.floor(height), 28, 143);
        terrain.surface[column] = surface;
        if (altarWeight == 0.0 && terrain.biomes[column] == WarpedRuinBiomes.INCURSION && incursionWeight >= 69) {
            double island = islands.getValue(worldX / 28.0, worldZ / 28.0) + fine * 0.12;
            if (island > 0.67) {
                int center = 137 + MathHelper.floor(coarse * 12.0);
                int halfThickness = 1 + MathHelper.floor((island - 0.67) * 20.0);
                int bottom = center - halfThickness;
                if (bottom >= surface + 14) {
                    terrain.islandBottom[column] = bottom;
                    terrain.islandTop[column] = center + halfThickness / 2;
                }
            }
        }
    }

    private int sampleDrySurface(int worldX, int worldZ) {
        Terrain terrain = terrainAt(worldX >> 4, worldZ >> 4);
        int height = terrain.surface[(worldX & 15) + (worldZ & 15) * 16];
        return height >= SEA_LEVEL ? height : -1;
    }

    private void applySurface(ChunkPrimer primer, Terrain terrain) {
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int column = x + z * 16;
                Biome biome = terrain.biomes[column];
                int y = terrain.surface[column];
                while (y > 11 && primer.getBlockState(x, y, z) == AIR) {
                    y--;
                }
                if (primer.getBlockState(x, y, z) == ROCK) {
                    primer.setBlockState(x, y, z, biome.topBlock);
                }
                if (biome == WarpedRuinBiomes.RIFT && y > SEA_LEVEL) {
                    for (int depth = 1; depth <= 4; depth++) {
                        int ledge = y - depth;
                        if (primer.getBlockState(x, ledge, z) == ROCK && hasOpenSide(primer, x, ledge, z)) {
                            primer.setBlockState(x, ledge, z, biome.topBlock);
                        }
                    }
                }
            }
        }
    }

    private static boolean hasOpenSide(ChunkPrimer primer, int x, int y, int z) {
        return x > 0 && primer.getBlockState(x - 1, y, z) == AIR
                || x < 15 && primer.getBlockState(x + 1, y, z) == AIR
                || z > 0 && primer.getBlockState(x, y, z - 1) == AIR
                || z < 15 && primer.getBlockState(x, y, z + 1) == AIR;
    }

    private void addIslands(ChunkPrimer primer, Terrain terrain) {
        for (int column = 0; column < 256; column++) {
            if (terrain.islandBottom[column] == 0) {
                continue;
            }
            int top = terrain.islandTop[column];
            for (int y = terrain.islandBottom[column]; y <= top; y++) {
                int x = column & 15;
                int z = column >> 4;
                if (primer.getBlockState(x, y, z) == AIR) {
                    primer.setBlockState(x, y, z, y == top ? WarpedRuinBiomes.INCURSION.topBlock : ROCK);
                }
            }
        }
    }

    @Override
    public void populate(int chunkX, int chunkZ) {
        Random random = new Random(0L);
        MapGenBase.setupChunkSeed(world.getSeed(), random, chunkX, chunkZ);
        BlockPos origin = new BlockPos(chunkX << 4, 0, chunkZ << 4);
        boolean previousFalling = BlockFalling.fallInstantly;
        BlockFalling.fallInstantly = true;
        try {
            ForgeEventFactory.onChunkPopulate(true, this, world, random, chunkX, chunkZ, false);
            MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Pre(world, random, origin));
            if (TerrainGen.decorate(world, random, origin, DecorateBiomeEvent.Decorate.EventType.CUSTOM)) {
                decorateTerrain(origin, terrainAt(chunkX, chunkZ), random);
            }
            MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Post(world, random, origin));
            if (TerrainGen.populate(this, world, random, chunkX, chunkZ, false, PopulateChunkEvent.Populate.EventType.ANIMALS)) {
                Biome biome = world.getBiome(origin.add(8, 0, 8));
                WorldEntitySpawner.performWorldGenSpawning(world, biome, origin.getX() + 8, origin.getZ() + 8, 16, 16, random);
            }
            ForgeEventFactory.onChunkPopulate(false, this, world, random, chunkX, chunkZ, false);
        } finally {
            BlockFalling.fallInstantly = previousFalling;
        }
    }

    private void decorateTerrain(BlockPos origin, Terrain terrain, Random random) {
        for (int attempt = 0; attempt < 55; attempt++) {
            int x = random.nextInt(16);
            int z = random.nextInt(16);
            int column = x + z * 16;
            Biome biome = terrain.biomes[column];
            if (biome == WarpedRuinBiomes.WASTELAND) {
                continue;
            }
            int y = terrain.surface[column];
            BlockPos ground = origin.add(x, y, z);
            if (y >= SEA_LEVEL - 1 && biome == WarpedRuinBiomes.LOWLANDS) {
                WarpedRuinBlocks.placeGroundPlant(world, ground.up(), random);
            } else if (biome == WarpedRuinBiomes.RIFT || biome == WarpedRuinBiomes.INCURSION) {
                decorateDistortion(ground, terrain, column, biome, random);
            }
        }
    }

    private void decorateDistortion(BlockPos ground, Terrain terrain, int column, Biome biome, Random random) {
        if (biome == WarpedRuinBiomes.INCURSION && random.nextInt(3) == 0) {
            int islandTop = terrain.islandTop[column];
            BlockPos surface = islandTop == 0 ? ground : new BlockPos(ground.getX(), islandTop, ground.getZ());
            if (world.getBlockState(surface) == biome.topBlock && world.isAirBlock(surface.up())) {
                if (random.nextInt(4) == 0) {
                    world.setBlockState(surface.up(), WarpedRuinBlocks.FARSTONE.getDefaultState(), 2);
                } else {
                    WarpedRuinBlocks.placeGroundPlant(world, surface.up(), random);
                }
            }
        }
        if (random.nextInt(3) != 0) {
            return;
        }
        int islandBottom = terrain.islandBottom[column];
        int maxY = islandBottom > 0 ? islandBottom - 1 : ground.getY() - 2;
        int minY = islandBottom > 0 ? maxY : Math.max(SEA_LEVEL, maxY - 30);
        for (int y = maxY; y >= minY; y--) {
            if (WarpedRuinBlocks.placeHangingVine(world, new BlockPos(ground.getX(), y, ground.getZ()), random)) {
                break;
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

    private static final class Terrain {
        private final Biome[] biomes;
        private final int[] surface = new int[256];
        private final int[] islandBottom = new int[256];
        private final int[] islandTop = new int[256];
        private final boolean[] altarPad = new boolean[256];

        Terrain(Biome[] biomes) {
            this.biomes = biomes;
        }
    }
}
