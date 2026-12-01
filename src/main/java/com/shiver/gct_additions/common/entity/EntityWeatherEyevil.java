package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.client.render.RenderBeholder;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class EntityWeatherEyevil {

  @SideOnly(Side.CLIENT)
  public static void registerRenderers(FMLPreInitializationEvent event) {
    RenderingRegistry.registerEntityRenderingHandler(WeatherEyevilEntity.class,
        manager -> new RenderBeholder<>(manager, "weather_eyevil", 0.70F, 0.5F));
  }

  public static class WeatherEyevilEntity extends EntityMob {
    public static final int SUMMON_ANIMATION_TICKS = 26;
    private static final int SUMMON_RELEASE_TICK = 11;
    private static final int WATER_ROD_LIMIT = 8;
    private static final byte SUMMON_STATUS = 67;
    private final BossInfoServer bossInfo;
    private int summonTicks;

    public WeatherEyevilEntity(World world) {
      super(world);
      this.bossInfo = new BossInfoServer(getDisplayName(), BossInfo.Color.BLUE, BossInfo.Overlay.PROGRESS);
      setSize(1.0F, 1.5F);
      this.experienceValue = 500;
      this.isImmuneToFire = true;
      setNoAI(false);
      enablePersistence();
      this.navigator = (PathNavigate)new PathNavigateFlying((EntityLiving)this, this.world);
      this.moveHelper = (EntityMoveHelper)new EntityFlyHelper((EntityLiving)this);
    }

    protected void initEntityAI() {
      super.initEntityAI();
      this.tasks.addTask(1, (EntityAIBase)new EntityAIAttackMelee((EntityCreature)this, 2.0D, false));
      this.targetTasks.addTask(2, (EntityAIBase)new EntityAIHurtByTarget((EntityCreature)this, false, new Class[0]));
      this.tasks.addTask(3, (EntityAIBase)new EntityAIWander((EntityCreature)this, 0.8D));
      this.tasks.addTask(4, (EntityAIBase)new EntityAILookIdle((EntityLiving)this));
      this.targetTasks.addTask(5, (EntityAIBase)new EntityAINearestAttackableTarget((EntityCreature)this, EntityPlayer.class, false, false));
    }

    public EnumCreatureAttribute getCreatureAttribute() {
      return EnumCreatureAttribute.UNDEFINED;
    }

    protected boolean canDespawn() {
      return false;
    }

    protected Item getDropItem() {
      return null;
    }

    public SoundEvent getAmbientSound() {
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation(""));
    }

    public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation("entity.snowman.hurt"));
    }

    public SoundEvent getDeathSound() {
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation("entity.snowman.death"));
    }

    protected float getSoundVolume() {
      return 1.0F;
    }

    public void fall(float l, float d) {}

    public boolean attackEntityFrom(DamageSource source, float amount) {
      if (source.getImmediateSource() instanceof net.minecraft.entity.projectile.EntityPotion)
        return false;
      if (source == DamageSource.FALL)
        return false;
      if (source == DamageSource.CACTUS)
        return false;
      if (source == DamageSource.DROWN)
        return false;
      if (source == DamageSource.LIGHTNING_BOLT)
        return false;
      return super.attackEntityFrom(source, amount);
    }

    public void onDeath(DamageSource source) {
      super.onDeath(source);
      if (!this.world.isRemote) {
        BossSummons.clear(this);
      }
    }

    @Nullable
    protected ResourceLocation getLootTable() {
      return new ResourceLocation("gct_additions:entities/weather_eyevil");
    }

    public void onEntityUpdate() {
      super.onEntityUpdate();
      if (!this.world.isRemote && isEntityAlive()) {
        runWeatherSkills();
      }
    }

    private void runWeatherSkills() {
      if (this.rand.nextDouble() < 0.008D && this.summonTicks == 0
          && BossSummons.hasCapacity(this, WATER_ROD_LIMIT)) {
        this.summonTicks = SUMMON_ANIMATION_TICKS;
        this.world.setEntityState(this, SUMMON_STATUS);
      }

      if (this.rand.nextDouble() < 0.005D) {
        applyFrostyToNearestPlayer(FrostyHolder.POTION, 60, 6);
      }
      if (this.rand.nextDouble() < 0.005D) {
        applyFrostyToNearestPlayer(FrostyHolder.POTION, 400, 0);
      }
    }

    private static class FrostyHolder {
      private static final Potion POTION = Potion.REGISTRY.getObject(new ResourceLocation("twilightforest", "frosty"));
    }

    private void spawnWaterRod() {
      EntityWeatherWaterRod.WeatherWaterRodEntity waterRod =
          new EntityWeatherWaterRod.WeatherWaterRodEntity(this.world);
      waterRod.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
      BossSummons.spawn(this, waterRod, WATER_ROD_LIMIT);
    }

    public int getSummonTicks() {
      return this.summonTicks;
    }

    @Override
    public void handleStatusUpdate(byte id) {
      if (id == SUMMON_STATUS) {
        this.summonTicks = SUMMON_ANIMATION_TICKS;
      } else {
        super.handleStatusUpdate(id);
      }
    }

    private void applyFrostyToNearestPlayer(Potion frosty, int ticks, int amplifier) {
      if (frosty == null) {
        return;
      }
      EntityPlayer player = getNearestPlayer(32.0D);
      if (player != null) {
        player.addPotionEffect(new PotionEffect(frosty, ticks, amplifier, false, true));
      }
    }

    private EntityPlayer getNearestPlayer(double radius) {
      AxisAlignedBB area = new AxisAlignedBB(getPosition()).grow(radius);
      double bestDistance = radius * radius;
      EntityPlayer nearest = null;
      for (EntityPlayer player : this.world.getEntitiesWithinAABB(EntityPlayer.class, area,
          player -> player.getDistanceSq(this) <= radius * radius)) {
        double distance = player.getDistanceSq(this);
        if (distance <= bestDistance) {
          bestDistance = distance;
          nearest = player;
        }
      }
      return nearest;
    }

    protected void applyEntityAttributes() {
      super.applyEntityAttributes();
      if (getEntityAttribute(SharedMonsterAttributes.ARMOR) != null)
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(4.0D);
      if (getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED) != null)
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.4D);
      if (getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH) != null)
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(28000.0D);
      if (getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE) != null)
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(12.0D);
      getAttributeMap().registerAttribute(SharedMonsterAttributes.FLYING_SPEED);
      getEntityAttribute(SharedMonsterAttributes.FLYING_SPEED).setBaseValue(0.4D);
    }

    public boolean isNonBoss() {
      return false;
    }

    public void addTrackingPlayer(EntityPlayerMP player) {
      super.addTrackingPlayer(player);
      this.bossInfo.addPlayer(player);
    }

    public void removeTrackingPlayer(EntityPlayerMP player) {
      super.removeTrackingPlayer(player);
      this.bossInfo.removePlayer(player);
    }

    private void updateWaterRodSummon() {
      if (this.summonTicks > 0 && --this.summonTicks == SUMMON_ANIMATION_TICKS - SUMMON_RELEASE_TICK
          && !this.world.isRemote && isEntityAlive()) {
        spawnWaterRod();
        spawnWaterRod();
      }
    }

    public void onUpdate() {
      updateWaterRodSummon();
      super.onUpdate();
      setNoGravity(true);
      this.bossInfo.setPercent(getHealth() / getMaxHealth());
    }

    protected void updateFallState(double y, boolean onGroundIn, IBlockState state, BlockPos pos) {}

    public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
    }

    public void onLivingUpdate() {
      super.onLivingUpdate();
      int i = (int)this.posX;
      int j = (int)this.posY;
      int k = (int)this.posZ;
      Random random = this.rand;
      for (int l = 0; l < 12; l++) {
        double d0 = i + 0.5D + (random.nextFloat() - 0.5D) * 0.5D * 20.0D;
        double d1 = j + 0.7D + (random.nextFloat() - 0.5D) * 0.5D + 0.5D;
        double d2 = k + 0.5D + (random.nextFloat() - 0.5D) * 0.5D * 20.0D;
        this.world.spawnParticle(EnumParticleTypes.SNOWBALL, d0, d1, d2, 0.0D, 0.0D, 0.0D, new int[0]);
      }
    }
  }
}
