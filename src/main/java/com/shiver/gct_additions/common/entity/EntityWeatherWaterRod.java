package com.shiver.gct_additions.common.entity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class EntityWeatherWaterRod {

  @SideOnly(Side.CLIENT)
  public static void registerRenderers(FMLPreInitializationEvent event) {
    RenderingRegistry.registerEntityRenderingHandler(WeatherWaterRodEntity.class, renderManager -> new RenderLiving(renderManager, new ModelWaterRod(), 0.5F) {
          protected ResourceLocation getEntityTexture(Entity entity) {
            return new ResourceLocation("gct_additions:textures/water_flow.png");
          }
        });
  }

  public static class WeatherWaterRodEntity extends EntityMob {
    private boolean heightLocked;
    private double summonY;
    private Vec3d wanderTarget;
    private int nextWanderTick;
    private int nextAttackTick;

    public WeatherWaterRodEntity(World world) {
      super(world);
      setSize(1.0F, 16.0F);
      this.stepHeight = 0.0F;
      this.experienceValue = 0;
      this.isImmuneToFire = true;
      setNoGravity(true);
      setNoAI(false);
      enablePersistence();
    }

    @Override
    protected void initEntityAI() {
      super.initEntityAI();
      this.tasks.addTask(4, new EntityAILookIdle(this));
      this.targetTasks.addTask(2, new EntityAIHurtByTarget(this, false));
      this.targetTasks.addTask(5, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, false, false));
    }

    @Override
    public void onAddedToWorld() {
      super.onAddedToWorld();
      if (!this.heightLocked) {
        // The entity's saved Pos restores this height when it is loaded from a chunk.
        this.summonY = this.posY;
        this.heightLocked = true;
      }
    }

    @Override
    public void setPosition(double x, double y, double z) {
      super.setPosition(x, this.heightLocked ? this.summonY : y, z);
    }

    @Override
    public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
    }

    @Override
    public void move(MoverType type, double x, double y, double z) {
      super.move(type, x, 0.0D, z);
      this.motionY = 0.0D;
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
      if (!this.world.isRemote) {
        move(MoverType.SELF, this.motionX, 0.0D, this.motionZ);
      }
      this.motionX *= 0.8D;
      this.motionY = 0.0D;
      this.motionZ *= 0.8D;
    }

    @Override
    protected void updateAITasks() {
      super.updateAITasks();
      EntityLivingBase target = getAttackTarget();
      if (target != null && target.isEntityAlive()) {
        this.wanderTarget = null;
        getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        double dx = target.posX - this.posX;
        double dz = target.posZ - this.posZ;
        double attackReachSq = this.width * this.width * 4.0D + target.width;
        if (dx * dx + dz * dz > attackReachSq) {
          steerHorizontally(dx, dz, 1.2D);
        } else if (this.ticksExisted >= this.nextAttackTick) {
          AxisAlignedBB column = getEntityBoundingBox();
          AxisAlignedBB victim = target.getEntityBoundingBox();
          if (victim.maxY > column.minY && victim.minY < column.maxY) {
            attackEntityAsMob(target);
            this.nextAttackTick = this.ticksExisted + 20;
          }
        }
        return;
      }

      if (this.wanderTarget == null || this.collidedHorizontally || this.ticksExisted >= this.nextWanderTick) {
        this.wanderTarget = new Vec3d(this.posX + this.rand.nextInt(9) - 4, this.posY,
            this.posZ + this.rand.nextInt(9) - 4);
        this.nextWanderTick = this.ticksExisted + 40 + this.rand.nextInt(60);
      }
      double dx = this.wanderTarget.x - this.posX;
      double dz = this.wanderTarget.z - this.posZ;
      if (dx * dx + dz * dz > 0.25D) {
        steerHorizontally(dx, dz, 0.8D);
      }
    }

    private void steerHorizontally(double dx, double dz, double speed) {
      double acceleration = getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue()
          * speed * 0.2D / Math.sqrt(dx * dx + dz * dz);
      this.motionX += dx * acceleration;
      this.motionZ += dz * acceleration;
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
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation("block.water.ambient"));
    }

    public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation("entity.player.swim"));
    }

    public SoundEvent getDeathSound() {
      return (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation("entity.player.swim"));
    }

    protected float getSoundVolume() {
      return 1.0F;
    }

    public boolean attackEntityFrom(DamageSource source, float amount) {
      if (source.getImmediateSource() instanceof net.minecraft.entity.projectile.EntityArrow)
        return false;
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

    @Override
    public void onDeath(DamageSource source) {
      super.onDeath(source);
      if (getHealth() <= 0.0F) {
        setDead();
      }
    }

    @Override
    protected void onDeathUpdate() {
      setDead();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleStatusUpdate(byte id) {
      if (id != 3) {
        super.handleStatusUpdate(id);
      }
    }

    @Override
    public void onEntityUpdate() {
      super.onEntityUpdate();
      if (!this.world.isRemote && isEntityAlive()) {
        if (this.ticksExisted % 5 == 0) {
          clearColumn();
        }
        if (this.rand.nextDouble() < 0.001D) {
          setDead();
        }
      }
    }

    private void clearColumn() {
      if (!ForgeEventFactory.getMobGriefingEvent(this.world, this)) {
        return;
      }
      BlockPos center = getPosition();
      BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
      for (int dx = -1; dx <= 1; dx++) {
        for (int dz = -1; dz <= 1; dz++) {
          int x = center.getX() + dx;
          int z = center.getZ() + dz;
          for (int dy = 0; dy <= 16; dy++) {
            int y = center.getY() + dy;
            if (y < 0 || y >= 256) {
              continue;
            }
            pos.setPos(x, y, z);
            if (!this.world.isBlockLoaded(pos)) {
              continue;
            }
            IBlockState state = this.world.getBlockState(pos);
            if (state.getBlock().isAir(state, this.world, pos)) {
              continue;
            }
            if (state.getBlock().getHarvestLevel(state) <= 3
                && state.getBlockHardness(this.world, pos) >= 0.0F
                && state.getBlock().canEntityDestroy(state, this.world, pos, this)) {
              this.world.setBlockToAir(pos.toImmutable());
            }
          }
        }
      }
    }

    protected void applyEntityAttributes() {
      super.applyEntityAttributes();
      if (getEntityAttribute(SharedMonsterAttributes.ARMOR) != null)
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0.0D);
      if (getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED) != null)
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3D);
      if (getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH) != null)
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(100.0D);
      if (getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE) != null)
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(3.0D);
    }
  }

  public static class ModelWaterRod extends ModelBase {
    private final ModelRenderer bb_main;

    public ModelWaterRod() {
      this.textureWidth = 300;
      this.textureHeight = 300;
      this.bb_main = new ModelRenderer(this);
      this.bb_main.setRotationPoint(0.0F, 24.0F, 0.0F);
      this.bb_main.cubeList.add(new ModelBox(this.bb_main, 0, 0, -8.0F, -256.0F, -8.0F, 16, 256, 16, 0.0F, false));
    }

    public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.bb_main.render(f5);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
    }

    public void setRotationAngles(float f, float f1, float f2, float f3, float f4, float f5, Entity e) {
      super.setRotationAngles(f, f1, f2, f3, f4, f5, e);
    }
  }
}

