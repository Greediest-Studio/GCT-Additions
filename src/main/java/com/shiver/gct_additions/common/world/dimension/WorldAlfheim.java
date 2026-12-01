package com.shiver.gct_additions.common.world.dimension;

import com.google.common.cache.LoadingCache;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import com.shiver.gct_additions.common.blocks.BlockAlfSand;
import com.shiver.gct_additions.common.blocks.BlockAlfStone;
import com.shiver.gct_additions.common.blocks.BlockOrichalcosDreamwood;
import com.shiver.gct_additions.common.blocks.BlockReversedAlfStone;
import com.shiver.gct_additions.common.events.TeleporterDirect;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimDesert;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimDesertHill;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimDesertRichland;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimForest;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimPlain;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimPlainHill;
import com.shiver.gct_additions.common.world.biome.BiomeAlfheimVariants;
import com.shiver.gct_additions.common.world.biome.BiomeReversedForest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockWorldState;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.state.pattern.BlockPattern;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ReportedException;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.DimensionType;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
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
import net.minecraft.world.gen.NoiseGeneratorSimplex;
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
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class WorldAlfheim {
  public static int DIMID = 42;

  public static final boolean NETHER_TYPE = false;
  public static final PortalBlock portal = new PortalBlock();

  public static DimensionType dtype;
public static void registerDimension() {
    if (DimensionManager.isDimensionRegistered(DIMID)) {
      DIMID = DimensionManager.getNextFreeDimId();
      System.err.println("Dimension ID for dimension alfheim is already registered. Falling back to ID: " + DIMID);
    }
    dtype = DimensionType.register("alfheim", "_alfheim", DIMID, WorldProviderMod.class, false);
    DimensionManager.registerDimension(DIMID, dtype);
  }
public static class WorldProviderMod extends WorldProvider {
    public void init() {
      this.biomeProvider = new WorldAlfheim.BiomeProviderCustom(this.world.getSeed());
      this.nether = false;
      this.hasSkyLight = true;
    }

    public DimensionType getDimensionType() {
      return WorldAlfheim.dtype;
    }

    @SideOnly(Side.CLIENT)
    public Vec3d getFogColor(float par1, float par2) {
      return new Vec3d(1.0D, 0.8D, 1.0D);
    }

    public IChunkGenerator createChunkGenerator() {
      return new WorldAlfheim.ChunkProviderModded(this.world, this.world.getSeed() - WorldAlfheim.DIMID);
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
      return WorldProvider.WorldSleepResult.ALLOW;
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

  public static class TeleporterDimensionMod extends Teleporter {
    private Vec3d lastPortalVec;

    private static final java.util.Map<WorldServer, TeleporterDimensionMod> TELEPORTER_CACHE =
        DimensionPortalHelper.createTeleporterCache();

    private EnumFacing teleportDirection;

    public TeleporterDimensionMod(WorldServer worldServer, Vec3d lastPortalVec, EnumFacing teleportDirection) {
      super(worldServer);
      this.lastPortalVec = lastPortalVec;
      this.teleportDirection = teleportDirection;
    }

    public static TeleporterDimensionMod getForWorld(WorldServer worldServer, Vec3d lastPortalVec, EnumFacing teleportDirection) {
      TeleporterDimensionMod teleporter = DimensionPortalHelper.getOrCreateTeleporter(
          TELEPORTER_CACHE, worldServer, ws -> new TeleporterDimensionMod(ws, lastPortalVec, teleportDirection));
      teleporter.lastPortalVec = lastPortalVec;
      teleporter.teleportDirection = teleportDirection;
      return teleporter;
    }

    public boolean makePortal(Entity entityIn) {
      int i = 16;
      double d0 = -1.0D;
      int j = MathHelper.floor(entityIn.posX);
      int k = MathHelper.floor(entityIn.posY);
      int l = MathHelper.floor(entityIn.posZ);
      int i1 = j;
      int j1 = k;
      int k1 = l;
      int l1 = 0;
      int i2 = this.random.nextInt(4);
      BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();
      for (int j2 = j - 16; j2 <= j + 16; j2++) {
        double d1 = j2 + 0.5D - entityIn.posX;
        for (int l2 = l - 16; l2 <= l + 16; l2++) {
          double d2 = l2 + 0.5D - entityIn.posZ;
          int j3;
          label173: for (j3 = this.world.getActualHeight() - 1; j3 >= 0; j3--) {
            if (this.world.isAirBlock((BlockPos)blockpos$mutableblockpos.setPos(j2, j3, l2))) {
              while (j3 > 0 && this.world.isAirBlock((BlockPos)blockpos$mutableblockpos.setPos(j2, j3 - 1, l2)))
                j3--;
              for (int k3 = i2; k3 < i2 + 4; k3++) {
                int l3 = k3 % 2;
                int i4 = 1 - l3;
                if (k3 % 4 >= 2) {
                  l3 = -l3;
                  i4 = -i4;
                }
                for (int j4 = 0; j4 < 3; j4++) {
                  for (int k4 = 0; k4 < 4; k4++) {
                    for (int l4 = -1; l4 < 4; ) {
                      int i5 = j2 + (k4 - 1) * l3 + j4 * i4;
                      int j5 = j3 + l4;
                      int k5 = l2 + (k4 - 1) * i4 - j4 * l3;
                      blockpos$mutableblockpos.setPos(i5, j5, k5);
                      if ((l4 < 0 && !this.world.getBlockState((BlockPos)blockpos$mutableblockpos).getMaterial().isSolid())
                          || (l4 >= 0 && !this.world.isAirBlock((BlockPos)blockpos$mutableblockpos))) {
                        continue label173;
                      }
                      l4++;
                    }
                  }
                }
                double d5 = j3 + 0.5D - entityIn.posY;
                double d7 = d1 * d1 + d5 * d5 + d2 * d2;
                if (d0 < 0.0D || d7 < d0) {
                  d0 = d7;
                  i1 = j2;
                  j1 = j3;
                  k1 = l2;
                  l1 = k3 % 4;
                }
              }
            }
          }
        }
      }
      if (d0 < 0.0D)
        for (int l5 = j - 16; l5 <= j + 16; l5++) {
          double d3 = l5 + 0.5D - entityIn.posX;
          for (int j6 = l - 16; j6 <= l + 16; j6++) {
            double d4 = j6 + 0.5D - entityIn.posZ;
            int i7;
            label170: for (i7 = this.world.getActualHeight() - 1; i7 >= 0; i7--) {
              if (this.world.isAirBlock((BlockPos)blockpos$mutableblockpos.setPos(l5, i7, j6))) {
                while (i7 > 0 && this.world.isAirBlock((BlockPos)blockpos$mutableblockpos.setPos(l5, i7 - 1, j6)))
                  i7--;
                for (int k7 = i2; k7 < i2 + 2; k7++) {
                  int j8 = k7 % 2;
                  int j9 = 1 - j8;
                  for (int j10 = 0; j10 < 4; j10++) {
                    for (int j11 = -1; j11 < 4; ) {
                      int j12 = l5 + (j10 - 1) * j8;
                      int i13 = i7 + j11;
                      int j13 = j6 + (j10 - 1) * j9;
                      blockpos$mutableblockpos.setPos(j12, i13, j13);
                      if ((j11 < 0 && !this.world.getBlockState((BlockPos)blockpos$mutableblockpos).getMaterial().isSolid())
                          || (j11 >= 0 && !this.world.isAirBlock((BlockPos)blockpos$mutableblockpos))) {
                        continue label170;
                      }
                      j11++;
                    }
                  }
                  double d6 = i7 + 0.5D - entityIn.posY;
                  double d8 = d3 * d3 + d6 * d6 + d4 * d4;
                  if (d0 < 0.0D || d8 < d0) {
                    d0 = d8;
                    i1 = l5;
                    j1 = i7;
                    k1 = j6;
                    l1 = k7 % 2;
                  }
                }
              }
            }
          }
        }
      int i6 = i1;
      int k2 = j1;
      int k6 = k1;
      int l6 = l1 % 2;
      int i3 = 1 - l6;
      if (l1 % 4 >= 2) {
        l6 = -l6;
        i3 = -i3;
      }
      if (d0 < 0.0D) {
        j1 = MathHelper.clamp(j1, 70, this.world.getActualHeight() - 10);
        k2 = j1;
        for (int j7 = -1; j7 <= 1; j7++) {
          for (int l7 = 1; l7 < 3; l7++) {
            for (int k8 = -1; k8 < 3; k8++) {
              int k9 = i6 + (l7 - 1) * l6 + j7 * i3;
              int k10 = k2 + k8;
              int k11 = k6 + (l7 - 1) * i3 - j7 * l6;
              boolean flag = (k8 < 0);
              this.world.setBlockState(new BlockPos(k9, k10, k11), flag ? BlockOrichalcosDreamwood.block

                  .getDefaultState().getBlock().getDefaultState() : Blocks.AIR
                  .getDefaultState());
            }
          }
        }
      }
      IBlockState iblockstate = WorldAlfheim.portal.getDefaultState().withProperty((IProperty)BlockPortal.AXIS, (l6 == 0) ? (Comparable)EnumFacing.Axis.Z : (Comparable)EnumFacing.Axis.X);
      for (int i8 = 0; i8 < 4; i8++) {
        for (int l8 = 0; l8 < 4; l8++) {
          for (int l9 = -1; l9 < 4; l9++) {
            int l10 = i6 + (l8 - 1) * l6;
            int l11 = k2 + l9;
            int k12 = k6 + (l8 - 1) * i3;
            boolean flag1 = (l8 == 0 || l8 == 3 || l9 == -1 || l9 == 3);
            this.world.setBlockState(new BlockPos(l10, l11, k12), flag1 ? BlockOrichalcosDreamwood.block
                .getDefaultState().getBlock().getDefaultState() : iblockstate, 2);
          }
        }
        for (int i9 = 0; i9 < 4; i9++) {
          for (int i10 = -1; i10 < 4; i10++) {
            int i11 = i6 + (i9 - 1) * l6;
            int i12 = k2 + i10;
            int l12 = k6 + (i9 - 1) * i3;
            BlockPos blockpos = new BlockPos(i11, i12, l12);
            this.world.notifyNeighborsOfStateChange(blockpos, this.world.getBlockState(blockpos).getBlock(), false);
          }
        }
      }
      this.destinationCoordinateCache.put(
          ChunkPos.asLong(j, l),
          new Teleporter.PortalPosition(new BlockPos(i6, k2, k6), this.world.getTotalWorldTime()));
      return true;
    }

    public void placeInPortal(Entity entityIn, float rotationYaw) {
      if (this.world.provider.getDimensionType().getId() != 1) {
        if (!placeInExistingPortal(entityIn, rotationYaw)) {
          makePortal(entityIn);
          placeInExistingPortal(entityIn, rotationYaw);
        }
      } else {
        int i = MathHelper.floor(entityIn.posX);
        int j = MathHelper.floor(entityIn.posY) - 1;
        int k = MathHelper.floor(entityIn.posZ);
        int l = 1;
        int i1 = 0;
        for (int j1 = -2; j1 <= 2; j1++) {
          for (int k1 = -2; k1 <= 2; k1++) {
            for (int l1 = -1; l1 < 3; l1++) {
              int i2 = i + k1 * 1 + j1 * 0;
              int j2 = j + l1;
              int k2 = k + k1 * 0 - j1 * 1;
              boolean flag = (l1 < 0);
              this.world.setBlockState(new BlockPos(i2, j2, k2), flag ? BlockOrichalcosDreamwood.block

                  .getDefaultState().getBlock().getDefaultState() : Blocks.AIR
                  .getDefaultState());
            }
          }
        }
        entityIn.setLocationAndAngles(i, j, k, entityIn.rotationYaw, 0.0F);
        entityIn.motionX = 0.0D;
        entityIn.motionY = 0.0D;
        entityIn.motionZ = 0.0D;
      }
    }

    public boolean placeInExistingPortal(Entity entityIn, float rotationYaw) {
      BlockPos blockpos = DimensionPortalHelper.findOrCacheExistingPortal(
          this, this.world, this.destinationCoordinateCache, WorldAlfheim.portal, entityIn);
      if (blockpos != null) {
        double d5 = blockpos.getX() + 0.5D;
        double d7 = blockpos.getZ() + 0.5D;
        BlockPattern.PatternHelper blockpattern$patternhelper = WorldAlfheim.portal.createPatternHelper((World)this.world, blockpos);
        boolean flag1 = (blockpattern$patternhelper.getForwards().rotateY().getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE);
        double d2 = (blockpattern$patternhelper.getForwards().getAxis() == EnumFacing.Axis.X) ? blockpattern$patternhelper.getFrontTopLeft().getZ() : blockpattern$patternhelper.getFrontTopLeft().getX();
        double d6 = (blockpattern$patternhelper.getFrontTopLeft().getY() + 1) - this.lastPortalVec.y * blockpattern$patternhelper.getHeight();
        if (flag1)
          d2++;
        if (blockpattern$patternhelper.getForwards().getAxis() == EnumFacing.Axis.X) {
          d7 = d2 + (1.0D - this.lastPortalVec.x) * blockpattern$patternhelper.getWidth() * blockpattern$patternhelper.getForwards().rotateY().getAxisDirection().getOffset();
        } else {
          d5 = d2 + (1.0D - this.lastPortalVec.x) * blockpattern$patternhelper.getWidth() * blockpattern$patternhelper.getForwards().rotateY().getAxisDirection().getOffset();
        }
        float f = 0.0F;
        float f1 = 0.0F;
        float f2 = 0.0F;
        float f3 = 0.0F;
        if (blockpattern$patternhelper.getForwards().getOpposite() == this.teleportDirection) {
          f = 1.0F;
          f1 = 1.0F;
        } else if (blockpattern$patternhelper.getForwards().getOpposite() == this.teleportDirection.getOpposite()) {
          f = -1.0F;
          f1 = -1.0F;
        } else if (blockpattern$patternhelper.getForwards().getOpposite() == this.teleportDirection.rotateY()) {
          f2 = 1.0F;
          f3 = -1.0F;
        } else {
          f2 = -1.0F;
          f3 = 1.0F;
        }
        double d3 = entityIn.motionX;
        double d4 = entityIn.motionZ;
        entityIn.motionX = d3 * f + d4 * f3;
        entityIn.motionZ = d3 * f2 + d4 * f1;
        entityIn
          .rotationYaw = rotationYaw - (this.teleportDirection.getOpposite().getHorizontalIndex() * 90) + (blockpattern$patternhelper.getForwards().getHorizontalIndex() * 90);
        BlockPos safePos = TeleporterDirect.findSafeTeleportPos(this.world, new BlockPos(d5, d6, d7));
        d5 = safePos.getX() + 0.5D;
        d6 = safePos.getY();
        d7 = safePos.getZ() + 0.5D;
        entityIn.motionX = 0.0D;
        entityIn.motionY = 0.0D;
        entityIn.motionZ = 0.0D;
        if (entityIn instanceof EntityPlayerMP) {
          ((EntityPlayerMP)entityIn).connection.setPlayerLocation(d5, d6, d7, entityIn.rotationYaw, entityIn.rotationPitch);
        } else {
          entityIn.setLocationAndAngles(d5, d6, d7, entityIn.rotationYaw, entityIn.rotationPitch);
        }
        return true;
      }
      return false;
    }
  }

  public static class PortalBlock extends BlockPortal {
    public PortalBlock() {
      setHardness(-1.0F);
      setTranslationKey("alfheim_portal");
      setRegistryName("alfheim_portal");
      setLightLevel(1.0F);
    }

    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

    public void portalSpawn(World worldIn, BlockPos pos) {
      Size size = new Size(worldIn, pos, EnumFacing.Axis.X);
      if (size.isValid() && size.portalBlockCount == 0) {
        size.placePortalBlocks();
      } else {
        size = new Size(worldIn, pos, EnumFacing.Axis.Z);
        if (size.isValid() && size.portalBlockCount == 0) {
          size.placePortalBlocks();
        }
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
        world.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, px, py, pz, vx, vy, vz, new int[0]);
      }
    }

    public void onEntityCollision(World worldIn, BlockPos pos, IBlockState state, Entity entityIn) {
      if (!worldIn.isRemote && !entityIn.isRiding() && !entityIn.isBeingRidden() && entityIn instanceof EntityPlayerMP) {
        EntityPlayerMP thePlayer = (EntityPlayerMP)entityIn;
        if (thePlayer.timeUntilPortal > 0) {
          thePlayer.timeUntilPortal = thePlayer.getPortalCooldown();
        } else if (thePlayer.dimension != WorldAlfheim.DIMID) {
          thePlayer.timeUntilPortal = thePlayer.getPortalCooldown();
          thePlayer.changeDimension(WorldAlfheim.DIMID, getTeleporterForDimension((Entity)thePlayer, pos, WorldAlfheim.DIMID));
        } else {
          thePlayer.timeUntilPortal = thePlayer.getPortalCooldown();
          thePlayer.changeDimension(0, getTeleporterForDimension((Entity)thePlayer, pos, 0));
        }
      }
    }

    private WorldAlfheim.TeleporterDimensionMod getTeleporterForDimension(Entity entity, BlockPos pos, int dimid) {
      BlockPattern.PatternHelper bph = WorldAlfheim.portal.createPatternHelper(entity.world, new BlockPos((Vec3i)pos));
      double d0 = (bph.getForwards().getAxis() == EnumFacing.Axis.X) ? bph.getFrontTopLeft().getZ() : bph.getFrontTopLeft().getX();
      double d1 = (bph.getForwards().getAxis() == EnumFacing.Axis.X) ? entity.posZ : entity.posX;
      d1 = Math.abs(MathHelper.pct(d1 - ((bph.getForwards().rotateY().getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE) ? 1 : 0), d0, d0 - bph
            .getWidth()));
      double d2 = MathHelper.pct(entity.posY - 1.0D, bph.getFrontTopLeft().getY(), (bph
          .getFrontTopLeft().getY() - bph.getHeight()));
      return WorldAlfheim.TeleporterDimensionMod.getForWorld(entity.getServer().getWorld(dimid), new Vec3d(d1, d2, 0.0D), bph.getForwards());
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
          if (!isEmptyBlock(this.world.getBlockState(blockpos).getBlock()) || this.world
            .getBlockState(blockpos.down()).getBlock() != BlockOrichalcosDreamwood.block.getDefaultState().getBlock())
            break;
        }
        Block block = this.world.getBlockState(p_180120_1_.offset(p_180120_2_, i)).getBlock();
        return (block == BlockOrichalcosDreamwood.block.getDefaultState().getBlock()) ? i : 0;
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
            if (block == WorldAlfheim.portal)
              this.portalBlockCount++;
            if (i == 0) {
              block = this.world.getBlockState(blockpos.offset(this.leftDir)).getBlock();
              if (block != BlockOrichalcosDreamwood.block.getDefaultState().getBlock())
                break label38;
            } else if (i == this.width - 1) {
              block = this.world.getBlockState(blockpos.offset(this.rightDir)).getBlock();
              if (block != BlockOrichalcosDreamwood.block.getDefaultState().getBlock())
                break label38;
            }
          }
        }
        for (int j = 0; j < this.width; j++) {
          if (this.world.getBlockState(this.bottomLeft.offset(this.rightDir, j).up(this.height))
            .getBlock() != BlockOrichalcosDreamwood.block.getDefaultState().getBlock()) {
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
        return (blockIn.getDefaultState().getMaterial() == Material.AIR || blockIn == Blocks.FIRE || blockIn == WorldAlfheim.portal);
      }

      public boolean isValid() {
        return (this.bottomLeft != null && this.width >= 2 && this.width <= 21 && this.height >= 3 && this.height <= 21);
      }

      public void placePortalBlocks() {
        for (int i = 0; i < this.width; i++) {
          BlockPos blockpos = this.bottomLeft.offset(this.rightDir, i);
          for (int j = 0; j < this.height; j++)
            this.world.setBlockState(blockpos.up(j), WorldAlfheim.portal.getDefaultState().withProperty((IProperty)BlockPortal.AXIS, (Comparable)this.axis), 2);
        }
      }
    }
  }

  public static class ChunkProviderModded implements IChunkGenerator {
    private static final IBlockState STONE = BlockAlfStone.block.getDefaultState();

    private static final IBlockState REVERSED_STONE = BlockReversedAlfStone.block.getDefaultState();

    private static final IBlockState WATER = Blocks.WATER.getDefaultState();

    private static final IBlockState AIR = Blocks.AIR.getDefaultState();

    private static final IBlockState BEDROCK = Blocks.BEDROCK.getDefaultState();

    private static final int SEALEVEL = 63;

    private static final double RICHLAND_SAND_SCALE = 0.12D;
    private static final double RICHLAND_SAND_THRESHOLD = 0.66D;

    private final Random random;

    private final NoiseGeneratorOctaves perlin1;

    private final NoiseGeneratorOctaves perlin2;

    private final NoiseGeneratorOctaves perlin;

    private final NoiseGeneratorPerlin height;

    private final NoiseGeneratorSimplex richlandSand;

    private final NoiseGeneratorOctaves depth;

    private final World world;

    private final WorldType terrainType;

    private final MapGenBase caveGenerator;

    private final MapGenBase ravineGenerator;

    private final AlfheimShoreline shoreline = new AlfheimShoreline(this::sampleShoreline);
    private final AlfheimShoreline submergedCavities = new AlfheimShoreline(SEALEVEL, this::sampleSubmergedCavities);

    private Biome[] terrainBiomes;
    private Biome[] surfaceBiomes;
    private Biome[] shorelineBiomes;

    private double[] heightMap;

    private double[] depthbuff = new double[256];

    private double[] noiseRegMain;

    private double[] limitRegMin;

    private double[] limitRegMax;

    private double[] depthReg;

    private float[] biomeWeights;

    public ChunkProviderModded(World worldIn, long seed) {
      worldIn.setSeaLevel(SEALEVEL);
      this.caveGenerator = (MapGenBase)new MapGenCaves() {
          protected boolean canReplaceBlock(IBlockState a, IBlockState b) {
            if (a.getBlock() == WorldAlfheim.ChunkProviderModded.STONE.getBlock())
              return true;
            return super.canReplaceBlock(a, b);
          }
        };
      this.ravineGenerator = (MapGenBase)new MapGenRavine() {
          protected void digBlock(ChunkPrimer data, int x, int y, int z, int chunkX, int chunkZ, boolean foundTop) {
            Biome biome = this.world.getBiome(new BlockPos(x + chunkX * 16, 0, z + chunkZ * 16));
            IBlockState state = data.getBlockState(x, y, z);
            if (state.getBlock() == WorldAlfheim.ChunkProviderModded.STONE.getBlock() || state.getBlock() == biome.topBlock.getBlock() || state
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
      this.richlandSand = new NoiseGeneratorSimplex(new Random(seed ^ 0x414C4653414E44L));
      this.depth = new NoiseGeneratorOctaves(this.random, 16);
      this.heightMap = new double[825];
      this.biomeWeights = new float[25];
      for (int i = -2; i <= 2; i++) {
        for (int j = -2; j <= 2; j++)
          this.biomeWeights[i + 2 + (j + 2) * 5] = 10.0F / MathHelper.sqrt((i * i + j * j) + 0.2F);
      }
    }

    public Chunk generateChunk(int x, int z) {
      Biome[] biomes = this.world.getBiomeProvider().getBiomes(null, x * 16, z * 16, 16, 16);
      ChunkPrimer primer = generateTerrain(x, z, biomes);
      fillSubmergedCavities(x, z, primer, biomes);
      replaceReversedForestStone(primer, biomes);
      Chunk chunk = new Chunk(this.world, primer, x, z);
      byte[] biomeIds = chunk.getBiomeArray();
      for (int i = 0; i < biomeIds.length; i++) {
        biomeIds[i] = (byte) Biome.getIdForBiome(biomes[i]);
      }
      chunk.generateSkylightMap();
      com.shiver.gct_additions.common.world.structure.TerrainSurfaceSnapshot.capture(chunk);
      return chunk;
    }

    private ChunkPrimer generateTerrain(int x, int z, Biome[] biomes) {
      this.random.setSeed(x * 535358712L + z * 347539041L);
      ChunkPrimer primer = new ChunkPrimer();
      byte[] shorelineColumns = this.shoreline.getCachedColumns(x, z);
      byte[] newColumns = shorelineColumns == null ? new byte[256] : null;
      setBlocksInChunk(x, z, primer, newColumns);
      if (newColumns != null) {
        markWaterSources(newColumns, biomes);
        shorelineColumns = newColumns;
      }
      this.shoreline.resolve(x, z, shorelineColumns);
      replaceBiomeBlocks(x, z, primer, biomes, shorelineColumns);
      this.caveGenerator.generate(this.world, x, z, primer);
      this.ravineGenerator.generate(this.world, x, z, primer);
      return primer;
    }

    private byte[] sampleSubmergedCavities(int x, int z) {
      this.surfaceBiomes = this.world.getBiomeProvider().getBiomes(this.surfaceBiomes, x * 16, z * 16, 16, 16, false);
      return sampleSubmergedCavities(generateTerrain(x, z, this.surfaceBiomes));
    }

    private static byte[] sampleSubmergedCavities(ChunkPrimer primer) {
      byte[] cells = new byte[SEALEVEL * 256];
      for (int x = 0; x < 16; x++) {
        for (int z = 0; z < 16; z++) {
          for (int y = 0; y < SEALEVEL; y++) {
            Material material = primer.getBlockState(x, y, z).getMaterial();
            cells[AlfheimShoreline.cellIndex(x, y, z)] = material == Material.AIR ? AlfheimShoreline.LOW_GROUND
                : material == Material.WATER ? AlfheimShoreline.WATER : AlfheimShoreline.HIGH_GROUND;
          }
        }
      }
      return cells;
    }

    private void fillSubmergedCavities(int chunkX, int chunkZ, ChunkPrimer primer, Biome[] biomes) {
      byte[] cells = this.submergedCavities.getCachedColumns(chunkX, chunkZ);
      if (cells == null) {
        cells = sampleSubmergedCavities(primer);
      }
      // Sample adjacent terrain without loading chunks so underwater openings continue across chunk borders.
      this.submergedCavities.resolve(chunkX, chunkZ, cells);
      for (int i = 0; i < cells.length; i++) {
        if (cells[i] == AlfheimShoreline.WATER) {
          int x = i & 15;
          int y = i >> 8;
          int z = (i >> 4) & 15;
          if (primer.getBlockState(x, y, z).getMaterial() == Material.AIR) {
            primer.setBlockState(x, y, z, WATER);
            if (y > 0 && primer.getBlockState(x, y - 1, z).getMaterial() == Material.GRASS) {
              primer.setBlockState(x, y - 1, z, biomes[x + z * 16].fillerBlock);
            }
          }
        }
      }
    }

    public void populate(int x, int z) {
      BlockFalling.fallInstantly = true;
      int i = x * 16;
      int j = z * 16;
      BlockPos blockpos = new BlockPos(i, 0, j);
      Biome biome = this.world.getBiome(blockpos.add(16, 0, 16));
      this.random.setSeed(this.world.getSeed());
      long k = this.random.nextLong() / 2L * 2L + 1L;
      long l = this.random.nextLong() / 2L * 2L + 1L;
      this.random.setSeed(x * k + z * l ^ this.world.getSeed());
      ForgeEventFactory.onChunkPopulate(true, this, this.world, this.random, x, z, false);
      MinecraftForge.EVENT_BUS
        .post((Event)new DecorateBiomeEvent.Pre(this.world, this.random, blockpos));
      biome.decorate(this.world, this.random, new BlockPos(i, 0, j));
      MinecraftForge.EVENT_BUS
        .post((Event)new DecorateBiomeEvent.Post(this.world, this.random, blockpos));
      if (TerrainGen.populate(this, this.world, this.random, x, z, false, PopulateChunkEvent.Populate.EventType.ANIMALS))
        WorldEntitySpawner.performWorldGenSpawning(this.world, biome, i + 8, j + 8, 16, 16, this.random);
      ForgeEventFactory.onChunkPopulate(false, this, this.world, this.random, x, z, false);
      BlockFalling.fallInstantly = false;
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
      setBlocksInChunk(x, z, primer, null);
    }

    private byte[] sampleShoreline(int x, int z) {
      byte[] columns = new byte[256];
      setBlocksInChunk(x, z, null, columns);
      this.shorelineBiomes = this.world.getBiomeProvider().getBiomes(this.shorelineBiomes, x * 16, z * 16, 16, 16, false);
      markWaterSources(columns, this.shorelineBiomes);
      return columns;
    }

    private void markWaterSources(byte[] columns, Biome[] biomes) {
      for (int column = 0; column < columns.length; column++) {
        Biome biome = biomes[column];
        if (biome == BiomeAlfheimVariants.ELVEN_RIVER
            || (biome == BiomeAlfheimVariants.ELVEN_SEA && columns[column] == AlfheimShoreline.LOW_GROUND)) {
          columns[column] = AlfheimShoreline.WATER;
        }
      }
    }

    private void setBlocksInChunk(int x, int z, @Nullable ChunkPrimer primer, @Nullable byte[] shorelineColumns) {
      this.terrainBiomes = this.world.getBiomeProvider().getBiomesForGeneration(this.terrainBiomes, x * 4 - 2, z * 4 - 2, 10, 10);
      generateHeightmap(x * 4, 0, z * 4);
      int firstCell = primer == null ? (SEALEVEL - 1) / 8 : 0;
      for (int i = 0; i < 4; i++) {
        int j = i * 5;
        int k = (i + 1) * 5;
        for (int l = 0; l < 4; l++) {
          int i1 = (j + l) * 33;
          int j1 = (j + l + 1) * 33;
          int k1 = (k + l) * 33;
          int l1 = (k + l + 1) * 33;
          for (int i2 = firstCell; i2 < 32; i2++) {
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
              int y = i2 * 8 + j2;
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
                    int localX = i * 4 + k2;
                    int localZ = l * 4 + l2;
                    if (primer != null) {
                      primer.setBlockState(localX, y, localZ, STONE);
                    }
                    if (shorelineColumns != null && y >= SEALEVEL - 1) {
                      shorelineColumns[localX + localZ * 16] = AlfheimShoreline.HIGH_GROUND;
                    }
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

    private void generateHeightmap(int p_185978_1_, int p_185978_2_, int p_185978_3_) {
      this.depthReg = this.depth.generateNoiseOctaves(this.depthReg, p_185978_1_, p_185978_3_, 5, 5, 200.0D, 200.0D, 0.5D);
      float f = 684.412F;
      float f1 = 684.412F;
      this.noiseRegMain = this.perlin.generateNoiseOctaves(this.noiseRegMain, p_185978_1_, p_185978_2_, p_185978_3_, 5, 33, 5, (f / 80.0F), (f1 / 160.0F), (f / 80.0F));
      this.limitRegMin = this.perlin1.generateNoiseOctaves(this.limitRegMin, p_185978_1_, p_185978_2_, p_185978_3_, 5, 33, 5, f, f1, f);
      this.limitRegMax = this.perlin2.generateNoiseOctaves(this.limitRegMax, p_185978_1_, p_185978_2_, p_185978_3_, 5, 33, 5, f, f1, f);
      int i = 0;
      int j = 0;
      for (int k = 0; k < 5; k++) {
        for (int l = 0; l < 5; l++) {
          float f2 = 0.0F;
          float f3 = 0.0F;
          float f4 = 0.0F;
          int i1 = 2;
          Biome biome = this.terrainBiomes[k + 2 + (l + 2) * 10];
          for (int j1 = -2; j1 <= 2; j1++) {
            for (int k1 = -2; k1 <= 2; k1++) {
              Biome biome1 = this.terrainBiomes[k + j1 + 2 + (l + k1 + 2) * 10];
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

    private void replaceReversedForestStone(ChunkPrimer primer, Biome[] biomes) {
      for (int z = 0; z < 16; z++) {
        for (int x = 0; x < 16; x++) {
          if (biomes[x + z * 16] == BiomeReversedForest.biome) {
            for (int y = 0; y < 256; y++) {
              if (primer.getBlockState(x, y, z).getBlock() == STONE.getBlock()) {
                primer.setBlockState(x, y, z, REVERSED_STONE);
              }
            }
          }
        }
      }
    }

    private void replaceBiomeBlocks(int x, int z, ChunkPrimer primer, Biome[] biomesIn, byte[] shorelineColumns) {
      this.depthbuff = this.height.getRegion(this.depthbuff, (x * 16), (z * 16), 16, 16, 0.0625D, 0.0625D, 1.0D);
      for (int localX = 0; localX < 16; localX++) {
        for (int localZ = 0; localZ < 16; localZ++) {
          int column = localX + localZ * 16;
          generateBiomeTerrain(this.random, primer, x * 16 + localX, z * 16 + localZ,
              this.depthbuff[column], biomesIn[column], shorelineColumns[column] == AlfheimShoreline.WATER);
        }
      }
    }

    private void generateBiomeTerrain(Random rand, ChunkPrimer chunkPrimerIn, int x, int z, double noiseVal, Biome biome,
        boolean flooded) {
      int localX = x & 15;
      int localZ = z & 15;
      int depth = Math.max(1, (int)(noiseVal / 3.0D + 3.0D + rand.nextDouble() * 0.25D));
      boolean sea = biome == BiomeAlfheimVariants.ELVEN_SEA;
      boolean river = biome == BiomeAlfheimVariants.ELVEN_RIVER;
      int riverBed = SEALEVEL - 4 - MathHelper.clamp((int) Math.round(noiseVal), -1, 1);
      IBlockState top = biome.topBlock;
      if (biome == BiomeAlfheimDesertRichland.biome
          && this.richlandSand.getValue(x * RICHLAND_SAND_SCALE, z * RICHLAND_SAND_SCALE) > RICHLAND_SAND_THRESHOLD) {
        top = BlockAlfSand.block.getDefaultState();
      } else if ((sea || river) && noiseVal < -0.5D) {
        top = biome.fillerBlock;
      }
      if (flooded && top.getMaterial() == Material.GRASS) {
        top = biome.fillerBlock;
      }
      boolean surfaced = false;
      for (int y = 255; y >= 0; y--) {
        if (y <= rand.nextInt(5)) {
          chunkPrimerIn.setBlockState(localX, y, localZ, BEDROCK);
          continue;
        }
        IBlockState state = chunkPrimerIn.getBlockState(localX, y, localZ);
        if (!surfaced && river && y > riverBed) {
          if (y < SEALEVEL) {
            chunkPrimerIn.setBlockState(localX, y, localZ, WATER);
          } else if (state.getBlock() == STONE.getBlock()) {
            chunkPrimerIn.setBlockState(localX, y, localZ, AIR);
          }
          continue;
        }
        if (state.getBlock() != STONE.getBlock()) {
          if (!surfaced && flooded && y < SEALEVEL) {
            chunkPrimerIn.setBlockState(localX, y, localZ, WATER);
          }
          continue;
        }
        if (!surfaced) {
          chunkPrimerIn.setBlockState(localX, y, localZ, top);
          surfaced = true;
        } else if (depth > 0) {
          chunkPrimerIn.setBlockState(localX, y, localZ, biome.fillerBlock);
          depth--;
        }
      }
    }
  }

  public static class GenLayerBiomesCustom extends GenLayer {
    private final Biome[] weightedBiomes = {
        BiomeAlfheimPlain.biome, BiomeAlfheimPlain.biome, BiomeAlfheimPlain.biome, BiomeAlfheimPlain.biome,
        BiomeAlfheimPlainHill.biome, BiomeAlfheimPlainHill.biome, BiomeAlfheimPlainHill.biome,
        BiomeAlfheimDesert.biome, BiomeAlfheimDesert.biome, BiomeAlfheimDesert.biome,
        BiomeAlfheimDesertHill.biome, BiomeAlfheimDesertRichland.biome,
        BiomeAlfheimForest.biome, BiomeAlfheimForest.biome, BiomeAlfheimForest.biome,
        BiomeAlfheimForest.biome, BiomeAlfheimForest.biome,
        BiomeReversedForest.biome,
        BiomeAlfheimVariants.ELVEN_SEA, BiomeAlfheimVariants.ELVEN_SEA, BiomeAlfheimVariants.ELVEN_SEA
    };

    public GenLayerBiomesCustom(long seed) {
      super(seed);
    }

    public int[] getInts(int x, int z, int width, int depth) {
      int[] dest = IntCache.getIntCache(width * depth);
      for (int dz = 0; dz < depth; dz++) {
        for (int dx = 0; dx < width; dx++) {
          initChunkSeed((dx + x), (dz + z));
          Biome biome = this.weightedBiomes[nextInt(this.weightedBiomes.length)];
          dest[dx + dz * width] = Biome.getIdForBiome((biome == null) ? Biomes.DEFAULT : biome);
        }
      }
      return dest;
    }
  }

  private static final class GenLayerAlfheimVariants extends GenLayer {
    private GenLayerAlfheimVariants(long seed, GenLayer parent) {
      super(seed);
      this.parent = parent;
    }

    @Override
    public int[] getInts(int x, int z, int width, int depth) {
      int[] parentBiomes = this.parent.getInts(x, z, width, depth);
      int[] variants = IntCache.getIntCache(width * depth);
      for (int dz = 0; dz < depth; dz++) {
        for (int dx = 0; dx < width; dx++) {
          int index = dx + dz * width;
          int parentId = parentBiomes[index];
          Biome biome = Biome.getBiome(parentId);
          initChunkSeed(x + dx, z + dz);

          if (biome == BiomeAlfheimPlain.biome) {
            int roll = nextInt(6);
            if (roll == 0) {
              biome = BiomeAlfheimVariants.DREAM_FIELDS;
            } else if (roll == 1) {
              biome = BiomeAlfheimVariants.FLOWER_FIELDS;
            }
          } else if (biome == BiomeAlfheimDesert.biome && nextInt(5) == 0) {
            biome = BiomeAlfheimVariants.ELVEN_OASIS;
          } else if (biome == BiomeAlfheimPlainHill.biome && nextInt(4) == 0) {
            biome = BiomeAlfheimVariants.RADIANT_HIGHLANDS;
          } else if (biome == BiomeAlfheimForest.biome && nextInt(3) == 0) {
            biome = BiomeAlfheimVariants.RAINBOW_FOREST;
          }
          variants[index] = biome == null ? parentId : Biome.getIdForBiome(biome);
        }
      }
      return variants;
    }
  }

  private static final class GenLayerAlfheimRivers extends GenLayer {
    GenLayerAlfheimRivers(GenLayer parent) {
      super(35L);
      this.parent = parent;
    }

    @Override
    public int[] getInts(int x, int z, int width, int depth) {
      int stride = width + 2;
      int[] land = parent.getInts(x - 1, z - 1, stride, depth + 2);
      int[] result = IntCache.getIntCache(width * depth);
      int sea = Biome.getIdForBiome(BiomeAlfheimVariants.ELVEN_SEA);
      int river = Biome.getIdForBiome(BiomeAlfheimVariants.ELVEN_RIVER);
      for (int dz = 0; dz < depth; dz++) {
        for (int dx = 0; dx < width; dx++) {
          int idx = dx + 1 + (dz + 1) * stride;
          int center = land[idx];
          // Mark both sides of a land boundary so diagonal turns remain connected.
          boolean boundary = isLandBoundary(center, land[idx - 1], sea)
              || isLandBoundary(center, land[idx + 1], sea)
              || isLandBoundary(center, land[idx - stride], sea)
              || isLandBoundary(center, land[idx + stride], sea);
          result[dx + dz * width] = center != sea && boundary ? river : center;
        }
      }
      return result;
    }

    private boolean isLandBoundary(int center, int neighbor, int sea) {
      return center != neighbor && neighbor != sea;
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
      GenLayer biomes = new WorldAlfheim.GenLayerBiomesCustom(1L);
      biomes = GenLayerZoom.magnify(1000L, biomes, 2);
      biomes = new GenLayerAlfheimVariants(4123L, biomes);
      biomes = GenLayerZoom.magnify(1002L, biomes, 4);
      biomes = new GenLayerAlfheimRivers(biomes);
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
        if (biomes.contains(biome) && (blockpos == null || random.nextInt(k1 + 1) == 0)) {
          blockpos = new BlockPos(i2, 0, j2);
          k1++;
        }
      }
      return blockpos;
    }
  }
}

