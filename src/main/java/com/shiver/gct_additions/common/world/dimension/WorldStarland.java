package com.shiver.gct_additions.common.world.dimension;

import java.util.List;
import java.util.Map;
import java.util.Random;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import javax.annotation.Nullable;
import com.shiver.gct_additions.common.blocks.BlockPolarisite;
import com.shiver.gct_additions.common.world.biome.StarlandBiomes;
import com.shiver.gct_additions.common.world.structure.StarlandStructures;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.state.IBlockState;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeCache;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.MapGenCaves;
import net.minecraft.world.gen.MapGenRavine;
import net.minecraft.world.gen.NoiseGeneratorOctaves;
import net.minecraft.world.gen.NoiseGeneratorPerlin;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class WorldStarland {
  public static int DIMID = 80;

  public static final boolean NETHER_TYPE = false;

  public static DimensionType dtype;
public static void registerDimension() {
    if (DimensionManager.isDimensionRegistered(DIMID)) {
      DIMID = DimensionManager.getNextFreeDimId();
      System.err.println("Dimension ID for dimension starland is already registered. Falling back to ID: " + DIMID);
    }
    dtype = DimensionType.register("starland", "_starland", DIMID, WorldProviderMod.class, false);
    DimensionManager.registerDimension(DIMID, dtype);
  }

  public static class WorldProviderMod extends WorldProvider {
    public void init() {
      this.biomeProvider = new WorldStarland.BiomeProviderCustom(this.world.getSeed());
      this.nether = false;
      this.hasSkyLight = true;
    }

    public DimensionType getDimensionType() {
      return WorldStarland.dtype;
    }

    @SideOnly(Side.CLIENT)
    public Vec3d getFogColor(float par1, float par2) {
      return new Vec3d(0.753000020980835D, 0.847000002861023D, 1.0D);
    }

    public IChunkGenerator createChunkGenerator() {
      return new WorldStarland.ChunkProviderModded(this.world, this.world.getSeed() - WorldStarland.DIMID);
    }

    public boolean isSurfaceWorld() {
      return true;
    }

    public boolean canRespawnHere() {
      return true;
    }

    @SideOnly(Side.CLIENT)
    public boolean doesXZShowFog(int par1, int par2) {
      return false;
    }

    public WorldProvider.WorldSleepResult canSleepAt(EntityPlayer player, BlockPos pos) {
      return WorldProvider.WorldSleepResult.DENY;
    }

    protected void generateLightBrightnessTable() {
      float f = 0.5F;
      for (int i = 0; i <= 15; i++) {
        float f1 = 1.0F - i / 15.0F;
        this.lightBrightnessTable[i] = (1.0F - f1) / (f1 * 3.0F + 1.0F) * (1.0F - f) + f;
      }
    }

    public boolean doesWaterVaporize() {
      return false;
    }
  }

  public static class ChunkProviderModded implements IChunkGenerator {
    private static final IBlockState STONE = BlockPolarisite.block.getDefaultState();

    private static final IBlockState FLUID = Blocks.WATER.getDefaultState();

    private static final IBlockState AIR = Blocks.AIR.getDefaultState();

    private static final IBlockState BEDROCK = Blocks.BEDROCK.getDefaultState();

    private static final int SEA_LEVEL = 63;
    private static final int SNOW_LINE = 103;

    private final Random random;

    private final NoiseGeneratorOctaves perlin1;

    private final NoiseGeneratorOctaves perlin2;

    private final NoiseGeneratorOctaves perlin;

    private final NoiseGeneratorPerlin height;

    private final NoiseGeneratorOctaves depth;

    private final World world;

    private final WorldType terrainType;

    private final MapGenBase caveGenerator;

    private final MapGenBase ravineGenerator;

    private Biome[] surfaceBiomes;
    private Biome[] densityBiomes;

    private double[] heightMap;

    private double[] depthbuff = new double[256];

    private final double[] noiseRegMain = new double[5 * 33 * 5];

    private final double[] limitRegMin = new double[5 * 33 * 5];

    private final double[] limitRegMax = new double[5 * 33 * 5];

    private final double[] depthReg = new double[5 * 5];

    private float[] biomeWeights;

    public ChunkProviderModded(World worldIn, long seed) {
      worldIn.setSeaLevel(SEA_LEVEL);
      this.caveGenerator = (MapGenBase)new MapGenCaves() {
          protected boolean canReplaceBlock(IBlockState a, IBlockState b) {
            if (a.getBlock() == WorldStarland.ChunkProviderModded.STONE.getBlock())
              return true;
            return super.canReplaceBlock(a, b);
          }
        };
      this.ravineGenerator = (MapGenBase)new MapGenRavine() {
          protected void digBlock(ChunkPrimer data, int x, int y, int z, int chunkX, int chunkZ, boolean foundTop) {
            Biome biome = this.world.getBiome(new BlockPos(x + chunkX * 16, 0, z + chunkZ * 16));
            IBlockState state = data.getBlockState(x, y, z);
            if (state.getBlock() == WorldStarland.ChunkProviderModded.STONE.getBlock() || state.getBlock() == biome.topBlock.getBlock() || state
              .getBlock() == biome.fillerBlock.getBlock())
              if (y - 1 < 10) {
                data.setBlockState(x, y, z, FLOWING_LAVA);
              } else {
                data.setBlockState(x, y, z, AIR);
                if (foundTop && data.getBlockState(x, y - 1, z).getBlock() == biome.fillerBlock.getBlock())
                  data.setBlockState(x, y - 1, z, biome.topBlock.getBlock().getDefaultState());
              }
          }
        };
      this.world = worldIn;
      this.terrainType = worldIn.getWorldInfo().getTerrainType();
      this.random = new Random(seed);
      this.perlin1 = new NoiseGeneratorOctaves(this.random, 16);
      this.perlin2 = new NoiseGeneratorOctaves(this.random, 16);
      this.perlin = new NoiseGeneratorOctaves(this.random, 8);
      this.height = new NoiseGeneratorPerlin(this.random, 4);
      this.depth = new NoiseGeneratorOctaves(this.random, 16);
      this.heightMap = new double[825];
      this.biomeWeights = new float[25];
      for (int i = -2; i <= 2; i++) {
        for (int j = -2; j <= 2; j++)
          this.biomeWeights[i + 2 + (j + 2) * 5] = 10.0F / MathHelper.sqrt((i * i + j * j) + 0.2F);
      }
    }

    public Chunk generateChunk(int x, int z) {
      this.random.setSeed(x * 535358712L + z * 347539041L);
      ChunkPrimer chunkprimer = new ChunkPrimer();
      setBlocksInChunk(x, z, chunkprimer);
      this.surfaceBiomes = this.world.getBiomeProvider().getBiomes(this.surfaceBiomes, x * 16, z * 16, 16, 16);
      this.caveGenerator.generate(this.world, x, z, chunkprimer);
      this.ravineGenerator.generate(this.world, x, z, chunkprimer);
      replaceBiomeBlocks(x, z, chunkprimer, this.surfaceBiomes);
      Map<BlockPos, ResourceLocation> tiles = StarlandStructures.generateTerrain(
          this.world, x, z, chunkprimer, this::sampleCenterSurface);
      Chunk chunk = new Chunk(this.world, chunkprimer, x, z);
      StarlandStructures.configureTiles(chunk, tiles);
      byte[] abyte = chunk.getBiomeArray();
      for (int i = 0; i < abyte.length; i++)
        abyte[i] = (byte)Biome.getIdForBiome(surfaceBiomes[i]);
      chunk.generateSkylightMap();
      return chunk;
    }

    private final Cache<Long, Integer> structureHeights = CacheBuilder.newBuilder().maximumSize(256).build();

    int sampleCenterSurface(int chunkX, int chunkZ) {
      long key = ChunkPos.asLong(chunkX, chunkZ);
      Integer cached = this.structureHeights.getIfPresent(key);
      if (cached != null) {
        return cached;
      }
      // The structure anchor (8, 8) lies exactly on a 4-block density-grid node.
      generateHeightmap(chunkX * 4 + 2, chunkZ * 4 + 2, 1);
      int height = SEA_LEVEL - 1;
      for (int cell = 31; cell >= 0; cell--) {
        double density = heightMap[cell];
        double step = (heightMap[cell + 1] - density) / 8.0D;
        int top = -1;
        for (int dy = 0; dy < 8; dy++, density += step) {
          if (density > 0.0D) top = cell * 8 + dy;
        }
        if (top >= height) {
          height = top;
          break;
        }
        if (cell * 8 <= height) break;
      }
      this.structureHeights.put(key, height);
      return height;
    }

    public void populate(int x, int z) {
      boolean wasFallingInstantly = BlockFalling.fallInstantly;
      BlockFalling.fallInstantly = true;
      try {
        int blockX = x * 16;
        int blockZ = z * 16;
        BlockPos origin = new BlockPos(blockX, 0, blockZ);
        Biome biome = this.world.getBiome(origin.add(16, 0, 16));
        Random populateRandom = new Random(this.world.getSeed());
        long chunkSaltX = populateRandom.nextLong() / 2L * 2L + 1L;
        long chunkSaltZ = populateRandom.nextLong() / 2L * 2L + 1L;
        populateRandom.setSeed((x * chunkSaltX + z * chunkSaltZ) ^ this.world.getSeed());
        ForgeEventFactory.onChunkPopulate(true, this, this.world, populateRandom, x, z, false);
        MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Pre(this.world, populateRandom, origin));
        biome.decorate(this.world, populateRandom, origin);
        MinecraftForge.EVENT_BUS.post(new DecorateBiomeEvent.Post(this.world, populateRandom, origin));
        if (TerrainGen.populate(this, this.world, populateRandom, x, z, false,
            PopulateChunkEvent.Populate.EventType.ANIMALS)) {
          WorldEntitySpawner.performWorldGenSpawning(this.world, biome, blockX + 8, blockZ + 8, 16, 16, populateRandom);
        }
        ForgeEventFactory.onChunkPopulate(false, this, this.world, populateRandom, x, z, false);
      } finally {
        BlockFalling.fallInstantly = wasFallingInstantly;
      }
    }

    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType creatureType, BlockPos pos) {
      return this.world.getBiome(pos).getSpawnableList(creatureType);
    }

    public void recreateStructures(Chunk chunkIn, int x, int z) {}

    public boolean isInsideStructure(World worldIn, String structureName, BlockPos pos) {
      return false;
    }

    public BlockPos getNearestStructurePos(World worldIn, String structureName, BlockPos position, boolean findUnexplored) {
      return null;
    }

    public boolean generateStructures(Chunk chunkIn, int x, int z) {
      return false;
    }

    public void setBlocksInChunk(int x, int z, ChunkPrimer primer) {
      generateHeightmap(x * 4, z * 4, 5);
      for (int i = 0; i < 4; i++) {
        int j = i * 5;
        int k = (i + 1) * 5;
        for (int l = 0; l < 4; l++) {
          int i1 = (j + l) * 33;
          int j1 = (j + l + 1) * 33;
          int k1 = (k + l) * 33;
          int l1 = (k + l + 1) * 33;
          for (int i2 = 0; i2 < 32; i2++) {
            double d0 = 0.125D;
            double d1 = this.heightMap[i1 + i2];
            double d2 = this.heightMap[j1 + i2];
            double d3 = this.heightMap[k1 + i2];
            double d4 = this.heightMap[l1 + i2];
            double d5 = (this.heightMap[i1 + i2 + 1] - d1) * 0.125D;
            double d6 = (this.heightMap[j1 + i2 + 1] - d2) * 0.125D;
            double d7 = (this.heightMap[k1 + i2 + 1] - d3) * 0.125D;
            double d8 = (this.heightMap[l1 + i2 + 1] - d4) * 0.125D;
            for (int j2 = 0; j2 < 8; j2++) {
              double d9 = 0.25D;
              double d10 = d1;
              double d11 = d2;
              double d12 = (d3 - d1) * 0.25D;
              double d13 = (d4 - d2) * 0.25D;
              for (int k2 = 0; k2 < 4; k2++) {
                double d14 = 0.25D;
                double d16 = (d11 - d10) * 0.25D;
                double lvt_45_1_ = d10 - d16;
                for (int l2 = 0; l2 < 4; l2++) {
                  if ((lvt_45_1_ += d16) > 0.0D) {
                    primer.setBlockState(i * 4 + k2, i2 * 8 + j2, l * 4 + l2, STONE);
                  } else if (i2 * 8 + j2 < SEA_LEVEL) {
                    primer.setBlockState(i * 4 + k2, i2 * 8 + j2, l * 4 + l2, FLUID);
                  }
                }
                d10 += d12;
                d11 += d13;
              }
              d1 += d5;
              d2 += d6;
              d3 += d7;
              d4 += d8;
            }
          }
        }
      }
    }

    private void generateHeightmap(int gridX, int gridZ, int width) {
      int biomeWidth = width + 5;
      densityBiomes = world.getBiomeProvider().getBiomesForGeneration(densityBiomes,
          gridX - 2, gridZ - 2, biomeWidth, biomeWidth);
      this.depth.generateNoiseOctaves(this.depthReg, gridX, gridZ, width, width, 200.0D, 200.0D, 0.5D);
      float f = 684.412F;
      float f1 = 684.412F;
      this.perlin.generateNoiseOctaves(this.noiseRegMain, gridX, 0, gridZ, width, 33, width, (f / 80.0F), (f1 / 160.0F), (f / 80.0F));
      this.perlin1.generateNoiseOctaves(this.limitRegMin, gridX, 0, gridZ, width, 33, width, f, f1, f);
      this.perlin2.generateNoiseOctaves(this.limitRegMax, gridX, 0, gridZ, width, 33, width, f, f1, f);
      int i = 0;
      int j = 0;
      for (int k = 0; k < width; k++) {
        for (int l = 0; l < width; l++) {
          float f2 = 0.0F;
          float f3 = 0.0F;
          float f4 = 0.0F;
          int i1 = 2;
          Biome biome = densityBiomes[k + 2 + (l + 2) * biomeWidth];
          for (int j1 = -2; j1 <= 2; j1++) {
            for (int k1 = -2; k1 <= 2; k1++) {
              Biome biome1 = densityBiomes[k + j1 + 2 + (l + k1 + 2) * biomeWidth];
              float f5 = 0.0F + biome1.getBaseHeight() * 1.0F;
              float f6 = 0.0F + biome1.getHeightVariation() * 1.0F;
              if (this.terrainType == WorldType.AMPLIFIED && f5 > 0.0F) {
                f5 = 1.0F + f5 * 2.0F;
                f6 = 1.0F + f6 * 4.0F;
              }
              float f7 = this.biomeWeights[j1 + 2 + (k1 + 2) * 5] / (f5 + 2.0F);
              if (biome1.getBaseHeight() > biome.getBaseHeight())
                f7 /= 2.0F;
              f2 += f6 * f7;
              f3 += f5 * f7;
              f4 += f7;
            }
          }
          f2 /= f4;
          f3 /= f4;
          f2 = f2 * 0.9F + 0.1F;
          f3 = (f3 * 4.0F - 1.0F) / 8.0F;
          double d7 = this.depthReg[j] / 8000.0D;
          if (d7 < 0.0D)
            d7 = -d7 * 0.3D;
          d7 = d7 * 3.0D - 2.0D;
          if (d7 < 0.0D) {
            d7 /= 2.0D;
            if (d7 < -1.0D)
              d7 = -1.0D;
            d7 /= 1.4D;
            d7 /= 2.0D;
          } else {
            if (d7 > 1.0D)
              d7 = 1.0D;
            d7 /= 8.0D;
          }
          j++;
          double d8 = f3;
          double d9 = f2;
          d8 += d7 * 0.2D;
          d8 = d8 * 8.5D / 8.0D;
          double d0 = 8.5D + d8 * 4.0D;
          for (int l1 = 0; l1 < 33; l1++) {
            double d1 = (l1 - d0) * 12.0D * 128.0D / 256.0D / d9;
            if (d1 < 0.0D)
              d1 *= 4.0D;
            double d2 = this.limitRegMin[i] / 512.0D;
            double d3 = this.limitRegMax[i] / 512.0D;
            double d4 = (this.noiseRegMain[i] / 10.0D + 1.0D) / 2.0D;
            double d5 = MathHelper.clampedLerp(d2, d3, d4) - d1;
            if (l1 > 29) {
              double d6 = ((l1 - 29) / 3.0F);
              d5 = d5 * (1.0D - d6) + -10.0D * d6;
            }
            this.heightMap[i] = d5;
            i++;
          }
        }
      }
    }

    private void replaceBiomeBlocks(int x, int z, ChunkPrimer primer, Biome[] biomesIn) {
      this.depthbuff = this.height.getRegion(this.depthbuff, (x * 16), (z * 16), 16, 16, 0.0625D, 0.0625D, 1.0D);
      for (int localZ = 0; localZ < 16; localZ++) {
        for (int localX = 0; localX < 16; localX++) {
          int column = localX + localZ * 16;
          generateBiomeTerrain(primer, localX, localZ, this.depthbuff[column], biomesIn[column]);
        }
      }
    }

    private void generateBiomeTerrain(ChunkPrimer primer, int x, int z, double noise, Biome biome) {
      int fillerDepth = MathHelper.clamp((int) (noise / 3.0D + 3.0D + this.random.nextDouble() * 0.25D), 2, 6);
      for (int y = 0; y < 5; y++) {
        if (y <= this.random.nextInt(5)) {
          primer.setBlockState(x, y, z, BEDROCK);
        }
      }

      for (int y = 254; y >= 5; y--) {
        if (primer.getBlockState(x, y, z) != STONE) {
          continue;
        }
        primer.setBlockState(x, y, z, biome.topBlock);
        for (int down = 1; down <= fillerDepth && y - down >= 5; down++) {
          if (primer.getBlockState(x, y - down, z) != STONE) {
            break;
          }
          primer.setBlockState(x, y - down, z, biome.fillerBlock);
        }
        if (biome == StarlandBiomes.MOONLIGHT_CLIFFS && y >= SNOW_LINE + noise
            && primer.getBlockState(x, y + 1, z) == AIR) {
          int layers = MathHelper.clamp((y - SNOW_LINE) / 9 + 1, 1, 4);
          primer.setBlockState(x, y + 1, z, Blocks.SNOW_LAYER.getDefaultState().withProperty(BlockSnow.LAYERS, layers));
        }
        break;
      }
    }
  }

  public static class GenLayerBiomesCustom extends GenLayer {
    public GenLayerBiomesCustom(long seed) {
      super(seed);
    }

    public int[] getInts(int x, int z, int width, int depth) {
      int[] dest = IntCache.getIntCache(width * depth);
      for (int dz = 0; dz < depth; dz++) {
        for (int dx = 0; dx < width; dx++) {
          initChunkSeed((dx + x), (dz + z));
          int choice = nextInt(167);
          Biome biome;
          if (choice < 55) {
            biome = StarlandBiomes.STARLIT_WOODLAND;
          } else if (choice < 110) {
            biome = StarlandBiomes.MOONLIGHT_MOUNTAINS;
          } else if (choice < 135) {
            biome = StarlandBiomes.CRYSTAL_MOON_DESERT;
          } else {
            biome = StarlandBiomes.MIDNIGHT_RAINFOREST;
          }
          dest[dx + dz * width] = Biome.getIdForBiome(biome);
        }
      }
      return dest;
    }
  }

  private static class GenLayerStarlandVariants extends GenLayer {
    GenLayerStarlandVariants(long seed, GenLayer parent) {
      super(seed);
      this.parent = parent;
    }

    @Override
    public int[] getInts(int x, int z, int width, int depth) {
      int[] biomeIds = this.parent.getInts(x, z, width, depth);
      int[] variants = IntCache.getIntCache(width * depth);
      for (int dz = 0; dz < depth; dz++) {
        for (int dx = 0; dx < width; dx++) {
          int index = dx + dz * width;
          Biome biome = Biome.getBiome(biomeIds[index]);
          initChunkSeed(x + dx, z + dz);
          if (biome == StarlandBiomes.STARLIT_WOODLAND && nextInt(11) == 0) {
            biome = StarlandBiomes.STAR_CLUSTER_WOODLAND;
          } else if (biome == StarlandBiomes.MOONLIGHT_MOUNTAINS) {
            int variant = nextInt(11);
            if (variant == 0) {
              biome = StarlandBiomes.MOONLIGHT_CLIFFS;
            } else if (variant == 1) {
              biome = StarlandBiomes.LUSH_MOONLIGHT_MOUNTAINS;
            }
          } else if (biome == StarlandBiomes.CRYSTAL_MOON_DESERT && nextInt(5) == 0) {
            biome = StarlandBiomes.FLOATING_ISLAND_DESERT;
          } else if (biome == StarlandBiomes.MIDNIGHT_RAINFOREST && nextInt(16) == 0) {
            biome = StarlandBiomes.PALE_RAINFOREST;
          }
          variants[index] = biome == null ? biomeIds[index] : Biome.getIdForBiome(biome);
        }
      }
      return variants;
    }
  }

  public static class BiomeProviderCustom extends BiomeProvider {
    private GenLayer genBiomes;

    private GenLayer biomeIndexLayer;

    private BiomeCache biomeCache;

    public BiomeProviderCustom() {
      this(0L);
    }

    public BiomeProviderCustom(long seed) {
      this.biomeCache = new BiomeCache(this);
      GenLayer[] agenlayer = makeTheWorld(seed);
      this.genBiomes = agenlayer[0];
      this.biomeIndexLayer = agenlayer[1];
    }

    private GenLayer[] makeTheWorld(long seed) {
      GenLayer biomes = new WorldStarland.GenLayerBiomesCustom(1L);
      biomes = GenLayerZoom.magnify(1000L, biomes, 2);
      biomes = new GenLayerStarlandVariants(4124L, biomes);
      biomes = GenLayerZoom.magnify(1002L, biomes, 4);
      GenLayer blockBiomes = new GenLayerVoronoiZoom(10L, biomes);
      blockBiomes.initWorldGenSeed(seed);
      return new GenLayer[] { biomes, blockBiomes };
    }

    public BiomeProviderCustom(World world) {
      this(world.getSeed());
    }

    public void cleanupCache() {
      this.biomeCache.cleanupCache();
    }

    public Biome getBiome(BlockPos pos) {
      return getBiome(pos, null);
    }

    public Biome getBiome(BlockPos pos, Biome defaultBiome) {
      return this.biomeCache.getBiome(pos.getX(), pos.getZ(), defaultBiome);
    }

    public Biome[] getBiomes(Biome[] oldBiomeList, int x, int z, int width, int depth) {
      return getBiomes(oldBiomeList, x, z, width, depth, true);
    }

    public Biome[] getBiomesForGeneration(Biome[] biomes, int x, int z, int width, int height) {
      IntCache.resetIntCache();
      if (biomes == null || biomes.length < width * height)
        biomes = new Biome[width * height];
      int[] aint = this.genBiomes.getInts(x, z, width, height);
      try {
        for (int i = 0; i < width * height; i++)
          biomes[i] = Biome.getBiome(aint[i], Biomes.DEFAULT);
        return biomes;
      } catch (Throwable throwable) {
        CrashReport crashreport = CrashReport.makeCrashReport(throwable, "Invalid Biome id");
        CrashReportCategory crashreportcategory = crashreport.makeCategory("RawBiomeBlock");
        crashreportcategory.addCrashSection("biomes[] size", Integer.valueOf(biomes.length));
        crashreportcategory.addCrashSection("x", Integer.valueOf(x));
        crashreportcategory.addCrashSection("z", Integer.valueOf(z));
        crashreportcategory.addCrashSection("w", Integer.valueOf(width));
        crashreportcategory.addCrashSection("h", Integer.valueOf(height));
        throw new ReportedException(crashreport);
      }
    }

    public Biome[] getBiomes(@Nullable Biome[] listToReuse, int x, int z, int width, int length, boolean cacheFlag) {
      IntCache.resetIntCache();
      if (listToReuse == null || listToReuse.length < width * length)
        listToReuse = new Biome[width * length];
      if (cacheFlag && width == 16 && length == 16 && (x & 0xF) == 0 && (z & 0xF) == 0) {
        Biome[] abiome = this.biomeCache.getCachedBiomes(x, z);
        System.arraycopy(abiome, 0, listToReuse, 0, width * length);
        return listToReuse;
      }
      int[] aint = this.biomeIndexLayer.getInts(x, z, width, length);
      for (int i = 0; i < width * length; i++)
        listToReuse[i] = Biome.getBiome(aint[i], Biomes.DEFAULT);
      return listToReuse;
    }

    public boolean areBiomesViable(int x, int z, int radius, List<Biome> allowed) {
      IntCache.resetIntCache();
      int i = x - radius >> 2;
      int j = z - radius >> 2;
      int k = x + radius >> 2;
      int l = z + radius >> 2;
      int i1 = k - i + 1;
      int j1 = l - j + 1;
      int[] aint = this.genBiomes.getInts(i, j, i1, j1);
      try {
        for (int k1 = 0; k1 < i1 * j1; k1++) {
          Biome biome = Biome.getBiome(aint[k1]);
          if (!allowed.contains(biome))
            return false;
        }
        return true;
      } catch (Throwable throwable) {
        CrashReport crashreport = CrashReport.makeCrashReport(throwable, "Invalid Biome id");
        CrashReportCategory crashreportcategory = crashreport.makeCategory("Layer");
        crashreportcategory.addCrashSection("Layer", this.genBiomes.toString());
        crashreportcategory.addCrashSection("x", Integer.valueOf(x));
        crashreportcategory.addCrashSection("z", Integer.valueOf(z));
        crashreportcategory.addCrashSection("radius", Integer.valueOf(radius));
        crashreportcategory.addCrashSection("allowed", allowed);
        throw new ReportedException(crashreport);
      }
    }

    @Nullable
    public BlockPos findBiomePosition(int x, int z, int range, List<Biome> biomes, Random random) {
      IntCache.resetIntCache();
      int i = x - range >> 2;
      int j = z - range >> 2;
      int k = x + range >> 2;
      int l = z + range >> 2;
      int i1 = k - i + 1;
      int j1 = l - j + 1;
      int[] aint = this.genBiomes.getInts(i, j, i1, j1);
      BlockPos blockpos = null;
      int k1 = 0;
      for (int l1 = 0; l1 < i1 * j1; l1++) {
        int i2 = i + l1 % i1 << 2;
        int j2 = j + l1 / i1 << 2;
        Biome biome = Biome.getBiome(aint[l1]);
          if (biomes.contains(biome)) {
            if (random.nextInt(++k1) == 0) {
              blockpos = new BlockPos(i2, 0, j2);
            }
        }
      }
      return blockpos;
    }
  }
}

