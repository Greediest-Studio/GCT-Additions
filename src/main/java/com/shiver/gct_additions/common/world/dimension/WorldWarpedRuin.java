package com.shiver.gct_additions.common.world.dimension;

import com.shiver.gct_additions.common.util.PlayerDimensionTransferHelper;

import com.google.common.cache.LoadingCache;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import com.shiver.gct_additions.common.blocks.BlockWarprack;
import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.events.TeleporterDirect;
import com.shiver.gct_additions.common.world.biome.WarpedRuinBiomes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockWorldState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeCache;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class WorldWarpedRuin {
  public static int DIMID = 55;

  public static final boolean NETHER_TYPE = false;
  public static final PortalBlock portal = new PortalBlock();

  public static DimensionType dtype;
public static void registerDimension() {
    if (DimensionManager.isDimensionRegistered(DIMID)) {
      DIMID = DimensionManager.getNextFreeDimId();
      System.err.println("Dimension ID for dimension warped_ruin is already registered. Falling back to ID: " + DIMID);
    }
    dtype = DimensionType.register("warped_ruin", "_warped_ruin", DIMID, WorldProviderMod.class, false);
    DimensionManager.registerDimension(DIMID, dtype);
  }


  public static class WorldProviderMod extends WorldProvider {
    public void init() {
      this.biomeProvider = new WorldWarpedRuin.BiomeProviderCustom(this.world.getSeed());
      this.nether = false;
    }

    public void calculateInitialWeather() {}

    public void updateWeather() {}

    public boolean canDoLightning(Chunk chunk) {
      return false;
    }

    public boolean canDoRainSnowIce(Chunk chunk) {
      return false;
    }

    public DimensionType getDimensionType() {
      return WorldWarpedRuin.dtype;
    }

    @SideOnly(Side.CLIENT)
    public Vec3d getFogColor(float par1, float par2) {
      return new Vec3d(0.19D, 0.16D, 0.21D);
    }

    public IChunkGenerator createChunkGenerator() {
      return new WarpedRuinChunkGenerator(world, world.getSeed() - DIMID);
    }

    public boolean isSurfaceWorld() {
      return false;
    }

    public boolean canRespawnHere() {
      return false;
    }

    @SideOnly(Side.CLIENT)
    public boolean doesXZShowFog(int par1, int par2) {
      return true;
    }

    public WorldProvider.WorldSleepResult canSleepAt(EntityPlayer player, BlockPos pos) {
      return WorldProvider.WorldSleepResult.BED_EXPLODES;
    }

    public boolean doesWaterVaporize() {
      return false;
    }
  }

  public static class TeleporterDimensionMod extends Teleporter {
    private static final int SITE_SEARCH_RADIUS = 16;
    private static final int PORTAL_HEIGHT = 3;
    private final BlockPos entrance;
    private final boolean fromDarker;
    private final EnumFacing entranceFacing;
    private final WarpedRuinPortalLinks links;
    private BlockPos createdPortal;

    TeleporterDimensionMod(WorldServer world, BlockPos entrance, boolean fromDarker, EnumFacing entranceFacing) {
      super(world);
      this.entrance = entrance;
      this.fromDarker = fromDarker;
      this.entranceFacing = entranceFacing;
      this.links = WarpedRuinPortalLinks.get(world);
    }

    @Override
    public void placeInPortal(Entity entity, float yaw) {
      if (!placeInExistingPortal(entity, yaw) && makePortal(entity)) {
        placeInExistingPortal(entity, yaw);
      }
    }

    @Override
    public boolean placeInExistingPortal(Entity entity, float yaw) {
      BlockPos destination = createdPortal != null ? createdPortal : links.find(fromDarker, entrance);
      if (destination == null || world.getBlockState(destination).getBlock() != portal) {
        destination = DimensionPortalHelper.findOrCacheExistingPortal(this, world, destinationCoordinateCache, portal, entity);
        if (destination == null) {
          return false;
        }
        destination = portalAnchor(world, destination);
        BlockPos otherEntrance = links.find(!fromDarker, destination);
        if (otherEntrance != null && !otherEntrance.equals(entrance)) {
          WorldServer sourceWorld = world.getMinecraftServer().getWorld(fromDarker ? WorldDarkerRealm.DIMID : DIMID);
          if (sourceWorld != null && sourceWorld.getBlockState(otherEntrance).getBlock() == portal) {
            return false;
          }
        }
      }

      BlockPattern.PatternHelper pattern = portal.createPatternHelper(world, destination);
      EnumFacing exitFacing = pattern.getForwards();
      BlockPos exit = destination.offset(exitFacing);
      if (!TeleporterDirect.isSafeTeleportPos(world, exit)) {
        exit = destination.offset(exitFacing.getOpposite());
      }
      if (!TeleporterDirect.isSafeTeleportPos(world, exit)) {
        exit = TeleporterDirect.findSafeTeleportPos(world, destination);
      }

      entity.setLocationAndAngles(exit.getX() + 0.5D, exit.getY(), exit.getZ() + 0.5D,
          yaw - entranceFacing.getOpposite().getHorizontalIndex() * 90.0F
              + exitFacing.getHorizontalIndex() * 90.0F, entity.rotationPitch);
      entity.motionX = entity.motionY = entity.motionZ = 0.0D;
      entity.fallDistance = 0.0F;
      links.link(fromDarker, entrance, destination);
      return true;
    }

    @Override
    public boolean makePortal(Entity entity) {
      int minY = fromDarker ? Math.max(2, world.getSeaLevel() + 1) : 2;
      int maxY = world.getActualHeight() - 8;
      BlockPos center = new BlockPos(entity.posX, MathHelper.clamp(MathHelper.floor(entity.posY), minY, maxY), entity.posZ);
      EnumFacing preferredWidth = entranceFacing.rotateY();
      for (int radius = 0; radius <= SITE_SEARCH_RADIUS; radius++) {
        for (int dx = -radius; dx <= radius; dx++) {
          for (int dz = -radius; dz <= radius; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
              continue;
            }
            BlockPos column = center.add(dx, 0, dz);
            if (!world.getWorldBorder().contains(column)) {
              continue;
            }
            for (int distanceY = 0; distanceY <= Math.max(center.getY() - minY, maxY - center.getY()); distanceY++) {
              if (column.getY() + distanceY <= maxY && tryPortalSite(column.up(distanceY), preferredWidth)) {
                return true;
              }
              if (distanceY > 0 && column.getY() - distanceY >= minY && tryPortalSite(column.down(distanceY), preferredWidth)) {
                return true;
              }
            }
          }
        }
      }

      int y = fromDarker ? minY : center.getY();
      if (fromDarker) {
        for (int width = -1; width <= 2; width++) {
          for (int depth = -1; depth <= 1; depth++) {
            BlockPos pos = portalOffset(center, preferredWidth, width, depth, 0);
            y = Math.max(y, world.getHeight(pos.getX(), pos.getZ()) + 1);
          }
        }
      }
      buildPortal(new BlockPos(center.getX(), Math.min(y, maxY), center.getZ()), preferredWidth, true);
      return true;
    }

    private boolean tryPortalSite(BlockPos base, EnumFacing preferredWidth) {
      if (!world.isAirBlock(base) || !world.getBlockState(base.down()).isSideSolid(world, base.down(), EnumFacing.UP)) {
        return false;
      }
      EnumFacing width = preferredWidth;
      if (!hasRoom(base, width)) {
        width = width.rotateY();
        if (!hasRoom(base, width)) {
          return false;
        }
      }
      buildPortal(base, width, false);
      return true;
    }

    private boolean hasRoom(BlockPos base, EnumFacing widthDirection) {
      for (int width = -1; width <= 2; width++) {
        for (int depth = -1; depth <= 1; depth++) {
          BlockPos floor = portalOffset(base, widthDirection, width, depth, -1);
          IBlockState under = world.getBlockState(floor);
          if (!world.getWorldBorder().contains(floor) || !under.isSideSolid(world, floor, EnumFacing.UP)
              || under.getBlock().hasTileEntity(under)) {
            return false;
          }
          for (int height = 0; height <= PORTAL_HEIGHT; height++) {
            if (!world.isAirBlock(floor.up(height + 1))) {
              return false;
            }
          }
        }
      }
      return true;
    }

    private void buildPortal(BlockPos base, EnumFacing widthDirection, boolean platform) {
      IBlockState frame = BlockWarprack.block.getDefaultState();
      IBlockState door = portal.getDefaultState().withProperty(BlockPortal.AXIS, widthDirection.getAxis());
      for (int width = -1; width <= 2; width++) {
        if (platform) {
          for (int depth = -1; depth <= 1; depth++) {
            world.setBlockState(portalOffset(base, widthDirection, width, depth, -1), frame, 2);
            for (int height = 0; height < PORTAL_HEIGHT; height++) {
              world.setBlockState(portalOffset(base, widthDirection, width, depth, height), Blocks.AIR.getDefaultState(), 2);
            }
          }
        }
        for (int height = -1; height <= PORTAL_HEIGHT; height++) {
          boolean edge = width == -1 || width == 2 || height == -1 || height == PORTAL_HEIGHT;
          world.setBlockState(portalOffset(base, widthDirection, width, 0, height), edge ? frame : door, 2);
        }
      }
      createdPortal = portalAnchor(world, base);
    }

    private static BlockPos portalOffset(BlockPos base, EnumFacing width, int x, int z, int y) {
      return base.offset(width, x).offset(width.rotateY(), z).up(y);
    }
  }

  private static BlockPos portalAnchor(World world, BlockPos pos) {
    IBlockState state = world.getBlockState(pos);
    if (state.getBlock() == portal) {
      PortalBlock.Size size = new PortalBlock.Size(world, pos, state.getValue(BlockPortal.AXIS));
      if (size.isValid()) {
        return size.bottomLeft;
      }
    }
    return pos;
  }

  public static class PortalBlock extends BlockPortal {
    public PortalBlock() {
      setHardness(-1.0F);
      setTranslationKey("warped_ruin_portal");
      setRegistryName("warped_ruin_portal");
      setLightLevel(0.0F);
    }

    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

    public void portalSpawn(World worldIn, BlockPos pos) {
      int dimension = worldIn.provider.getDimension();
      if (dimension != WorldDarkerRealm.DIMID && dimension != DIMID) {
        return;
      }
      Size portalsize = new Size(worldIn, pos, EnumFacing.Axis.X);
      if (portalsize.isValid() && portalsize.portalBlockCount == 0) {
        portalsize.placePortalBlocks();
      } else {
        portalsize = new Size(worldIn, pos, EnumFacing.Axis.Z);
        if (portalsize.isValid() && portalsize.portalBlockCount == 0)
          portalsize.placePortalBlocks();
      }
    }

    public BlockPattern.PatternHelper createPatternHelper(World worldIn, BlockPos p_181089_2_) {
      EnumFacing.Axis enumfacing$axis = EnumFacing.Axis.Z;
      Size blockportal$size = new Size(worldIn, p_181089_2_, EnumFacing.Axis.X);
      LoadingCache<BlockPos, BlockWorldState> loadingcache = BlockPattern.createLoadingCache(worldIn, true);
      if (!blockportal$size.isValid()) {
        enumfacing$axis = EnumFacing.Axis.X;
        blockportal$size = new Size(worldIn, p_181089_2_, EnumFacing.Axis.Z);
      }
      if (!blockportal$size.isValid())
        return new BlockPattern.PatternHelper(p_181089_2_, EnumFacing.NORTH, EnumFacing.UP, loadingcache, 1, 1, 1);
      int[] aint = new int[(EnumFacing.AxisDirection.values()).length];
      EnumFacing enumfacing = blockportal$size.rightDir.rotateYCCW();
      BlockPos blockpos = blockportal$size.bottomLeft.up(blockportal$size.getHeight() - 1);
      for (EnumFacing.AxisDirection enumfacing$axisdirection : EnumFacing.AxisDirection.values()) {
        BlockPattern.PatternHelper blockpattern$patternhelper = new BlockPattern.PatternHelper((enumfacing.getAxisDirection() == enumfacing$axisdirection) ? blockpos : blockpos.offset(blockportal$size.rightDir, blockportal$size.getWidth() - 1), EnumFacing.getFacingFromAxis(enumfacing$axisdirection, enumfacing$axis), EnumFacing.UP, loadingcache, blockportal$size.getWidth(), blockportal$size.getHeight(), 1);
        for (int i = 0; i < blockportal$size.getWidth(); i++) {
          for (int j = 0; j < blockportal$size.getHeight(); j++) {
            BlockWorldState blockworldstate = blockpattern$patternhelper.translateOffset(i, j, 1);
            if (blockworldstate.getBlockState() != null && blockworldstate.getBlockState().getMaterial() != Material.AIR)
              aint[enumfacing$axisdirection.ordinal()] = aint[enumfacing$axisdirection.ordinal()] + 1;
          }
        }
      }
      EnumFacing.AxisDirection enumfacing$axisdirection1 = EnumFacing.AxisDirection.POSITIVE;
      for (EnumFacing.AxisDirection enumfacing$axisdirection2 : EnumFacing.AxisDirection.values()) {
        if (aint[enumfacing$axisdirection2.ordinal()] < aint[enumfacing$axisdirection1.ordinal()])
          enumfacing$axisdirection1 = enumfacing$axisdirection2;
      }
      return new BlockPattern.PatternHelper(
          (enumfacing.getAxisDirection() == enumfacing$axisdirection1) ? blockpos : blockpos

          .offset(blockportal$size.rightDir, blockportal$size.getWidth() - 1),
          EnumFacing.getFacingFromAxis(enumfacing$axisdirection1, enumfacing$axis), EnumFacing.UP, loadingcache, blockportal$size
          .getWidth(), blockportal$size.getHeight(), 1);
    }

    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
      EnumFacing.Axis enumfacing$axis = (EnumFacing.Axis)state.getValue((IProperty)AXIS);
      if (enumfacing$axis == EnumFacing.Axis.X) {
        Size blockportal$size = new Size(worldIn, pos, EnumFacing.Axis.X);
        if (!blockportal$size.isValid() || blockportal$size.portalBlockCount < blockportal$size.width * blockportal$size.height)
          worldIn.setBlockState(pos, Blocks.AIR.getDefaultState());
      } else if (enumfacing$axis == EnumFacing.Axis.Z) {
        Size blockportal$size1 = new Size(worldIn, pos, EnumFacing.Axis.Z);
        if (!blockportal$size1.isValid() || blockportal$size1.portalBlockCount < blockportal$size1.width * blockportal$size1.height)
          worldIn.setBlockState(pos, Blocks.AIR.getDefaultState());
      }
    }

    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
      for (int i = 0; i < 4; i++) {
        double px = (pos.getX() + random.nextFloat());
        double py = (pos.getY() + random.nextFloat());
        double pz = (pos.getZ() + random.nextFloat());
        double vx = (random.nextFloat() - 0.5D) / 2.0D;
        double vy = (random.nextFloat() - 0.5D) / 2.0D;
        double vz = (random.nextFloat() - 0.5D) / 2.0D;
        int j = random.nextInt(4) - 1;
        if (world.getBlockState(pos.west()).getBlock() != this && world.getBlockState(pos.east()).getBlock() != this) {
          px = pos.getX() + 0.5D + 0.25D * j;
          vx = (random.nextFloat() * 2.0F * j);
        } else {
          pz = pos.getZ() + 0.5D + 0.25D * j;
          vz = (random.nextFloat() * 2.0F * j);
        }
        world.spawnParticle(EnumParticleTypes.PORTAL, px, py, pz, vx, vy, vz, new int[0]);
      }
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
      if (world.isRemote || !(entity instanceof EntityPlayerMP) || entity.isRiding() || entity.isBeingRidden()) {
        return;
      }
      int dimension = world.provider.getDimension();
      boolean fromDarker = dimension == WorldDarkerRealm.DIMID;
      if (!fromDarker && dimension != DIMID) {
        return;
      }
      EntityPlayerMP player = (EntityPlayerMP) entity;
      if (player.timeUntilPortal > 0) {
        player.timeUntilPortal = player.getPortalCooldown();
        return;
      }
      int destination = fromDarker ? DIMID : WorldDarkerRealm.DIMID;
      if (!DimensionManager.isDimensionRegistered(destination)) {
        return;
      }
      WorldServer targetWorld = player.server.getWorld(destination);
      if (targetWorld == null) {
        return;
      }

      EnumFacing facing = createPatternHelper(world, pos).getForwards();
      player.timeUntilPortal = player.getPortalCooldown();
      PlayerDimensionTransferHelper.transfer(player, destination,
          new TeleporterDimensionMod(targetWorld, portalAnchor(world, pos), fromDarker, facing));
    }

    public static class Size {
      private final World world;

      private final EnumFacing.Axis axis;

      private final EnumFacing rightDir;

      private final EnumFacing leftDir;

      private int portalBlockCount;

      private BlockPos bottomLeft;

      private int height;

      private int width;

      public Size(World worldIn, BlockPos p_i45694_2_, EnumFacing.Axis p_i45694_3_) {
        this.world = worldIn;
        this.axis = p_i45694_3_;
        if (p_i45694_3_ == EnumFacing.Axis.X) {
          this.leftDir = EnumFacing.EAST;
          this.rightDir = EnumFacing.WEST;
        } else {
          this.leftDir = EnumFacing.NORTH;
          this.rightDir = EnumFacing.SOUTH;
        }
        BlockPos blockpos = p_i45694_2_;
        for (; p_i45694_2_.getY() > blockpos.getY() - 21 && p_i45694_2_.getY() > 0 && isEmptyBlock(worldIn.getBlockState(p_i45694_2_.down()).getBlock()); p_i45694_2_ = p_i45694_2_.down());
        int i = getDistanceUntilEdge(p_i45694_2_, this.leftDir) - 1;
        if (i >= 0) {
          this.bottomLeft = p_i45694_2_.offset(this.leftDir, i);
          this.width = getDistanceUntilEdge(this.bottomLeft, this.rightDir);
          if (this.width < 2 || this.width > 21) {
            this.bottomLeft = null;
            this.width = 0;
          }
        }
        if (this.bottomLeft != null)
          this.height = calculatePortalHeight();
      }

      protected int getDistanceUntilEdge(BlockPos p_180120_1_, EnumFacing p_180120_2_) {
        int i;
        for (i = 0; i < 22; i++) {
          BlockPos blockpos = p_180120_1_.offset(p_180120_2_, i);
          if (!isEmptyBlock(this.world.getBlockState(blockpos).getBlock()) || !isFrame(this.world
            .getBlockState(blockpos.down()).getBlock()))
            break;
        }
        Block block = this.world.getBlockState(p_180120_1_.offset(p_180120_2_, i)).getBlock();
        return isFrame(block) ? i : 0;
      }

      public int getHeight() {
        return this.height;
      }

      public int getWidth() {
        return this.width;
      }

      protected int calculatePortalHeight() {
        label38: for (this.height = 0; this.height < 21; this.height++) {
          for (int i = 0; i < this.width; i++) {
            BlockPos blockpos = this.bottomLeft.offset(this.rightDir, i).up(this.height);
            Block block = this.world.getBlockState(blockpos).getBlock();
            if (!isEmptyBlock(block))
              break label38;
            if (block == WorldWarpedRuin.portal)
              this.portalBlockCount++;
            if (i == 0) {
              block = this.world.getBlockState(blockpos.offset(this.leftDir)).getBlock();
              if (!isFrame(block))
                break label38;
            } else if (i == this.width - 1) {
              block = this.world.getBlockState(blockpos.offset(this.rightDir)).getBlock();
              if (!isFrame(block))
                break label38;
            }
          }
        }
        for (int j = 0; j < this.width; j++) {
          if (!isFrame(this.world.getBlockState(this.bottomLeft.offset(this.rightDir, j).up(this.height)).getBlock())) {
            this.height = 0;
            break;
          }
        }
        if (this.height <= 21 && this.height >= 3)
          return this.height;
        this.bottomLeft = null;
        this.width = 0;
        this.height = 0;
        return 0;
      }

      protected boolean isEmptyBlock(Block blockIn) {
        return (blockIn.getDefaultState().getMaterial() == Material.AIR || blockIn == Blocks.FIRE || blockIn == WorldWarpedRuin.portal);
      }

      private static boolean isFrame(Block block) {
        return block == BlockWarprack.block || block == ArcanePlagueBlocks.WARPRACK;
      }

      public boolean isValid() {
        return (this.bottomLeft != null && this.width >= 2 && this.width <= 21 && this.height >= 3 && this.height <= 21);
      }

      public void placePortalBlocks() {
        for (int i = 0; i < this.width; i++) {
          BlockPos blockpos = this.bottomLeft.offset(this.rightDir, i);
          for (int j = 0; j < this.height; j++)
            this.world.setBlockState(blockpos.up(j), WorldWarpedRuin.portal.getDefaultState().withProperty((IProperty)BlockPortal.AXIS, (Comparable)this.axis), 2);
        }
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
          int roll = nextInt(100);
          Biome biome;
          if (roll < 45) {
            biome = WarpedRuinBiomes.WASTELAND;
          } else if (roll < 70) {
            biome = WarpedRuinBiomes.LOWLANDS;
          } else if (roll < 90) {
            biome = WarpedRuinBiomes.RIFT;
          } else {
            biome = WarpedRuinBiomes.INCURSION;
          }
          dest[dx + dz * width] = Biome.getIdForBiome(biome);
        }
      }
      return dest;
    }
  }

  public static class BiomeProviderCustom extends BiomeProvider {
    private GenLayer genBiomes;

    private GenLayer biomeIndexLayer;

    private BiomeCache biomeCache;

    public BiomeProviderCustom() {
      this.biomeCache = new BiomeCache(this);
    }

    public BiomeProviderCustom(long seed) {
      this.biomeCache = new BiomeCache(this);
      GenLayer[] agenlayer = makeTheWorld(seed);
      this.genBiomes = agenlayer[0];
      this.biomeIndexLayer = agenlayer[1];
    }

    private GenLayer[] makeTheWorld(long seed) {
      GenLayer biomes = new WorldWarpedRuin.GenLayerBiomesCustom(1L);
      GenLayer genLayerZoom = GenLayerZoom.magnify(1000L, biomes, 4);
      GenLayerVoronoiZoom genLayerVoronoiZoom = new GenLayerVoronoiZoom(10L, genLayerZoom);
      genLayerZoom.initWorldGenSeed(seed);
      genLayerVoronoiZoom.initWorldGenSeed(seed);
      return new GenLayer[] { genLayerZoom, genLayerVoronoiZoom };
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
        if (biomes.contains(biome) && (blockpos == null || random.nextInt(k1 + 1) == 0)) {
          blockpos = new BlockPos(i2, 0, j2);
          k1++;
        }
      }
      return blockpos;
    }
  }
}

