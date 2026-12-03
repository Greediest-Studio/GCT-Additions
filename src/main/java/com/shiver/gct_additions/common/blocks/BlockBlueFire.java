package com.shiver.gct_additions.common.blocks;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;

import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public class BlockBlueFire extends BlockFalling {
  private static final PropertyBool SUMMONED = PropertyBool.create("summoned");
  private static final int SUMMONED_LIFETIME = 200;
  private static final String EXPIRES_AT = "SummonedFireExpiresAt";
  private static final Map<EntityFallingBlock, Long> FALLING_FIRES = new WeakHashMap<>();
  public static final Block block = new BlockBlueFire();

  public BlockBlueFire() {
    super(Material.CLOTH);
    setDefaultState(this.blockState.getBaseState().withProperty(SUMMONED, false));
    setTranslationKey("blue_fire");
    setSoundType(SoundType.CLOTH);
    setHardness(1.0F);
    setResistance(10.0F);
    setLightLevel(1.0F);
    setLightOpacity(0);
    setCreativeTab(GctAdditionsCreativeTab.TAB);
  }

  @Override
  protected BlockStateContainer createBlockState() {
    return new BlockStateContainer(this, SUMMONED);
  }

  @Override
  public IBlockState getStateFromMeta(int meta) {
    return getDefaultState().withProperty(SUMMONED, (meta & 1) != 0);
  }

  @Override
  public int getMetaFromState(IBlockState state) {
    return state.getValue(SUMMONED) ? 1 : 0;
  }

  @Override
  public boolean hasTileEntity(IBlockState state) {
    return state.getValue(SUMMONED);
  }

  @Override
  @Nullable
  public TileEntity createTileEntity(World world, IBlockState state) {
    return hasTileEntity(state) ? new SummonedFire() : null;
  }

  public static void summon(World world, BlockPos pos) {
    if (world.isRemote || pos.getY() < 0 || pos.getY() >= world.getHeight() || !world.isBlockLoaded(pos)
        || !world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
      return;
    }
    IBlockState state = block.getDefaultState().withProperty(SUMMONED, true);
    long expiresAt = world.getTotalWorldTime() + SUMMONED_LIFETIME;
    if (hasSupport(world, pos)) {
      placeSummonedFire(world, pos, state, expiresAt);
    } else {
      spawnFallingFire(world, pos, state, expiresAt);
    }
  }

  @Override
  public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
    if (!state.getValue(SUMMONED)) {
      super.updateTick(world, pos, state, random);
    } else if (!world.isRemote && !hasSupport(world, pos)) {
      TileEntity tile = world.getTileEntity(pos);
      long expiresAt = tile instanceof SummonedFire ? ((SummonedFire) tile).getExpiry()
          : world.getTotalWorldTime() + SUMMONED_LIFETIME;
      if (world.setBlockToAir(pos) && world.getTotalWorldTime() < expiresAt) {
        spawnFallingFire(world, pos, state, expiresAt);
      }
    }
  }

  private static boolean hasSupport(World world, BlockPos pos) {
    BlockPos below = pos.down();
    IBlockState support = world.getBlockState(below);
    return !canFallThrough(support) && support.getCollisionBoundingBox(world, below) != null;
  }

  private static void spawnFallingFire(World world, BlockPos pos, IBlockState state, long expiresAt) {
    if (!world.isAreaLoaded(pos, 32)) {
      // A falling entity only ticks while its surrounding chunks are loaded.
      BlockPos landing = pos;
      while (landing.getY() > 0 && !hasSupport(world, landing)) {
        landing = landing.down();
      }
      if (landing.getY() > 0 && world.getBlockState(landing).getBlock().isReplaceable(world, landing)) {
        placeSummonedFire(world, landing, state, expiresAt);
      }
      return;
    }
    EntityFallingBlock falling = new EntityFallingBlock(world, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, state);
    // Its first tick normally removes a source block. The summon already exists as a falling entity.
    falling.fallTime = 1;
    falling.shouldDropItem = false;
    falling.tileEntityData = new NBTTagCompound();
    falling.tileEntityData.setLong(EXPIRES_AT, expiresAt);
    world.spawnEntity(falling);
  }

  private static void placeSummonedFire(World world, BlockPos pos, IBlockState state, long expiresAt) {
    if (world.setBlockState(pos, state, 3)) {
      TileEntity tile = world.getTileEntity(pos);
      if (tile instanceof SummonedFire) {
        ((SummonedFire) tile).setExpiry(expiresAt);
      }
    }
  }

  @SubscribeEvent
  public static void trackFallingFire(EntityJoinWorldEvent event) {
    if (!event.getWorld().isRemote && event.getEntity() instanceof EntityFallingBlock) {
      EntityFallingBlock entity = (EntityFallingBlock) event.getEntity();
      if (entity.getBlock().getBlock() == block && entity.tileEntityData != null
          && entity.tileEntityData.hasKey(EXPIRES_AT, 4)) {
        FALLING_FIRES.put(entity, entity.tileEntityData.getLong(EXPIRES_AT));
      }
    }
  }

  @SubscribeEvent
  public static void expireFallingFire(TickEvent.WorldTickEvent event) {
    if (event.phase != TickEvent.Phase.START || event.world.isRemote) {
      return;
    }
    long nextTick = event.world.getTotalWorldTime() + 1;
    Iterator<Map.Entry<EntityFallingBlock, Long>> entries = FALLING_FIRES.entrySet().iterator();
    while (entries.hasNext()) {
      Map.Entry<EntityFallingBlock, Long> entry = entries.next();
      EntityFallingBlock fire = entry.getKey();
      if (fire.world != event.world) {
        continue;
      }
      if (!fire.isDead && nextTick >= entry.getValue()) {
        fire.setDead();
      }
      if (fire.isDead || !fire.isAddedToWorld()) {
        entries.remove();
      }
    }
  }

  public static final class SummonedFire extends TileEntity implements ITickable {
    private long expiresAt;

    private long getExpiry() {
      return this.expiresAt == 0 ? this.world.getTotalWorldTime() + SUMMONED_LIFETIME : this.expiresAt;
    }

    private void setExpiry(long expiresAt) {
      this.expiresAt = expiresAt;
      markDirty();
    }

    @Override
    public void update() {
      if (this.world.isRemote) {
        return;
      }
      if (this.expiresAt == 0) {
        setExpiry(getExpiry());
      } else if (this.world.getTotalWorldTime() >= this.expiresAt) {
        this.world.setBlockToAir(this.pos);
      }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
      super.readFromNBT(tag);
      this.expiresAt = tag.getLong(EXPIRES_AT);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
      super.writeToNBT(tag);
      tag.setLong(EXPIRES_AT, this.expiresAt);
      return tag;
    }
  }

  @SideOnly(Side.CLIENT)
  public BlockRenderLayer getRenderLayer() {
    return BlockRenderLayer.CUTOUT;
  }

  @Nullable
  public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
    return NULL_AABB;
  }

  public boolean isPassable(IBlockAccess worldIn, BlockPos pos) {
    return true;
  }

  public boolean isFullCube(IBlockState state) {
    return false;
  }

  public boolean isOpaqueCube(IBlockState state) {
    return false;
  }

  public boolean isReplaceable(IBlockAccess blockAccess, BlockPos pos) {
    return true;
  }

  public int quantityDropped(Random random) {
    return 0;
  }

  public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
    super.onEntityCollision(world, pos, state, entity);
    if (!world.isRemote && entity instanceof EntityLivingBase) {
      ((EntityLivingBase)entity).addPotionEffect(new PotionEffect(PotionBluefire.potion, 100, 0, false, false));
    }
  }
}
