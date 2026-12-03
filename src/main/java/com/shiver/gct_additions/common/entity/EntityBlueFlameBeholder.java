package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.render.RenderBeholder;
import com.shiver.gct_additions.common.events.SanityEvents;
import com.shiver.gct_additions.common.potions.PotionBluefire;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackRanged;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class EntityBlueFlameBeholder {
  private static final float MODEL_SCALE = 0.44F;

  @SideOnly(Side.CLIENT)
  public static void registerRenderers(FMLPreInitializationEvent event) {
    RenderingRegistry.registerEntityRenderingHandler(BlueFlameBeholderEntity.class,
        manager -> new RenderBeholder<>(manager, "blue_flame_beholder", MODEL_SCALE, 0.30F));
  }

  public static class BlueFlameBeholderEntity extends EntityMob implements IRangedAttackMob {
    private static final ResourceLocation LOOT_TABLE = new ResourceLocation(Tags.MOD_ID, "entities/blue_flame_beholder");
    private static final float BEAM_RANGE = 12.0F;
    private static final int BEAM_INTERVAL = 40;

    public BlueFlameBeholderEntity(World world) {
      super(world);
      setSize(1.0F, 1.0F);
      this.experienceValue = 5;
      this.isImmuneToFire = false;
      this.moveHelper = new EntityFlyHelper(this);
      setNoGravity(true);
    }

    @Override
    protected PathNavigate createNavigator(World world) {
      return new PathNavigateFlying(this, world);
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
      return effect.getPotion() != PotionBluefire.potion && super.isPotionApplicable(effect);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
      return !PlagueFaction.isFriendlyDamage(this, source) && super.attackEntityFrom(source, amount);
    }

    @Override
    protected void updatePotionEffects() {
      PlagueFaction.clearBluefire(this);
      super.updatePotionEffects();
    }

    @Override
    public boolean isOnSameTeam(Entity other) {
      return PlagueFaction.areAllies(this, other) || super.isOnSameTeam(other);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
      super.setAttackTarget(PlagueFaction.areAllies(this, target) ? null : target);
      if (PlagueFaction.areAllies(this, target)) getNavigator().clearPath();
    }

    @Override
    public void setRevengeTarget(EntityLivingBase target) {
      super.setRevengeTarget(PlagueFaction.areAllies(this, target) ? null : target);
    }

    @Override
    public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
    }

    @Override
    public void onUpdate() {
      super.onUpdate();
      if (!this.world.isRemote && !hasNoGravity()) {
        setNoGravity(true);
      }
    }

    @Override
    public float getEyeHeight() {
      return 30.0F * MODEL_SCALE / 16.0F;
    }

    @Override
    protected void initEntityAI() {
      super.initEntityAI();
      this.tasks.addTask(1, new EntityAIAttackRanged(this, 1.5D, BEAM_INTERVAL, BEAM_RANGE));
      this.targetTasks.addTask(2, new EntityAIHurtByTarget(this, false));
      this.tasks.addTask(3, new EntityAIWander(this, 1.0D, 50));
      this.tasks.addTask(4, new EntityAILookIdle(this));
      this.targetTasks.addTask(5, new EntityAINearestAttackableTarget<>(this,
          EntityPlayer.class, 10, false, false, SanityEvents::canSanityTargetPlayer));
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
      return false;
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
      if (!(this.world instanceof WorldServer) || !target.isEntityAlive()
          || isOnSameTeam(target) || getDistanceSq(target) > BEAM_RANGE * BEAM_RANGE) {
        return;
      }
      Vec3d origin = getBeamOrigin();
      if (this.world.rayTraceBlocks(getPositionEyes(1.0F), origin, false, true, false) != null) {
        return;
      }
      Vec3d aim = target.getPositionVector().add(0.0D, target.height * 0.65D, 0.0D);
      RayTraceResult blocked = this.world.rayTraceBlocks(origin, aim, false, true, false);
      spawnBlueFlameBeam((WorldServer) this.world, origin, blocked == null ? aim : blocked.hitVec);
      this.playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 0.65F, 1.35F);
      if (blocked == null) {
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        target.attackEntityFrom(new EntityDamageSource("blue_flame_beam", this).setMagicDamage(), damage);
      }
    }

    private Vec3d getBeamOrigin() {
      float radians = (float) Math.PI / 180.0F;
      float yaw = this.renderYawOffset + MathHelper.clamp(
          this.rotationYawHead - this.renderYawOffset, -55.0F, 55.0F) * 0.65F;
      float pitch = MathHelper.clamp(this.rotationPitch, -35.0F, 35.0F) * 0.45F;
      // Model origin: the eye center is (0, 30, -15), relative to a body pivot at Y=26.
      float phase = (this.ticksExisted / 20.0F + (getEntityId() & 15) / 8.0F) % 4.0F;
      float hover = 1.5F * (1.0F - Math.abs(phase - 1.0F));
      if (phase > 2.0F) {
        hover = -1.5F * (1.0F - Math.abs(phase - 3.0F));
      }
      return new Vec3d(0.0D, 4.0D, 15.0D).rotatePitch(-pitch * radians)
          .add(0.0D, 26.0D + hover, 0.0D).rotateYaw(-yaw * radians)
          .scale(MODEL_SCALE / 16.0D).add(getPositionVector());
    }

    private static void spawnBlueFlameBeam(WorldServer world, Vec3d origin, Vec3d end) {
      int segments = Math.max(1, MathHelper.ceil(origin.distanceTo(end) * 3.5D));
      Vec3d step = end.subtract(origin).scale(1.0D / segments);
      for (int i = 0; i <= segments; i++) {
        Vec3d point = origin.add(step.scale(i));
        world.spawnParticle(EnumParticleTypes.SPELL_MOB, point.x, point.y, point.z,
            0, 0.08D, 0.52D, 1.0D, 1.0D);
        if (i % 4 == 0) {
          world.spawnParticle(EnumParticleTypes.END_ROD, point.x, point.y, point.z,
              1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
      }
    }

    @Override
    public void setSwingingArms(boolean swingingArms) {}

    @Override
    public void fall(float distance, float multiplier) {
      this.fallDistance = 0.0F;
    }

    public EnumCreatureAttribute getCreatureAttribute() {
      return EnumCreatureAttribute.UNDEFINED;
    }

    @Override
    protected ResourceLocation getLootTable() {
      return LOOT_TABLE;
    }

    public SoundEvent getAmbientSound() {
      return null;
    }

    public SoundEvent getHurtSound(DamageSource ds) {
      return null;
    }

    public SoundEvent getDeathSound() {
      return null;
    }

    protected float getSoundVolume() {
      return 1.0F;
    }

    protected void applyEntityAttributes() {
      super.applyEntityAttributes();
      if (getEntityAttribute(SharedMonsterAttributes.ARMOR) != null)
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0.0D);
      if (getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED) != null)
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.4D);
      if (getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH) != null)
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(40.0D);
      if (getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE) != null)
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(10.0D);
      getAttributeMap().registerAttribute(SharedMonsterAttributes.FLYING_SPEED).setBaseValue(0.45D);
    }
  }
}
