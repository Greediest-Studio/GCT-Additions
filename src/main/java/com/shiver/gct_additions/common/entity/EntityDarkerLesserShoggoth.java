package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFleeSun;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateClimber;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.ForgeModContainer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class EntityDarkerLesserShoggoth {


  public static void init(FMLInitializationEvent event) {
    Biome[] spawnBiomes = { (Biome)Biome.REGISTRY.getObject(new ResourceLocation("gct_additions:darkerrealm")) };
    EntityRegistry.addSpawn(DarkerLesserShoggothEntity.class, 20, 2, 6, EnumCreatureType.MONSTER, spawnBiomes);
  }

  @SideOnly(Side.CLIENT)
  public static void registerRenderers(FMLPreInitializationEvent event) {
    ResourceLocation texture = new ResourceLocation("gct_additions:textures/odelesserhoggoth-texture.png");
    RenderingRegistry.registerEntityRenderingHandler(DarkerLesserShoggothEntity.class,
        manager -> new RenderLiving<DarkerLesserShoggothEntity>(manager, new ModelLesserShoggoth(), 1.8F) {
          @Override
          protected ResourceLocation getEntityTexture(DarkerLesserShoggothEntity entity) {
            return texture;
          }

          @Override
          protected void preRenderCallback(DarkerLesserShoggothEntity entity, float partialTicks) {
            float scale = entity.isChild() ? 0.5F : 1.0F;
            shadowSize = 1.8F * scale;
            GlStateManager.scale(scale, scale, scale);
          }
        });
    RenderingRegistry.registerEntityRenderingHandler(DarkerLesserShoggothProjectileEntity.class,
        manager -> new RenderSnowball<>(manager, Items.SLIME_BALL, Minecraft.getMinecraft().getRenderItem()));
  }

  public static class DarkerLesserShoggothEntity extends EntityMob implements IEntityMultiPart {
    private static final ResourceLocation LOOT_TABLE = new ResourceLocation(Tags.MOD_ID, "entities/darkerlessershoggoth");
    private static final float ADULT_WIDTH = 1.8F;
    private static final float ADULT_HEIGHT = 2.6F;
    private static final int FOOD_TO_GROW_OR_BREED = 8;
    private static final DataParameter<Boolean> CHILD =
        EntityDataManager.createKey(DarkerLesserShoggothEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> CLIMBING =
        EntityDataManager.createKey(DarkerLesserShoggothEntity.class, DataSerializers.BOOLEAN);
    private static final AttributeModifier CHILD_SPEED = new AttributeModifier(
        UUID.fromString("4915584c-8b56-44c0-89a7-8cd0c0b71747"), "Shoggoth juvenile speed", 0.3D, 1)
        .setSaved(false);

    private final ShoggothPart head;
    private final ShoggothPart body;
    private final Entity[] parts;
    private int foodLevel;

    public DarkerLesserShoggothEntity(World world) {
      super(world);
      setSize(ADULT_WIDTH, ADULT_HEIGHT);
      head = new ShoggothPart(this, "head");
      body = new ShoggothPart(this, "body");
      parts = new Entity[] {head, body};
      updateParts();
    }

    @Override
    protected void entityInit() {
      super.entityInit();
      dataManager.register(CHILD, false);
      dataManager.register(CLIMBING, false);
    }

    @Override
    protected void initEntityAI() {
      tasks.addTask(0, new EntityAISwimming(this));
      tasks.addTask(2, new EntityAIDarkerShoggothAttack(this));
      tasks.addTask(3, new EntityAIFleeSun(this, 0.35D));
      tasks.addTask(4, new EntityAIMoveTowardsRestriction(this, 0.35D));
      tasks.addTask(5, new EntityAIWander(this, 0.35D));
      tasks.addTask(7, new EntityAILookIdle(this));
      tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
      tasks.addTask(7, new EntityAIWatchClosest(this, EntityZombie.class, 8.0F));
      tasks.addTask(7, new EntityAIWatchClosest(this, EntitySkeleton.class, 8.0F));
      tasks.addTask(7, new EntityAIWatchClosest(this, DarkerLesserShoggothEntity.class, 8.0F));
      DarkerShoggothCompat.addWatchGoals(this, tasks);
      EntityAIBase worship = DarkerShoggothCompat.createWorshipGoal(this);
      if (worship != null) {
        tasks.addTask(9, worship);
      }

      targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
      targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityLivingBase.class, 20, true, false,
          target -> target != null && DarkerShoggothCompat.isPrey(target)));
      targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true, false));
      targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityZombie.class, 10, true, false,
          target -> !(target instanceof EntityZombieVillager)));
      targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntitySkeleton.class, true, false));
    }

    @Override
    protected void applyEntityAttributes() {
      super.applyEntityAttributes();
      getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.2D);
      getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(adultHealth());
      getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(adultDamage());
    }

    private static double adultHealth() {
      return DarkerShoggothCompat.hardcore() ? 200.0D : 100.0D;
    }

    private static double adultDamage() {
      return DarkerShoggothCompat.hardcore() ? 16.0D : 8.0D;
    }

    @Override
    protected PathNavigate createNavigator(World world) {
      return new PathNavigateClimber(this, world);
    }

    @Override
    public boolean isOnLadder() {
      return dataManager.get(CLIMBING);
    }

    @Override
    public boolean canBreatheUnderwater() {
      return true;
    }

    @Override
    public boolean isPushedByWater() {
      return false;
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
    }

    @Override
    public boolean isChild() {
      return dataManager.get(CHILD);
    }

    public void setChild(boolean child) {
      boolean changed = child != isChild();
      dataManager.set(CHILD, child);
      if (changed && !world.isRemote) {
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(adultHealth() * (child ? 0.5D : 1.0D));
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(adultDamage() * (child ? 0.5D : 1.0D));
        updateChildSpeed();
        setHealth(getMaxHealth());
      }
    }

    private void updateChildSpeed() {
      IAttributeInstance speed = getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
      speed.removeModifier(CHILD_SPEED);
      if (isChild()) {
        speed.applyModifier(CHILD_SPEED);
      }
    }

    private void updateBodySize() {
      float scale = isChild() ? 0.5F : 1.0F;
      setSize(ADULT_WIDTH * scale, ADULT_HEIGHT * scale);
      updateParts();
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
      super.notifyDataManagerChange(key);
      if (CHILD.equals(key) && parts != null) {
        updateBodySize();
      }
    }

    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, IEntityLivingData group) {
      IEntityLivingData data = super.onInitialSpawn(difficulty, group);
      if (data == null) {
        data = new SpawnGroup(rand.nextFloat() < ForgeModContainer.zombieBabyChance);
      }
      if (data instanceof SpawnGroup) {
        setChild(((SpawnGroup) data).child);
      }
      return data;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
      super.writeEntityToNBT(compound);
      compound.setBoolean("IsBaby", isChild());
      compound.setInteger("FoodLevel", foodLevel);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
      super.readEntityFromNBT(compound);
      dataManager.set(CHILD, compound.getBoolean("IsBaby"));
      updateBodySize();
      foodLevel = Math.max(0, compound.getInteger("FoodLevel"));

      if (!world.isRemote) {
        if (!compound.hasKey("FoodLevel")) {
          migrateAttributeDefault(SharedMonsterAttributes.ARMOR, 10.0D, 0.0D);
          migrateAttributeDefault(SharedMonsterAttributes.MOVEMENT_SPEED, 0.5D,
              SharedMonsterAttributes.MOVEMENT_SPEED.getDefaultValue());
          migrateAttributeDefault(SharedMonsterAttributes.MAX_HEALTH, 150.0D, adultHealth());
          migrateAttributeDefault(SharedMonsterAttributes.ATTACK_DAMAGE, 12.0D, adultDamage());
          migrateAttributeDefault(SharedMonsterAttributes.KNOCKBACK_RESISTANCE, 0.0D, 0.2D);
          setHealth(Math.min(getHealth(), getMaxHealth()));
        }
        updateChildSpeed();
      }
    }

    private void migrateAttributeDefault(IAttribute attribute, double oldValue, double newValue) {
      IAttributeInstance instance = getEntityAttribute(attribute);
      if (instance.getBaseValue() == oldValue) {
        instance.setBaseValue(newValue);
      }
    }

    public int getFoodLevel() {
      return foodLevel;
    }

    @Override
    public void onKillEntity(EntityLivingBase target) {
      super.onKillEntity(target);
      if (!world.isRemote && DarkerShoggothCompat.isPrey(target)) {
        foodLevel += MathHelper.ceil(target.width * target.height * 4.0F);
        playShoggothSound("consume", getSoundVolume(), getSoundPitch());
      }
    }

    @Override
    public void onLivingUpdate() {
      super.onLivingUpdate();
      if (isInWater()) {
        Vec3d look = getLookVec();
        motionX += look.x * 0.005D;
        motionY += look.y * 0.005D;
        motionZ += look.z * 0.005D;
      }
      updateParts();
      if (world.isRemote || !isEntityAlive()) {
        return;
      }

      dataManager.set(CLIMBING, collidedHorizontally);
      if (ticksExisted % 20 == 0 && foodLevel >= FOOD_TO_GROW_OR_BREED) {
        if (isChild()) {
          setChild(false);
          foodLevel -= FOOD_TO_GROW_OR_BREED;
        } else if (spawnChild()) {
          foodLevel -= FOOD_TO_GROW_OR_BREED;
        }
      }

      if (DarkerShoggothCompat.leavesOoze()) {
        leaveOoze();
      }
      if (ticksExisted % 40 == 0 && DarkerShoggothCompat.consumesItems()) {
        consumeDroppedItems();
      }
    }

    private boolean spawnChild() {
      DarkerLesserShoggothEntity child = new DarkerLesserShoggothEntity(world);
      child.copyLocationAndAnglesFrom(this);
      child.onInitialSpawn(world.getDifficultyForLocation(getPosition()), null);
      child.setChild(true);
      if (!world.spawnEntity(child)) {
        return false;
      }

      playShoggothSound("birth", 1.0F, getSoundPitch());
      EntityLivingBase target = getAttackTarget();
      if (target != null && target.isEntityAlive() && rand.nextInt(3) == 0) {
        EntityThrowable projectile = shootAcid(target, 0.8F, 8.0F);
        if (projectile != null) {
          child.startRiding(projectile, true);
        }
      }
      return true;
    }

    private void leaveOoze() {
      BlockPos pos = new BlockPos(posX - 0.25D, posY, posZ - 0.25D);
      leaveOozeAt(pos);
      if (!isChild()) {
        leaveOozeAt(pos.west());
        leaveOozeAt(pos.north());
        leaveOozeAt(pos.west().north());
      }
    }

    private void leaveOozeAt(BlockPos pos) {
      DarkerShoggothCompat.placeOoze(world, pos, ticksExisted % 10 == 0 && rand.nextInt(5) == 0);
    }

    private void consumeDroppedItems() {
      for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, getEntityBoundingBox(), Entity::isEntityAlive)) {
        ItemStack stack = item.getItem();
        if (stack.getItem() instanceof ItemFood) {
          foodLevel += stack.getCount();
          playShoggothSound("consume", getSoundVolume(), getSoundPitch());
        } else {
          playSound(SoundEvents.ENTITY_ITEM_BREAK, getSoundVolume(), 1.0F);
        }
        item.setDead();
      }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
      boolean hit = super.attackEntityAsMob(target);
      if (hit && target instanceof EntityLivingBase) {
        DarkerShoggothCompat.applyCoraliumPlague((EntityLivingBase) target);
      }
      if (DarkerShoggothCompat.hardcore() && target instanceof EntityPlayer) {
        target.attackEntityFrom(DamageSource.causeMobDamage(this).setDamageBypassesArmor().setDamageIsAbsolute(),
            3.0F * (float) Math.max(1.0D, DarkerShoggothCompat.damageAmplifier()));
      }
      return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
      if (source.isProjectile() && DarkerShoggothCompat.projectileImmune()) {
        playSound(SoundEvents.ENTITY_SLIME_JUMP, getSoundVolume(), getSoundPitch() / 0.8F);
        return false;
      }
      if (source == DamageSource.CACTUS || DarkerShoggothCompat.isRadiationDamage(source)
          || DarkerShoggothCompat.isNativeAcid(source)) {
        return false;
      }
      if (source == DamageSource.IN_WALL) {
        if (DarkerShoggothCompat.isMonolith(world, getPosition())
            || !ForgeEventFactory.getMobGriefingEvent(world, this)) {
          return false;
        }
        sprayAcid(true);
      }
      return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
      return effect.getPotion() != MobEffects.POISON && super.isPotionApplicable(effect);
    }

    void sprayAcidAt(Entity target) {
      shootAcid(target, 1.0F, 12.0F);
    }

    private EntityThrowable shootAcid(Entity target, float speed, float spread) {
      EntityThrowable projectile = DarkerShoggothCompat.createAcidProjectile(world, this);
      if (projectile == null) {
        projectile = new DarkerLesserShoggothProjectileEntity(world, this);
      }
      double dx = target.posX - projectile.posX;
      double dy = target.posY + target.getEyeHeight() - projectile.posY - 1.1D;
      double dz = target.posZ - projectile.posZ;
      projectile.shoot(dx, dy + MathHelper.sqrt(dx * dx + dz * dz) * 0.2F, dz, speed, spread);
      if (!world.spawnEntity(projectile)) {
        return null;
      }
      playShoggothSound("shoot", 1.0F, 1.0F / (rand.nextFloat() * 0.4F + 0.8F));
      return projectile;
    }

    void sprayAcid(boolean upward) {
      if (world.isRemote) {
        return;
      }
      AxisAlignedBB area = getEntityBoundingBox().grow(1.0D, 0.0D, 1.0D);
      world.setEntityState(this, (byte) 23);
      for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, area,
          living -> living != null && living.isEntityAlive() && living != this
              && !(living instanceof DarkerLesserShoggothEntity) && !DarkerShoggothCompat.isNativeShoggoth(living))) {
        DarkerShoggothCompat.damageWithAcid(this, target);
      }
      if (!ForgeEventFactory.getMobGriefingEvent(world, this)) {
        return;
      }
      int floor = MathHelper.floor(upward ? area.maxY : area.minY);
      for (BlockPos pos : BlockPos.getAllInBox(
          new BlockPos(MathHelper.floor(area.minX), upward ? floor : floor - 1, MathHelper.floor(area.minZ)),
          new BlockPos(MathHelper.floor(area.maxX), upward ? floor + 1 : floor, MathHelper.floor(area.maxZ)))) {
        DarkerShoggothCompat.dissolveBlock(world, pos, this);
      }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleStatusUpdate(byte id) {
      if (id != 23) {
        super.handleStatusUpdate(id);
        return;
      }
      Vec3d direction = getLookVec();
      for (int i = 0; i < 24; i++) {
        world.spawnParticle(EnumParticleTypes.SLIME, posX + rand.nextDouble() - 0.5D,
            posY + rand.nextDouble() * height, posZ + rand.nextDouble() - 0.5D,
            direction.x + rand.nextGaussian() * 0.2D, direction.y + rand.nextGaussian() * 0.2D,
            direction.z + rand.nextGaussian() * 0.2D);
      }
    }

    private void updateParts() {
      float scale = isChild() ? 0.5F : 1.0F;
      double yaw = Math.toRadians(rotationYaw);
      double dx = Math.sin(yaw) * 0.5D * scale;
      double dz = Math.cos(yaw) * 0.5D * scale;
      body.update(ADULT_WIDTH * scale, 2.2F * scale, posX + dx, posY, posZ - dz);
      head.update(1.6F * scale, 1.2F * scale, posX - dx, posY + 1.5D * scale, posZ + dz);
    }

    @Override
    public World getWorld() {
      return world;
    }

    @Override
    public Entity[] getParts() {
      return parts;
    }

    @Override
    public boolean attackEntityFromPart(MultiPartEntityPart part, DamageSource source, float amount) {
      return attackEntityFrom(source, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() {
      return DarkerShoggothCompat.sound("ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
      return DarkerShoggothCompat.sound("hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
      return DarkerShoggothCompat.sound("death");
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
      playShoggothSound("step", 0.15F, 1.0F);
    }

    private void playShoggothSound(String action, float volume, float pitch) {
      SoundEvent sound = DarkerShoggothCompat.sound(action);
      if (sound != null) {
        playSound(sound, volume, pitch);
      }
    }

    @Override
    protected ResourceLocation getLootTable() {
      return LOOT_TABLE;
    }

    private static final class SpawnGroup implements IEntityLivingData {
      private final boolean child;

      private SpawnGroup(boolean child) {
        this.child = child;
      }
    }
  }

  private static final class ShoggothPart extends MultiPartEntityPart {
    ShoggothPart(IEntityMultiPart parent, String name) {
      super(parent, name, 1.0F, 1.0F);
    }

    void update(float width, float height, double x, double y, double z) {
      super.onUpdate();
      setSize(width, height);
      setPosition(x, y, z);
    }
  }

  public static class DarkerLesserShoggothProjectileEntity extends EntityThrowable {
    private float damage = 6.0F;

    public DarkerLesserShoggothProjectileEntity(World world) {
      super(world);
    }

    public DarkerLesserShoggothProjectileEntity(World worldIn, double x, double y, double z) {
      super(worldIn, x, y, z);
    }

    public DarkerLesserShoggothProjectileEntity(World worldIn, EntityLivingBase shooter) {
      super(worldIn, shooter);
      damage = shooter.isChild() ? 3.0F : 6.0F;
      ignoreEntity = shooter;
    }

    @Override
    protected void onImpact(RayTraceResult hit) {
      if (world.isRemote || hit.entityHit instanceof ShoggothPart) {
        return;
      }
      EntityLivingBase shooter = getThrower();
      Entity victim = hit.entityHit;
      if ((victim != null && victim == shooter) || victim instanceof DarkerLesserShoggothEntity) {
        return;
      }
      if (victim instanceof EntityLivingBase) {
        if (victim.attackEntityFrom(DamageSource.causeThrownDamage(this, shooter), damage)) {
          for (ItemStack armor : ((EntityLivingBase) victim).getArmorInventoryList()) {
            armor.damageItem(2, (EntityLivingBase) victim);
          }
        }
      } else if (hit.typeOfHit == RayTraceResult.Type.BLOCK
          && ForgeEventFactory.getMobGriefingEvent(world, shooter == null ? this : shooter)) {
        DarkerShoggothCompat.dissolveBlock(world, hit.getBlockPos(), shooter == null ? this : shooter);
      }
      for (Entity passenger : getPassengers()) {
        passenger.setPosition(posX, posY, posZ);
        passenger.motionY = 0.5D;
      }
      setDead();
    }

    @Override
    public void onUpdate() {
      if (world.isRemote) {
        for (int i = 0; i < 4; i++) {
          world.spawnParticle(EnumParticleTypes.SLIME, posX + rand.nextDouble() * 0.6D - 0.3D,
              posY - 0.5D, posZ + rand.nextDouble() * 0.6D - 0.3D, 0.0D, 0.0D, 0.0D);
        }
      }
      super.onUpdate();
      if (!world.isRemote && (inGround || ticksExisted >= 200)) {
        setDead();
      }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
      super.writeEntityToNBT(compound);
      compound.setFloat("AcidDamage", damage);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
      super.readEntityFromNBT(compound);
      if (compound.hasKey("AcidDamage")) {
        damage = compound.getFloat("AcidDamage");
      }
    }
  }

  public static class ModelLesserShoggoth extends ModelBase {
    public ModelRenderer headJoint;

    public ModelRenderer bodyBase;

    public ModelRenderer headJointChild;

    public ModelRenderer headJointChildChild;

    public ModelRenderer headJointChildChild_1;

    public ModelRenderer headJointChildChild_2;

    public ModelRenderer headJointChildChild_3;

    public ModelRenderer headJointChildChild_4;

    public ModelRenderer headJointChildChild_5;

    public ModelRenderer headJointChildChild_6;

    public ModelRenderer headJointChildChild_7;

    public ModelRenderer headJointChildChild_8;

    public ModelRenderer headJointChildChild_9;

    public ModelRenderer headJointChildChild_10;

    public ModelRenderer headJointChildChildChild;

    public ModelRenderer headJointChildChildChild_1;

    public ModelRenderer headJointChildChildChild_2;

    public ModelRenderer headJointChildChildChild_3;

    public ModelRenderer headJointChildChildChild_4;

    public ModelRenderer headJointChildChildChild_5;

    public ModelRenderer headJointChildChildChild_6;

    public ModelRenderer headJointChildChildChild_7;

    public ModelRenderer headJointChildChildChild_8;

    public ModelRenderer headJointChildChildChild_9;

    public ModelRenderer headJointChildChildChild_10;

    public ModelRenderer headJointChildChildChildChild;

    public ModelRenderer headJointChildChildChildChild_1;

    public ModelRenderer headJointChildChildChild_11;

    public ModelRenderer headJointChildChildChild_12;

    public ModelRenderer headJointChildChildChild_13;

    public ModelRenderer headJointChildChildChild_14;

    public ModelRenderer headJointChildChildChild_15;

    public ModelRenderer headJointChildChildChild_16;

    public ModelRenderer headJointChildChildChild_17;

    public ModelRenderer headJointChildChildChild_18;

    public ModelRenderer headJointChildChildChild_19;

    public ModelRenderer headJointChildChildChildChild_2;

    public ModelRenderer headJointChildChildChildChild_3;

    public ModelRenderer headJointChildChildChild_20;

    public ModelRenderer headJointChildChildChild_21;

    public ModelRenderer headJointChildChildChild_22;

    public ModelRenderer headJointChildChildChild_23;

    public ModelRenderer headJointChildChildChild_24;

    public ModelRenderer headJointChildChildChild_25;

    public ModelRenderer headJointChildChildChild_26;

    public ModelRenderer headJointChildChildChild_27;

    public ModelRenderer headJointChildChildChild_28;

    public ModelRenderer headJointChildChildChild_29;

    public ModelRenderer headJointChildChildChildChild_4;

    public ModelRenderer headJointChildChildChildChild_5;

    public ModelRenderer bodyBaseChild;

    public ModelRenderer bodyBaseChild_1;

    public ModelRenderer bodyBaseChild_2;

    public ModelRenderer bodyBaseChild_3;

    public ModelRenderer bodyBaseChild_4;

    public ModelRenderer bodyBaseChild_5;

    public ModelRenderer bodyBaseChild_6;

    public ModelRenderer bodyBaseChild_7;

    public ModelRenderer bodyBaseChild_8;

    public ModelRenderer bodyBaseChild_9;

    public ModelRenderer bodyBaseChildChild;

    public ModelRenderer bodyBaseChildChildChild;

    public ModelRenderer bodyBaseChildChildChild_1;

    public ModelRenderer bodyBaseChildChildChildChild;

    public ModelRenderer bodyBaseChildChildChildChildChild;

    public ModelRenderer bodyBaseChildChild_1;

    public ModelRenderer bodyBaseChildChild_2;

    public ModelRenderer bodyBaseChildChildChild_2;

    public ModelRenderer bodyBaseChildChild_3;

    public ModelRenderer bodyBaseChildChild_4;

    public ModelRenderer bodyBaseChildChild_5;

    public ModelRenderer bodyBaseChildChild_6;

    public ModelRenderer bodyBaseChildChild_7;

    public ModelRenderer bodyBaseChildChild_8;

    public ModelRenderer bodyBaseChildChild_9;

    public ModelRenderer bodyBaseChildChild_10;

    public ModelRenderer bodyBaseChildChild_11;

    public ModelRenderer bodyBaseChildChild_12;

    public ModelRenderer bodyBaseChildChild_13;

    public ModelRenderer bodyBaseChildChild_14;

    public ModelRenderer bodyBaseChildChild_15;

    public ModelRenderer bodyBaseChildChild_16;

    public ModelRenderer bodyBaseChildChild_17;

    public ModelRenderer bodyBaseChildChild_18;

    public ModelRenderer bodyBaseChildChild_19;

    public ModelRenderer bodyBaseChildChildChild_3;

    public ModelRenderer bodyBaseChildChildChild_4;

    public ModelRenderer bodyBaseChildChildChildChild_1;

    public ModelRenderer bodyBaseChildChildChild_5;

    public ModelRenderer bodyBaseChildChildChild_6;

    public ModelRenderer bodyBaseChildChildChild_7;

    public ModelRenderer bodyBaseChildChildChild_8;

    public ModelRenderer bodyBaseChildChildChildChild_2;

    public ModelRenderer bodyBaseChildChildChildChildChild_1;

    public ModelRenderer bodyBaseChildChildChildChildChild_2;

    public ModelRenderer bodyBaseChildChildChild_9;

    public ModelRenderer bodyBaseChildChildChildChild_3;

    public ModelRenderer bodyBaseChildChildChild_10;

    public ModelRenderer bodyBaseChildChildChild_11;

    public ModelRenderer bodyBaseChildChildChildChild_4;

    public ModelRenderer bodyBaseChildChildChildChild_5;

    public ModelRenderer bodyBaseChildChildChildChild_6;

    public ModelRenderer bodyBaseChildChildChildChildChild_3;

    public ModelRenderer bodyBaseChildChildChild_12;

    public ModelRenderer bodyBaseChildChildChildChild_7;

    public ModelRenderer bodyBaseChildChildChild_13;

    public ModelRenderer bodyBaseChildChildChild_14;

    public ModelRenderer bodyBaseChildChildChildChild_8;

    public ModelRenderer bodyBaseChildChildChild_15;

    public ModelRenderer bodyBaseChildChildChildChild_9;

    public ModelRenderer bodyBaseChildChildChild_16;

    public ModelRenderer bodyBaseChildChildChild_17;

    public ModelRenderer bodyBaseChildChildChildChild_10;

    public ModelRenderer bodyBaseChildChildChild_18;

    public ModelRenderer bodyBaseChildChildChildChild_11;

    public ModelRenderer bodyBaseChildChildChild_19;

    public ModelRenderer bodyBaseChildChildChildChild_12;

    public ModelRenderer bodyBaseChildChild_20;

    public ModelRenderer bodyBaseChildChildChild_20;

    public ModelRenderer bodyBaseChildChild_21;

    public ModelRenderer bodyBaseChildChild_22;

    public ModelRenderer bodyBaseChildChildChild_21;

    public ModelRenderer bodyBaseChildChildChild_22;

    public ModelRenderer bodyBaseChildChild_23;

    public ModelRenderer bodyBaseChildChildChild_23;

    public ModelRenderer bodyBaseChildChildChildChild_13;

    public ModelRenderer bodyBaseChildChildChildChild_14;

    public ModelRenderer bodyBaseChildChildChildChildChild_4;

    public ModelRenderer bodyBaseChildChildChildChildChild_5;

    public ModelRenderer bodyBaseChildChild_24;

    public ModelRenderer bodyBaseChildChild_25;

    public ModelRenderer bodyBaseChildChildChild_24;

    public ModelRenderer bodyBaseChildChild_26;

    public ModelRenderer bodyBaseChildChildChild_25;

    public ModelRenderer bodyBaseChildChildChild_26;

    public ModelRenderer bodyBaseChildChildChildChild_15;

    public ModelRenderer bodyBaseChildChildChildChildChild_6;

    public ModelRenderer bodyBaseChildChildChildChildChild_7;

    public ModelRenderer bodyBaseChildChild_27;

    public ModelRenderer bodyBaseChildChildChild_27;

    public ModelRenderer bodyBaseChildChildChildChild_16;

    public ModelRenderer bodyBaseChildChildChildChild_17;

    public ModelRenderer bodyBaseChildChildChildChildChild_8;

    public ModelRenderer bodyBaseChildChild_28;

    public ModelRenderer bodyBaseChildChild_29;

    public ModelRenderer bodyBaseChildChildChild_28;

    public ModelRenderer bodyBaseChildChildChild_29;

    public ModelRenderer bodyBaseChildChildChildChild_18;

    public ModelRenderer bodyBaseChildChildChildChild_19;

    public ModelRenderer bodyBaseChildChildChildChildChild_9;

    public ModelLesserShoggoth() {
      this.textureWidth = 128;
      this.textureHeight = 128;
      this.headJointChildChildChild_21 = new ModelRenderer(this, 79, 10);
      this.headJointChildChildChild_21.mirror = true;
      this.headJointChildChildChild_21.setRotationPoint(0.0F, -5.0F, 0.0F);
      this.headJointChildChildChild_21.addBox(-3.5F, -0.7F, -2.9F, 7, 5, 2, 0.0F);
      this.bodyBaseChild_4 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChild_4.mirror = true;
      this.bodyBaseChild_4.setRotationPoint(-4.2F, 10.0F, -3.5F);
      this.bodyBaseChild_4.addBox(-2.0F, -2.0F, 0.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChild_4, 0.0F, -0.9F, 0.0F);
      this.bodyBaseChildChildChildChild_4 = new ModelRenderer(this, 93, 97);
      this.bodyBaseChildChildChildChild_4.mirror = true;
      this.bodyBaseChildChildChildChild_4.setRotationPoint(0.0F, 0.0F, -7.0F);
      this.bodyBaseChildChildChildChild_4.addBox(-1.5F, -1.5F, -8.0F, 3, 3, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_4, 0.17453292F, -0.042500004F, 0.0F);
      this.bodyBaseChildChildChildChildChild_9 = new ModelRenderer(this, 0, 113);
      this.bodyBaseChildChildChildChildChild_9.setRotationPoint(0.0F, 0.4F, 8.9F);
      this.bodyBaseChildChildChildChildChild_9.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 10, 0.0F);
      this.headJointChildChild_8 = new ModelRenderer(this, 61, 30);
      this.headJointChildChild_8.setRotationPoint(3.4F, -7.7F, 6.0F);
      this.headJointChildChild_8.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.headJointChildChildChild_27 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_27.setRotationPoint(2.2F, -5.5F, -0.4F);
      this.headJointChildChildChild_27.addBox(-0.5F, -0.5F, -3.0F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_27, -0.41887903F, 0.08726646F, 0.7853982F);
      this.bodyBaseChildChild_11 = new ModelRenderer(this, 94, 98);
      this.bodyBaseChildChild_11.mirror = true;
      this.bodyBaseChildChild_11.setRotationPoint(-5.4F, -0.7F, 5.8F);
      this.bodyBaseChildChild_11.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 7, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_11, -0.9330383F, 0.0F, 0.0F);
      this.headJointChildChildChild_16 = new ModelRenderer(this, 105, 17);
      this.headJointChildChildChild_16.mirror = true;
      this.headJointChildChildChild_16.setRotationPoint(-3.4F, -5.5F, -0.7F);
      this.headJointChildChildChild_16.addBox(-0.5F, -0.5F, -3.7F, 1, 1, 5, 0.0F);
      setRotateAngle(this.headJointChildChildChild_16, -0.31415927F, -0.27925268F, -0.7853982F);
      this.bodyBaseChildChildChildChild_3 = new ModelRenderer(this, 16, 114);
      this.bodyBaseChildChildChildChild_3.mirror = true;
      this.bodyBaseChildChildChildChild_3.setRotationPoint(0.0F, 0.0F, 6.6F);
      this.bodyBaseChildChildChildChild_3.addBox(-0.5F, -0.5F, 0.0F, 1, 1, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_3, -0.53962636F, 0.0F, 0.0F);
      this.bodyBaseChild_2 = new ModelRenderer(this, 0, 31);
      this.bodyBaseChild_2.setRotationPoint(0.0F, 3.6F, 4.4F);
      this.bodyBaseChild_2.addBox(-6.5F, -16.0F, -7.0F, 13, 18, 14, 0.0F);
      setRotateAngle(this.bodyBaseChild_2, 0.7853982F, 0.0F, 0.0F);
      this.bodyBaseChildChild_16 = new ModelRenderer(this, 6, 119);
      this.bodyBaseChildChild_16.setRotationPoint(4.8F, -7.8F, -6.6F);
      this.bodyBaseChildChild_16.addBox(-1.0F, -1.0F, -4.0F, 2, 2, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_16, 0.13962634F, -0.35F, 0.0F);
      this.bodyBaseChildChildChildChild_6 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChildChildChild_6.setRotationPoint(-1.6F, -1.9F, -5.1F);
      this.bodyBaseChildChildChildChild_6.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChild_6 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChild_6.setRotationPoint(4.2F, 10.0F, -3.5F);
      this.bodyBaseChild_6.addBox(-2.0F, -2.0F, 0.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChild_6, 0.0F, 0.9F, 0.0F);
      this.bodyBaseChildChildChild_26 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChildChildChild_26.setRotationPoint(0.0F, 0.4F, 7.5F);
      this.bodyBaseChildChildChild_26.addBox(-2.0F, -2.0F, 0.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_26, 0.0F, -0.034999967F, 0.0F);
      this.headJointChildChildChild_24 = new ModelRenderer(this, 59, 11);
      this.headJointChildChildChild_24.mirror = true;
      this.headJointChildChildChild_24.setRotationPoint(0.0F, -1.3F, -3.5F);
      this.headJointChildChildChild_24.addBox(-3.5F, -4.0F, -0.5F, 7, 5, 1, 0.0F);
      setRotateAngle(this.headJointChildChildChild_24, 1.1617994F, 0.0F, 0.0F);
      this.bodyBaseChildChildChild_3 = new ModelRenderer(this, 17, 115);
      this.bodyBaseChildChildChild_3.setRotationPoint(0.0F, 0.0F, -3.8F);
      this.bodyBaseChildChildChild_3.addBox(-0.5F, -0.5F, -4.0F, 1, 1, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_3, 0.31415927F, -0.12F, 0.0F);
      this.bodyBaseChildChildChildChildChild_4 = new ModelRenderer(this, 0, 113);
      this.bodyBaseChildChildChildChildChild_4.mirror = true;
      this.bodyBaseChildChildChildChildChild_4.setRotationPoint(0.0F, 0.4F, 8.9F);
      this.bodyBaseChildChildChildChildChild_4.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 10, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChildChild_4, 0.0F, 0.05624998F, 0.0F);
      this.headJointChildChild = new ModelRenderer(this, 59, 0);
      this.headJointChildChild.setRotationPoint(0.0F, -15.3F, 0.3F);
      this.headJointChildChild.addBox(-4.0F, -6.0F, -1.0F, 8, 6, 2, 0.0F);
      setRotateAngle(this.headJointChildChild, 0.049999997F, 0.0F, 0.0F);
      this.headJoint = new ModelRenderer(this, 0, 0);
      this.headJoint.setRotationPoint(0.0F, 1.6F, -4.0F);
      this.headJoint.addBox(-0.5F, -0.5F, -0.5F, 1, 1, 1, 0.0F);
      this.bodyBaseChildChildChild_23 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChildChildChild_23.mirror = true;
      this.bodyBaseChildChildChild_23.setRotationPoint(0.0F, 0.4F, 7.5F);
      this.bodyBaseChildChildChild_23.addBox(-2.0F, -2.0F, 0.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_23, 0.13962634F, 0.0124999955F, 0.0F);
      this.headJointChildChildChild_5 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_5.setRotationPoint(0.4F, -5.5F, -0.5F);
      this.headJointChildChildChild_5.addBox(-0.5F, -0.5F, -3.0F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_5, -0.31415927F, 0.27925268F, 0.7853982F);
      this.bodyBaseChildChildChild_19 = new ModelRenderer(this, 5, 118);
      this.bodyBaseChildChildChild_19.mirror = true;
      this.bodyBaseChildChildChild_19.setRotationPoint(0.0F, 0.0F, 5.2F);
      this.bodyBaseChildChildChild_19.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_19, -0.5443461F, 0.0F, 0.0F);
      this.headJointChildChild_9 = new ModelRenderer(this, 75, 30);
      this.headJointChildChild_9.setRotationPoint(4.8F, -16.8F, 2.7F);
      this.headJointChildChild_9.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChild_21 = new ModelRenderer(this, 92, 96);
      this.bodyBaseChildChild_21.mirror = true;
      this.bodyBaseChildChild_21.setRotationPoint(0.0F, 0.4F, 7.2F);
      this.bodyBaseChildChild_21.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_21, 0.0F, 0.35000014F, 0.0F);
      this.bodyBaseChildChild_13 = new ModelRenderer(this, 6, 119);
      this.bodyBaseChildChild_13.mirror = true;
      this.bodyBaseChildChild_13.setRotationPoint(-1.5F, -6.0F, -6.7F);
      this.bodyBaseChildChild_13.addBox(-1.0F, -1.0F, -4.0F, 2, 2, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_13, 0.27925268F, 0.03F, 0.0F);
      this.bodyBaseChildChildChild = new ModelRenderer(this, 63, 96);
      this.bodyBaseChildChildChild.setRotationPoint(0.0F, 0.4F, 7.5F);
      this.bodyBaseChildChildChild.addBox(-2.0F, -2.0F, 0.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild, 0.13962634F, -0.0124999955F, 0.0F);
      this.bodyBaseChildChild_25 = new ModelRenderer(this, 66, 99);
      this.bodyBaseChildChild_25.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.bodyBaseChildChild_25.addBox(-2.0F, -2.0F, -3.5F, 4, 4, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_25, 0.0F, 0.7853982F, 0.0F);
      this.bodyBaseChildChild = new ModelRenderer(this, 34, 96);
      this.bodyBaseChildChild.setRotationPoint(0.0F, 0.4F, 9.5F);
      this.bodyBaseChildChild.addBox(-2.5F, -2.5F, 0.0F, 5, 5, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild, 0.0F, 0.050000004F, 0.0F);
      this.bodyBaseChildChildChild_7 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChild_7.setRotationPoint(2.6F, 1.1F, -7.6F);
      this.bodyBaseChildChildChild_7.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChild_1 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChildChild_1.setRotationPoint(0.8F, -2.8F, 3.8F);
      this.bodyBaseChildChildChild_1.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChildChildChild_28 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChildChildChild_28.setRotationPoint(0.0F, 0.4F, 7.5F);
      this.bodyBaseChildChildChild_28.addBox(-2.0F, -2.0F, 0.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_28, 0.27925268F, 0.0F, 0.0F);
      this.bodyBaseChildChildChild_11 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChildChild_11.setRotationPoint(-2.6F, 1.7F, -3.4F);
      this.bodyBaseChildChildChild_11.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChildChildChild_20 = new ModelRenderer(this, 1, 114);
      this.bodyBaseChildChildChild_20.mirror = true;
      this.bodyBaseChildChildChild_20.setRotationPoint(0.0F, 0.0F, -7.2F);
      this.bodyBaseChildChildChild_20.addBox(-1.0F, -1.0F, -9.0F, 2, 2, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_20, 0.4537856F, -0.057500057F, 0.0F);
      this.headJointChildChildChild_19 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_19.setRotationPoint(-3.4F, -3.4F, -0.4F);
      this.headJointChildChildChild_19.addBox(-0.5F, -0.5F, -2.9F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_19, 0.19198622F, -0.19198622F, 0.87266463F);
      this.headJointChildChildChild_22 = new ModelRenderer(this, 105, 17);
      this.headJointChildChildChild_22.mirror = true;
      this.headJointChildChildChild_22.setRotationPoint(3.4F, -5.1F, -0.4F);
      this.headJointChildChildChild_22.addBox(-0.5F, -0.5F, -3.8F, 1, 1, 5, 0.0F);
      setRotateAngle(this.headJointChildChildChild_22, 0.08726646F, -0.31415927F, 0.5235988F);
      this.bodyBaseChildChildChildChildChild_8 = new ModelRenderer(this, 0, 113);
      this.bodyBaseChildChildChildChildChild_8.mirror = true;
      this.bodyBaseChildChildChildChildChild_8.setRotationPoint(0.0F, 0.4F, 8.9F);
      this.bodyBaseChildChildChildChildChild_8.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 10, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChildChild_8, 0.0F, 0.33414987F, 0.0F);
      this.bodyBaseChildChild_18 = new ModelRenderer(this, 96, 100);
      this.bodyBaseChildChild_18.mirror = true;
      this.bodyBaseChildChild_18.setRotationPoint(-3.5F, -10.4F, -6.8F);
      this.bodyBaseChildChild_18.addBox(-1.5F, -1.5F, -5.0F, 3, 3, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_18, 0.05235988F, 0.0F, 0.0F);
      this.bodyBaseChildChildChild_29 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChild_29.setRotationPoint(-2.0F, -2.5F, 3.8F);
      this.bodyBaseChildChildChild_29.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.headJointChildChildChild_28 = new ModelRenderer(this, 75, 30);
      this.headJointChildChildChild_28.setRotationPoint(-1.8F, -3.0F, 3.5F);
      this.headJointChildChildChild_28.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChildChildChild_5 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChildChildChild_5.setRotationPoint(-0.1F, -1.8F, 3.8F);
      this.bodyBaseChildChildChildChildChild_5.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChild_12 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChild_12.setRotationPoint(-6.7F, -13.3F, 3.9F);
      this.bodyBaseChildChild_12.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChildChildChildChild_5 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChildChild_5.setRotationPoint(2.0F, 1.1F, -8.2F);
      this.bodyBaseChildChildChildChild_5.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChild_25 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChild_25.setRotationPoint(2.1F, -2.5F, 3.5F);
      this.bodyBaseChildChildChild_25.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.headJointChildChildChild_18 = new ModelRenderer(this, 105, 17);
      this.headJointChildChildChild_18.mirror = true;
      this.headJointChildChildChild_18.setRotationPoint(-1.6F, -5.5F, -0.6F);
      this.headJointChildChildChild_18.addBox(-0.5F, -0.5F, -4.7F, 1, 1, 5, 0.0F);
      setRotateAngle(this.headJointChildChildChild_18, -0.31415927F, -0.27925268F, -0.7853982F);
      this.bodyBaseChildChildChild_8 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChild_8.setRotationPoint(2.6F, -2.0F, -3.8F);
      this.bodyBaseChildChildChild_8.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChild_21 = new ModelRenderer(this, 0, 113);
      this.bodyBaseChildChildChild_21.mirror = true;
      this.bodyBaseChildChildChild_21.setRotationPoint(0.0F, 0.4F, 8.6F);
      this.bodyBaseChildChildChild_21.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 10, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_21, 0.0F, 0.31250024F, 0.0F);
      this.headJointChildChildChild_25 = new ModelRenderer(this, 75, 30);
      this.headJointChildChildChild_25.setRotationPoint(3.3F, -4.8F, 1.4F);
      this.headJointChildChildChild_25.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChildChildChild_2 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChildChildChild_2.setRotationPoint(-1.0F, -1.2F, -3.8F);
      this.bodyBaseChildChildChildChildChild_2.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChildChild_18 = new ModelRenderer(this, 92, 96);
      this.bodyBaseChildChildChildChild_18.setRotationPoint(0.0F, 0.4F, 7.6F);
      this.bodyBaseChildChildChildChild_18.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_18, 0.08726646F, 0.0F, 0.0F);
      this.bodyBaseChild_5 = new ModelRenderer(this, 0, 96);
      this.bodyBaseChild_5.mirror = true;
      this.bodyBaseChild_5.setRotationPoint(-4.1F, 6.7F, 4.9F);
      this.bodyBaseChild_5.addBox(-3.0F, -3.0F, 0.0F, 6, 6, 10, 0.0F);
      setRotateAngle(this.bodyBaseChild_5, -0.13962634F, -0.1F, 0.0F);
      this.bodyBaseChildChildChildChild_19 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChildChildChild_19.setRotationPoint(1.0F, -2.0F, 3.8F);
      this.bodyBaseChildChildChildChild_19.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.headJointChildChildChild = new ModelRenderer(this, 59, 11);
      this.headJointChildChildChild.setRotationPoint(0.0F, -1.3F, -3.5F);
      this.headJointChildChildChild.addBox(-3.5F, -4.0F, -0.5F, 7, 5, 1, 0.0F);
      setRotateAngle(this.headJointChildChildChild, 1.1617994F, 0.0F, 0.0F);
      this.bodyBaseChildChild_17 = new ModelRenderer(this, 94, 98);
      this.bodyBaseChildChild_17.setRotationPoint(5.4F, -0.7F, 5.8F);
      this.bodyBaseChildChild_17.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 7, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_17, -0.9330383F, 0.0F, 0.0F);
      this.bodyBase = new ModelRenderer(this, 0, 64);
      this.bodyBase.setRotationPoint(0.0F, 12.0F, 0.0F);
      this.bodyBase.addBox(-7.0F, 0.0F, -4.0F, 14, 12, 16, 0.0F);
      this.bodyBaseChildChild_15 = new ModelRenderer(this, 95, 99);
      this.bodyBaseChildChild_15.setRotationPoint(3.5F, -14.5F, 5.9F);
      this.bodyBaseChildChild_15.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 6, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_15, -0.7235988F, 0.0F, 0.0F);
      this.bodyBaseChildChild_5 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChild_5.setRotationPoint(6.7F, -10.7F, 1.7F);
      this.bodyBaseChildChild_5.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChildChild_19 = new ModelRenderer(this, 95, 99);
      this.bodyBaseChildChild_19.mirror = true;
      this.bodyBaseChildChild_19.setRotationPoint(-3.5F, -14.5F, 5.9F);
      this.bodyBaseChildChild_19.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 6, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_19, -0.7235988F, 0.0F, 0.0F);
      this.bodyBaseChildChildChildChild_14 = new ModelRenderer(this, 92, 96);
      this.bodyBaseChildChildChildChild_14.mirror = true;
      this.bodyBaseChildChildChildChild_14.setRotationPoint(0.0F, 0.4F, 7.6F);
      this.bodyBaseChildChildChildChild_14.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_14, 0.0F, 0.024999991F, 0.0F);
      this.bodyBaseChildChild_28 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChild_28.setRotationPoint(-0.9F, -3.3F, 3.8F);
      this.bodyBaseChildChild_28.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.headJointChildChild_4 = new ModelRenderer(this, 61, 30);
      this.headJointChildChild_4.setRotationPoint(5.6F, -5.4F, 2.6F);
      this.headJointChildChild_4.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.headJointChildChildChild_11 = new ModelRenderer(this, 81, 0);
      this.headJointChildChildChild_11.setRotationPoint(0.0F, -1.3F, 2.4F);
      this.headJointChildChildChild_11.addBox(-3.5F, -4.5F, -1.5F, 7, 6, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_11, 0.5235988F, 0.0F, 0.0F);
      this.headJointChildChildChildChild_5 = new ModelRenderer(this, 80, 19);
      this.headJointChildChildChildChild_5.mirror = true;
      this.headJointChildChildChildChild_5.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.headJointChildChildChildChild_5.addBox(-2.7F, -3.9F, 0.3F, 6, 4, 0, 0.0F);
      this.bodyBaseChildChildChild_9 = new ModelRenderer(this, 3, 116);
      this.bodyBaseChildChildChild_9.mirror = true;
      this.bodyBaseChildChildChild_9.setRotationPoint(0.0F, 0.0F, 6.3F);
      this.bodyBaseChildChildChild_9.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 7, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_9, -0.71887904F, 0.0F, 0.0F);
      this.bodyBaseChildChild_6 = new ModelRenderer(this, 6, 119);
      this.bodyBaseChildChild_6.mirror = true;
      this.bodyBaseChildChild_6.setRotationPoint(-4.8F, -7.8F, -6.6F);
      this.bodyBaseChildChild_6.addBox(-1.0F, -1.0F, -4.0F, 2, 2, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_6, 0.13962634F, 0.33F, 0.0F);
      this.bodyBaseChildChildChildChild_13 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChildChildChild_13.setRotationPoint(-1.0F, -2.0F, 0.7F);
      this.bodyBaseChildChildChildChild_13.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.headJointChildChildChild_3 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_3.setRotationPoint(-3.1F, -3.4F, -0.4F);
      this.headJointChildChildChild_3.addBox(-0.5F, -0.5F, -2.9F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_3, 0.0F, 0.19198622F, 0.0F);
      this.bodyBaseChildChildChildChild_16 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChildChild_16.setRotationPoint(-1.5F, -1.8F, 3.8F);
      this.bodyBaseChildChildChildChild_16.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.headJointChildChildChild_6 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_6.setRotationPoint(-3.1F, -5.3F, -0.5F);
      this.headJointChildChildChild_6.addBox(-0.5F, -0.5F, -2.2F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_6, 0.0F, 0.0F, 0.2617994F);
      this.bodyBaseChildChild_1 = new ModelRenderer(this, 93, 97);
      this.bodyBaseChildChild_1.setRotationPoint(0.0F, 0.0F, -7.0F);
      this.bodyBaseChildChild_1.addBox(-1.5F, -1.5F, -8.0F, 3, 3, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_1, 0.05235988F, 0.09000003F, 0.0F);
      this.bodyBaseChildChild_2 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChild_2.setRotationPoint(1.6F, -1.7F, -3.4F);
      this.bodyBaseChildChild_2.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChild_12 = new ModelRenderer(this, 4, 117);
      this.bodyBaseChildChildChild_12.mirror = true;
      this.bodyBaseChildChildChild_12.setRotationPoint(0.0F, 0.0F, 6.3F);
      this.bodyBaseChildChildChild_12.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 6, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_12, -0.71887904F, 0.0F, 0.0F);
      this.bodyBaseChildChildChild_24 = new ModelRenderer(this, 0, 113);
      this.bodyBaseChildChildChild_24.setRotationPoint(0.0F, 0.4F, 8.6F);
      this.bodyBaseChildChildChild_24.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 10, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_24, 0.0F, -0.31250024F, 0.0F);
      this.bodyBaseChildChildChildChild_9 = new ModelRenderer(this, 17, 115);
      this.bodyBaseChildChildChildChild_9.setRotationPoint(0.0F, 0.0F, 4.7F);
      this.bodyBaseChildChildChildChild_9.addBox(-0.5F, -0.5F, 0.0F, 1, 1, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_9, -0.24292037F, 0.0F, 0.0F);
      this.bodyBaseChildChildChild_22 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChild_22.setRotationPoint(-1.1F, -1.2F, 3.4F);
      this.bodyBaseChildChildChild_22.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChildChild_15 = new ModelRenderer(this, 92, 96);
      this.bodyBaseChildChildChildChild_15.setRotationPoint(0.0F, 0.4F, 7.6F);
      this.bodyBaseChildChildChildChild_15.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_15, 0.0F, -0.16299994F, 0.0F);
      this.headJointChildChildChild_23 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_23.setRotationPoint(0.2F, -5.5F, -0.4F);
      this.headJointChildChildChild_23.addBox(-0.5F, -0.5F, -3.0F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_23, -0.31415927F, 0.27925268F, 0.7853982F);
      this.headJointChildChildChild_8 = new ModelRenderer(this, 75, 30);
      this.headJointChildChildChild_8.setRotationPoint(2.3F, -3.2F, 2.9F);
      this.headJointChildChildChild_8.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.headJointChildChild_5 = new ModelRenderer(this, 61, 30);
      this.headJointChildChild_5.setRotationPoint(-5.5F, -14.0F, 5.0F);
      this.headJointChildChild_5.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChildChildChild_2 = new ModelRenderer(this, 1, 114);
      this.bodyBaseChildChildChild_2.setRotationPoint(0.0F, 0.0F, -7.2F);
      this.bodyBaseChildChildChild_2.addBox(-1.0F, -1.0F, -9.0F, 2, 2, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_2, 0.4537856F, 0.057500057F, 0.0F);
      this.bodyBaseChildChildChildChild_7 = new ModelRenderer(this, 16, 114);
      this.bodyBaseChildChildChildChild_7.mirror = true;
      this.bodyBaseChildChildChildChild_7.setRotationPoint(0.0F, 0.0F, 5.8F);
      this.bodyBaseChildChildChildChild_7.addBox(-0.5F, -0.5F, 0.0F, 1, 1, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_7, -0.53962636F, 0.0F, 0.0F);
      this.headJointChildChildChild_26 = new ModelRenderer(this, 105, 17);
      this.headJointChildChildChild_26.mirror = true;
      this.headJointChildChildChild_26.setRotationPoint(-1.7F, -5.5F, -0.7F);
      this.headJointChildChildChild_26.addBox(-0.5F, -0.5F, -4.8F, 1, 1, 5, 0.0F);
      setRotateAngle(this.headJointChildChildChild_26, -0.31415927F, -0.27925268F, -0.7853982F);
      this.bodyBaseChildChildChildChild_8 = new ModelRenderer(this, 17, 115);
      this.bodyBaseChildChildChildChild_8.setRotationPoint(0.0F, 0.0F, -4.8F);
      this.bodyBaseChildChildChildChild_8.addBox(-0.5F, -0.5F, -4.0F, 1, 1, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_8, 0.10471976F, 0.0F, 0.0F);
      this.headJointChildChildChild_4 = new ModelRenderer(this, 81, 0);
      this.headJointChildChildChild_4.setRotationPoint(0.0F, -1.3F, 2.4F);
      this.headJointChildChildChild_4.addBox(-3.5F, -4.5F, -1.5F, 7, 6, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_4, 0.5235988F, 0.0F, 0.0F);
      this.headJointChildChild_7 = new ModelRenderer(this, 75, 30);
      this.headJointChildChild_7.setRotationPoint(-6.0F, -6.4F, 3.9F);
      this.headJointChildChild_7.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.headJointChildChild_3 = new ModelRenderer(this, 75, 30);
      this.headJointChildChild_3.setRotationPoint(-2.1F, -3.9F, 6.3F);
      this.headJointChildChild_3.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChild_17 = new ModelRenderer(this, 4, 117);
      this.bodyBaseChildChildChild_17.setRotationPoint(0.0F, 0.0F, 6.3F);
      this.bodyBaseChildChildChild_17.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 6, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_17, -0.71887904F, 0.0F, 0.0F);
      this.headJointChildChild_1 = new ModelRenderer(this, 61, 30);
      this.headJointChildChild_1.setRotationPoint(-1.2F, -11.9F, 6.1F);
      this.headJointChildChild_1.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChildChild_4 = new ModelRenderer(this, 94, 98);
      this.bodyBaseChildChild_4.setRotationPoint(4.7F, -8.9F, 3.4F);
      this.bodyBaseChildChild_4.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 7, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_4, -0.33962634F, 0.0F, -0.27925268F);
      this.headJointChildChildChild_7 = new ModelRenderer(this, 105, 17);
      this.headJointChildChildChild_7.mirror = true;
      this.headJointChildChildChild_7.setRotationPoint(-2.0F, -5.5F, -0.7F);
      this.headJointChildChildChild_7.addBox(-0.5F, -0.5F, -3.7F, 1, 1, 5, 0.0F);
      setRotateAngle(this.headJointChildChildChild_7, -0.31415927F, -0.27925268F, -0.7853982F);
      this.bodyBaseChildChild_10 = new ModelRenderer(this, 61, 30);
      this.bodyBaseChildChild_10.setRotationPoint(-6.7F, -6.6F, 0.7F);
      this.bodyBaseChildChild_10.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.bodyBaseChildChildChild_4 = new ModelRenderer(this, 3, 116);
      this.bodyBaseChildChildChild_4.setRotationPoint(0.0F, 0.0F, 6.3F);
      this.bodyBaseChildChildChild_4.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 7, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_4, -0.71887904F, 0.0F, 0.0F);
      this.bodyBaseChild_1 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChild_1.setRotationPoint(4.8F, 4.1F, 0.7F);
      this.bodyBaseChild_1.addBox(-2.0F, -2.0F, -8.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChild_1, 0.36651915F, -0.78F, 0.0F);
      this.bodyBaseChildChildChild_18 = new ModelRenderer(this, 5, 118);
      this.bodyBaseChildChildChild_18.mirror = true;
      this.bodyBaseChildChildChild_18.setRotationPoint(0.0F, 0.3F, -4.7F);
      this.bodyBaseChildChildChild_18.addBox(-1.0F, -1.0F, -5.0F, 2, 2, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_18, 0.19198622F, 0.0F, 0.0F);
      this.bodyBaseChild = new ModelRenderer(this, 0, 96);
      this.bodyBaseChild.setRotationPoint(4.1F, 6.7F, 4.9F);
      this.bodyBaseChild.addBox(-3.0F, -3.0F, 0.0F, 6, 6, 10, 0.0F);
      setRotateAngle(this.bodyBaseChild, -0.13962634F, 0.1F, 0.0F);
      this.headJointChildChild_6 = new ModelRenderer(this, 59, 0);
      this.headJointChildChild_6.setRotationPoint(3.8F, -12.2F, -1.8F);
      this.headJointChildChild_6.addBox(-4.0F, -6.0F, -1.0F, 8, 6, 2, 0.0F);
      setRotateAngle(this.headJointChildChild_6, 0.049999997F, 0.0F, 0.9599311F);
      this.bodyBaseChildChildChildChild = new ModelRenderer(this, 92, 96);
      this.bodyBaseChildChildChildChild.setRotationPoint(0.0F, 0.4F, 7.6F);
      this.bodyBaseChildChildChildChild.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild, 0.0F, -0.024999991F, 0.0F);
      this.bodyBaseChildChildChildChildChild_6 = new ModelRenderer(this, 0, 113);
      this.bodyBaseChildChildChildChildChild_6.setRotationPoint(0.0F, 0.4F, 8.9F);
      this.bodyBaseChildChildChildChildChild_6.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 10, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChildChild_6, 0.0F, -0.33414987F, 0.0F);
      this.bodyBaseChildChild_23 = new ModelRenderer(this, 34, 96);
      this.bodyBaseChildChild_23.mirror = true;
      this.bodyBaseChildChild_23.setRotationPoint(0.0F, 0.4F, 9.5F);
      this.bodyBaseChildChild_23.addBox(-2.5F, -2.5F, 0.0F, 5, 5, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_23, 0.0F, -0.050000004F, 0.0F);
      this.bodyBaseChildChildChildChild_2 = new ModelRenderer(this, 93, 97);
      this.bodyBaseChildChildChildChild_2.setRotationPoint(0.0F, 0.0F, -7.0F);
      this.bodyBaseChildChildChildChild_2.addBox(-1.5F, -1.5F, -8.0F, 3, 3, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_2, 0.17453292F, 0.042500004F, 0.0F);
      this.bodyBaseChildChildChild_16 = new ModelRenderer(this, 17, 114);
      this.bodyBaseChildChildChild_16.setRotationPoint(0.0F, 0.0F, -3.8F);
      this.bodyBaseChildChildChild_16.addBox(-0.5F, -0.5F, -5.0F, 1, 1, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_16, 0.19198622F, 0.27500004F, 0.0F);
      this.headJointChildChild_10 = new ModelRenderer(this, 59, 0);
      this.headJointChildChild_10.mirror = true;
      this.headJointChildChild_10.setRotationPoint(-3.8F, -12.2F, -1.8F);
      this.headJointChildChild_10.addBox(-4.0F, -6.0F, -1.0F, 8, 6, 2, 0.0F);
      setRotateAngle(this.headJointChildChild_10, 0.049999997F, 0.0F, -0.9599311F);
      this.bodyBaseChildChild_3 = new ModelRenderer(this, 6, 119);
      this.bodyBaseChildChild_3.setRotationPoint(1.5F, -6.0F, -6.7F);
      this.bodyBaseChildChild_3.addBox(-1.0F, -1.0F, -4.0F, 2, 2, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_3, 0.27925268F, -0.08F, 0.0F);
      this.bodyBaseChildChild_8 = new ModelRenderer(this, 94, 98);
      this.bodyBaseChildChild_8.mirror = true;
      this.bodyBaseChildChild_8.setRotationPoint(-4.7F, -8.9F, 3.4F);
      this.bodyBaseChildChild_8.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 7, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_8, -0.33962634F, 0.0F, 0.27925268F);
      this.bodyBaseChild_8 = new ModelRenderer(this, 0, 96);
      this.bodyBaseChild_8.mirror = true;
      this.bodyBaseChild_8.setRotationPoint(-4.2F, 9.5F, -1.9F);
      this.bodyBaseChild_8.addBox(-3.0F, -3.0F, 0.0F, 6, 6, 10, 0.0F);
      setRotateAngle(this.bodyBaseChild_8, 0.0F, -0.3F, 0.0F);
      this.bodyBaseChildChildChild_10 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChildChildChild_10.mirror = true;
      this.bodyBaseChildChildChild_10.setRotationPoint(0.0F, 0.0F, -7.8F);
      this.bodyBaseChildChildChild_10.addBox(-2.0F, -2.0F, -8.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_10, 0.06981317F, 0.09F, 0.0F);
      this.headJointChildChildChildChild_4 = new ModelRenderer(this, 96, 19);
      this.headJointChildChildChildChild_4.mirror = true;
      this.headJointChildChildChildChild_4.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.headJointChildChildChildChild_4.addBox(-3.3F, -3.9F, 0.3F, 1, 4, 0, 0.0F);
      this.bodyBaseChildChild_9 = new ModelRenderer(this, 34, 96);
      this.bodyBaseChildChild_9.mirror = true;
      this.bodyBaseChildChild_9.setRotationPoint(-4.0F, -11.9F, -2.7F);
      this.bodyBaseChildChild_9.addBox(-2.5F, -2.5F, -8.1F, 5, 5, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_9, -0.2443461F, 0.3F, -0.0F);
      this.bodyBaseChildChildChildChildChild_7 = new ModelRenderer(this, 75, 30);
      this.bodyBaseChildChildChildChildChild_7.setRotationPoint(1.6F, -0.2F, 3.6F);
      this.bodyBaseChildChildChildChildChild_7.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.headJointChildChildChild_29 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_29.mirror = true;
      this.headJointChildChildChild_29.setRotationPoint(-3.3F, -5.5F, -0.4F);
      this.headJointChildChildChild_29.addBox(-0.5F, -0.5F, -3.0F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_29, -0.31415927F, 0.19198622F, -0.95609134F);
      this.bodyBaseChild_9 = new ModelRenderer(this, 0, 96);
      this.bodyBaseChild_9.setRotationPoint(0.0F, 3.7F, 11.3F);
      this.bodyBaseChild_9.addBox(-3.0F, -3.0F, 0.0F, 6, 6, 10, 0.0F);
      setRotateAngle(this.bodyBaseChild_9, -0.27925268F, 0.0F, 0.0F);
      this.headJointChildChildChild_17 = new ModelRenderer(this, 79, 10);
      this.headJointChildChildChild_17.setRotationPoint(0.0F, -5.0F, 0.0F);
      this.headJointChildChildChild_17.addBox(-3.5F, -0.7F, -2.9F, 7, 5, 2, 0.0F);
      this.bodyBaseChild_7 = new ModelRenderer(this, 0, 96);
      this.bodyBaseChild_7.setRotationPoint(4.2F, 9.5F, -1.9F);
      this.bodyBaseChild_7.addBox(-3.0F, -3.0F, 0.0F, 6, 6, 10, 0.0F);
      setRotateAngle(this.bodyBaseChild_7, 0.0F, 0.3F, 0.0F);
      this.bodyBaseChildChildChild_13 = new ModelRenderer(this, 17, 115);
      this.bodyBaseChildChildChild_13.mirror = true;
      this.bodyBaseChildChildChild_13.setRotationPoint(0.0F, 0.0F, -3.8F);
      this.bodyBaseChildChildChild_13.addBox(-0.5F, -0.5F, -4.0F, 1, 1, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_13, 0.31415927F, 0.044999998F, 0.0F);
      this.bodyBaseChildChildChild_27 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChildChildChild_27.mirror = true;
      this.bodyBaseChildChildChild_27.setRotationPoint(0.0F, 0.4F, 7.5F);
      this.bodyBaseChildChildChild_27.addBox(-2.0F, -2.0F, 0.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_27, 0.0F, 0.034999967F, 0.0F);
      this.bodyBaseChild_3 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChild_3.mirror = true;
      this.bodyBaseChild_3.setRotationPoint(-4.8F, 4.1F, 0.7F);
      this.bodyBaseChild_3.addBox(-2.0F, -2.0F, -8.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChild_3, 0.36651915F, 0.78F, -0.0F);
      this.headJointChildChildChild_13 = new ModelRenderer(this, 105, 17);
      this.headJointChildChildChild_13.setRotationPoint(2.7F, -5.5F, -0.5F);
      this.headJointChildChildChild_13.addBox(-0.5F, -0.5F, -4.4F, 1, 1, 5, 0.0F);
      setRotateAngle(this.headJointChildChildChild_13, -0.31415927F, 0.27925268F, 0.7853982F);
      this.bodyBaseChildChildChildChild_10 = new ModelRenderer(this, 16, 114);
      this.bodyBaseChildChildChildChild_10.setRotationPoint(0.0F, 0.0F, 5.8F);
      this.bodyBaseChildChildChildChild_10.addBox(-0.5F, -0.5F, 0.0F, 1, 1, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_10, -0.53962636F, 0.0F, 0.0F);
      this.headJointChildChildChildChild = new ModelRenderer(this, 96, 19);
      this.headJointChildChildChildChild.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.headJointChildChildChildChild.addBox(2.4F, -3.9F, 0.3F, 1, 4, 0, 0.0F);
      this.bodyBaseChildChild_14 = new ModelRenderer(this, 96, 100);
      this.bodyBaseChildChild_14.setRotationPoint(3.5F, -10.4F, -6.8F);
      this.bodyBaseChildChild_14.addBox(-1.5F, -1.5F, -5.0F, 3, 3, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_14, 0.05235988F, 0.0F, 0.0F);
      this.bodyBaseChildChildChild_14 = new ModelRenderer(this, 5, 118);
      this.bodyBaseChildChildChild_14.setRotationPoint(0.0F, 0.3F, -4.7F);
      this.bodyBaseChildChildChild_14.addBox(-1.0F, -1.0F, -5.0F, 2, 2, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_14, 0.19198622F, 0.0F, 0.0F);
      this.bodyBaseChildChild_27 = new ModelRenderer(this, 34, 96);
      this.bodyBaseChildChild_27.mirror = true;
      this.bodyBaseChildChild_27.setRotationPoint(0.0F, 0.4F, 9.5F);
      this.bodyBaseChildChild_27.addBox(-2.5F, -2.5F, 0.0F, 5, 5, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_27, 0.0F, -0.100000024F, 0.0F);
      this.bodyBaseChildChild_7 = new ModelRenderer(this, 34, 96);
      this.bodyBaseChildChild_7.setRotationPoint(4.0F, -11.9F, -2.7F);
      this.bodyBaseChildChild_7.addBox(-2.5F, -2.5F, -8.1F, 5, 5, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_7, -0.2443461F, -0.3F, 0.0F);
      this.bodyBaseChildChild_26 = new ModelRenderer(this, 34, 96);
      this.bodyBaseChildChild_26.setRotationPoint(0.0F, 0.4F, 9.5F);
      this.bodyBaseChildChild_26.addBox(-2.5F, -2.5F, 0.0F, 5, 5, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_26, 0.0F, 0.100000024F, 0.0F);
      this.headJointChildChildChild_15 = new ModelRenderer(this, 61, 30);
      this.headJointChildChildChild_15.setRotationPoint(0.4F, -3.0F, 3.5F);
      this.headJointChildChildChild_15.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.headJointChildChildChild_20 = new ModelRenderer(this, 81, 0);
      this.headJointChildChildChild_20.mirror = true;
      this.headJointChildChildChild_20.setRotationPoint(0.0F, -1.3F, 2.4F);
      this.headJointChildChildChild_20.addBox(-3.5F, -4.5F, -1.5F, 7, 6, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_20, 0.5235988F, 0.0F, 0.0F);
      this.bodyBaseChildChild_20 = new ModelRenderer(this, 93, 97);
      this.bodyBaseChildChild_20.mirror = true;
      this.bodyBaseChildChild_20.setRotationPoint(0.0F, 0.0F, -7.0F);
      this.bodyBaseChildChild_20.addBox(-1.5F, -1.5F, -8.0F, 3, 3, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_20, 0.05235988F, -0.09000003F, 0.0F);
      this.headJointChildChildChild_10 = new ModelRenderer(this, 79, 10);
      this.headJointChildChildChild_10.setRotationPoint(0.0F, -5.0F, 0.0F);
      this.headJointChildChildChild_10.addBox(-3.5F, -0.7F, -2.9F, 7, 5, 2, 0.0F);
      this.bodyBaseChildChild_29 = new ModelRenderer(this, 34, 96);
      this.bodyBaseChildChild_29.setRotationPoint(0.0F, 0.4F, 9.5F);
      this.bodyBaseChildChild_29.addBox(-2.5F, -2.5F, 0.0F, 5, 5, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_29, -0.06981317F, 0.0F, 0.0F);
      this.headJointChildChildChild_14 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_14.setRotationPoint(0.3F, -5.5F, -0.5F);
      this.headJointChildChildChild_14.addBox(-0.5F, -0.5F, -3.0F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_14, -0.31415927F, 0.27925268F, 0.7853982F);
      this.headJointChildChildChildChild_1 = new ModelRenderer(this, 80, 19);
      this.headJointChildChildChildChild_1.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.headJointChildChildChildChild_1.addBox(-3.4F, -3.9F, 0.3F, 6, 4, 0, 0.0F);
      this.headJointChild = new ModelRenderer(this, 0, 1);
      this.headJointChild.setRotationPoint(0.0F, 3.1F, 2.0F);
      this.headJointChild.addBox(-5.5F, -17.0F, -5.5F, 11, 17, 11, 0.0F);
      setRotateAngle(this.headJointChild, 1.5707964F, 0.0F, 0.0F);
      this.headJointChildChildChild_1 = new ModelRenderer(this, 75, 30);
      this.headJointChildChildChild_1.setRotationPoint(-2.3F, -3.2F, 2.9F);
      this.headJointChildChildChild_1.addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2, 0.0F);
      this.bodyBaseChildChildChildChildChild_1 = new ModelRenderer(this, 1, 114);
      this.bodyBaseChildChildChildChildChild_1.setRotationPoint(0.0F, 0.0F, -7.2F);
      this.bodyBaseChildChildChildChildChild_1.addBox(-1.0F, -1.0F, -9.0F, 2, 2, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChildChild_1, 0.13962634F, 0.185F, 0.0F);
      this.bodyBaseChildChildChildChildChild_3 = new ModelRenderer(this, 1, 114);
      this.bodyBaseChildChildChildChildChild_3.mirror = true;
      this.bodyBaseChildChildChildChildChild_3.setRotationPoint(0.0F, 0.0F, -7.2F);
      this.bodyBaseChildChildChildChildChild_3.addBox(-1.0F, -1.0F, -9.0F, 2, 2, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChildChild_3, 0.13962634F, -0.185F, 0.0F);
      this.bodyBaseChildChildChildChild_17 = new ModelRenderer(this, 92, 96);
      this.bodyBaseChildChildChildChild_17.mirror = true;
      this.bodyBaseChildChildChildChild_17.setRotationPoint(0.0F, 0.4F, 7.6F);
      this.bodyBaseChildChildChildChild_17.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_17, 0.0F, 0.16299994F, 0.0F);
      this.bodyBaseChildChild_24 = new ModelRenderer(this, 92, 96);
      this.bodyBaseChildChild_24.setRotationPoint(0.0F, 0.4F, 7.2F);
      this.bodyBaseChildChild_24.addBox(-1.5F, -1.5F, 0.0F, 3, 3, 9, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_24, 0.0F, -0.35000014F, 0.0F);
      this.headJointChildChildChild_12 = new ModelRenderer(this, 59, 11);
      this.headJointChildChildChild_12.setRotationPoint(0.0F, -1.3F, -3.5F);
      this.headJointChildChildChild_12.addBox(-3.5F, -4.0F, -0.5F, 7, 5, 1, 0.0F);
      setRotateAngle(this.headJointChildChildChild_12, 1.1617994F, 0.0F, 0.0F);
      this.headJointChildChildChild_2 = new ModelRenderer(this, 105, 10);
      this.headJointChildChildChild_2.mirror = true;
      this.headJointChildChildChild_2.setRotationPoint(3.4F, -3.4F, -0.4F);
      this.headJointChildChildChild_2.addBox(-0.5F, -0.5F, -2.9F, 1, 1, 3, 0.0F);
      setRotateAngle(this.headJointChildChildChild_2, 0.0F, -0.19198622F, 0.5235988F);
      this.bodyBaseChildChildChildChild_1 = new ModelRenderer(this, 16, 114);
      this.bodyBaseChildChildChildChild_1.setRotationPoint(0.0F, 0.0F, 6.6F);
      this.bodyBaseChildChildChildChild_1.addBox(-0.5F, -0.5F, 0.0F, 1, 1, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_1, -0.53962636F, 0.0F, 0.0F);
      this.bodyBaseChildChildChild_15 = new ModelRenderer(this, 5, 118);
      this.bodyBaseChildChildChild_15.setRotationPoint(0.0F, 0.0F, 5.2F);
      this.bodyBaseChildChildChild_15.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_15, -0.5443461F, 0.0F, 0.0F);
      this.bodyBaseChildChildChildChild_12 = new ModelRenderer(this, 17, 115);
      this.bodyBaseChildChildChildChild_12.mirror = true;
      this.bodyBaseChildChildChildChild_12.setRotationPoint(0.0F, 0.0F, 4.7F);
      this.bodyBaseChildChildChildChild_12.addBox(-0.5F, -0.5F, 0.0F, 1, 1, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_12, -0.24292037F, 0.0F, 0.0F);
      this.headJointChildChild_2 = new ModelRenderer(this, 61, 30);
      this.headJointChildChild_2.setRotationPoint(5.5F, -14.0F, 5.0F);
      this.headJointChildChild_2.addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3, 0.0F);
      this.headJointChildChildChildChild_3 = new ModelRenderer(this, 96, 19);
      this.headJointChildChildChildChild_3.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.headJointChildChildChildChild_3.addBox(2.4F, -3.9F, 0.3F, 1, 4, 0, 0.0F);
      this.headJointChildChildChild_9 = new ModelRenderer(this, 105, 17);
      this.headJointChildChildChild_9.setRotationPoint(2.7F, -5.5F, -0.5F);
      this.headJointChildChildChild_9.addBox(-0.5F, -0.5F, -4.4F, 1, 1, 5, 0.0F);
      setRotateAngle(this.headJointChildChildChild_9, -0.31415927F, 0.27925268F, 0.7853982F);
      this.bodyBaseChildChildChildChildChild = new ModelRenderer(this, 0, 113);
      this.bodyBaseChildChildChildChildChild.setRotationPoint(0.0F, 0.4F, 8.9F);
      this.bodyBaseChildChildChildChildChild.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 10, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChildChild, 0.0F, -0.05624998F, 0.0F);
      this.headJointChildChildChildChild_2 = new ModelRenderer(this, 80, 19);
      this.headJointChildChildChildChild_2.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.headJointChildChildChildChild_2.addBox(-3.4F, -3.9F, 0.3F, 6, 4, 0, 0.0F);
      this.bodyBaseChildChild_22 = new ModelRenderer(this, 66, 99);
      this.bodyBaseChildChild_22.mirror = true;
      this.bodyBaseChildChild_22.setRotationPoint(0.0F, 0.0F, 0.0F);
      this.bodyBaseChildChild_22.addBox(-2.0F, -2.0F, -3.5F, 4, 4, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChild_22, 0.0F, -0.7853982F, 0.0F);
      this.bodyBaseChildChildChild_5 = new ModelRenderer(this, 17, 114);
      this.bodyBaseChildChildChild_5.mirror = true;
      this.bodyBaseChildChildChild_5.setRotationPoint(0.0F, 0.0F, -3.8F);
      this.bodyBaseChildChildChild_5.addBox(-0.5F, -0.5F, -5.0F, 1, 1, 5, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_5, 0.19198622F, -0.305F, 0.0F);
      this.bodyBaseChildChildChild_6 = new ModelRenderer(this, 63, 96);
      this.bodyBaseChildChildChild_6.setRotationPoint(0.0F, 0.0F, -7.8F);
      this.bodyBaseChildChildChild_6.addBox(-2.0F, -2.0F, -8.0F, 4, 4, 8, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChild_6, 0.06981317F, -0.09F, 0.0F);
      this.bodyBaseChildChildChildChild_11 = new ModelRenderer(this, 17, 115);
      this.bodyBaseChildChildChildChild_11.mirror = true;
      this.bodyBaseChildChildChildChild_11.setRotationPoint(0.0F, 0.0F, -4.8F);
      this.bodyBaseChildChildChildChild_11.addBox(-0.5F, -0.5F, -4.0F, 1, 1, 4, 0.0F);
      setRotateAngle(this.bodyBaseChildChildChildChild_11, 0.10471976F, 0.0F, 0.0F);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_21);
      this.bodyBase.addChild(this.bodyBaseChild_4);
      this.bodyBaseChildChildChild_10.addChild(this.bodyBaseChildChildChildChild_4);
      this.bodyBaseChildChildChildChild_18.addChild(this.bodyBaseChildChildChildChildChild_9);
      this.headJointChild.addChild(this.headJointChildChild_8);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_27);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_11);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_16);
      this.bodyBaseChildChildChild_9.addChild(this.bodyBaseChildChildChildChild_3);
      this.bodyBase.addChild(this.bodyBaseChild_2);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_16);
      this.bodyBaseChildChildChild_10.addChild(this.bodyBaseChildChildChildChild_6);
      this.bodyBase.addChild(this.bodyBaseChild_6);
      this.bodyBaseChildChild_26.addChild(this.bodyBaseChildChildChild_26);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_24);
      this.bodyBaseChildChild_3.addChild(this.bodyBaseChildChildChild_3);
      this.bodyBaseChildChildChildChild_14.addChild(this.bodyBaseChildChildChildChildChild_4);
      this.headJointChild.addChild(this.headJointChildChild);
      this.bodyBaseChildChild_23.addChild(this.bodyBaseChildChildChild_23);
      this.headJointChildChild.addChild(this.headJointChildChildChild_5);
      this.bodyBaseChildChild_19.addChild(this.bodyBaseChildChildChild_19);
      this.headJointChild.addChild(this.headJointChildChild_9);
      this.bodyBaseChild_4.addChild(this.bodyBaseChildChild_21);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_13);
      this.bodyBaseChildChild.addChild(this.bodyBaseChildChildChild);
      this.bodyBaseChild_6.addChild(this.bodyBaseChildChild_25);
      this.bodyBaseChild.addChild(this.bodyBaseChildChild);
      this.bodyBaseChildChild_7.addChild(this.bodyBaseChildChildChild_7);
      this.bodyBaseChildChild.addChild(this.bodyBaseChildChildChild_1);
      this.bodyBaseChildChild_29.addChild(this.bodyBaseChildChildChild_28);
      this.bodyBaseChildChild_9.addChild(this.bodyBaseChildChildChild_11);
      this.bodyBaseChildChild_20.addChild(this.bodyBaseChildChildChild_20);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_19);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_22);
      this.bodyBaseChildChildChildChild_17.addChild(this.bodyBaseChildChildChildChildChild_8);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_18);
      this.bodyBaseChildChild_29.addChild(this.bodyBaseChildChildChild_29);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_28);
      this.bodyBaseChildChildChildChild_14.addChild(this.bodyBaseChildChildChildChildChild_5);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_12);
      this.bodyBaseChildChildChild_10.addChild(this.bodyBaseChildChildChildChild_5);
      this.bodyBaseChildChild_26.addChild(this.bodyBaseChildChildChild_25);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_18);
      this.bodyBaseChildChild_7.addChild(this.bodyBaseChildChildChild_8);
      this.bodyBaseChildChild_21.addChild(this.bodyBaseChildChildChild_21);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_25);
      this.bodyBaseChildChildChildChild_2.addChild(this.bodyBaseChildChildChildChildChild_2);
      this.bodyBaseChildChildChild_28.addChild(this.bodyBaseChildChildChildChild_18);
      this.bodyBase.addChild(this.bodyBaseChild_5);
      this.bodyBaseChildChildChild_28.addChild(this.bodyBaseChildChildChildChild_19);
      this.headJointChildChild.addChild(this.headJointChildChildChild);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_17);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_15);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_5);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_19);
      this.bodyBaseChildChildChild_23.addChild(this.bodyBaseChildChildChildChild_14);
      this.bodyBaseChild_9.addChild(this.bodyBaseChildChild_28);
      this.headJointChild.addChild(this.headJointChildChild_4);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_11);
      this.headJointChildChildChild_24.addChild(this.headJointChildChildChildChild_5);
      this.bodyBaseChildChild_8.addChild(this.bodyBaseChildChildChild_9);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_6);
      this.bodyBaseChildChildChild_23.addChild(this.bodyBaseChildChildChildChild_13);
      this.headJointChildChild.addChild(this.headJointChildChildChild_3);
      this.bodyBaseChildChildChild_27.addChild(this.bodyBaseChildChildChildChild_16);
      this.headJointChildChild.addChild(this.headJointChildChildChild_6);
      this.bodyBaseChild_1.addChild(this.bodyBaseChildChild_1);
      this.bodyBaseChild_1.addChild(this.bodyBaseChildChild_2);
      this.bodyBaseChildChild_11.addChild(this.bodyBaseChildChildChild_12);
      this.bodyBaseChildChild_24.addChild(this.bodyBaseChildChildChild_24);
      this.bodyBaseChildChildChild_15.addChild(this.bodyBaseChildChildChildChild_9);
      this.bodyBaseChildChild_21.addChild(this.bodyBaseChildChildChild_22);
      this.bodyBaseChildChildChild_26.addChild(this.bodyBaseChildChildChildChild_15);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_23);
      this.headJointChildChild.addChild(this.headJointChildChildChild_8);
      this.headJointChild.addChild(this.headJointChildChild_5);
      this.bodyBaseChildChild_1.addChild(this.bodyBaseChildChildChild_2);
      this.bodyBaseChildChildChild_12.addChild(this.bodyBaseChildChildChildChild_7);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_26);
      this.bodyBaseChildChildChild_14.addChild(this.bodyBaseChildChildChildChild_8);
      this.headJointChildChild.addChild(this.headJointChildChildChild_4);
      this.headJointChild.addChild(this.headJointChildChild_7);
      this.headJointChild.addChild(this.headJointChildChild_3);
      this.bodyBaseChildChild_17.addChild(this.bodyBaseChildChildChild_17);
      this.headJointChild.addChild(this.headJointChildChild_1);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_4);
      this.headJointChildChild.addChild(this.headJointChildChildChild_7);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_10);
      this.bodyBaseChildChild_4.addChild(this.bodyBaseChildChildChild_4);
      this.bodyBase.addChild(this.bodyBaseChild_1);
      this.bodyBaseChildChild_18.addChild(this.bodyBaseChildChildChild_18);
      this.bodyBase.addChild(this.bodyBaseChild);
      this.headJointChild.addChild(this.headJointChildChild_6);
      this.bodyBaseChildChildChild.addChild(this.bodyBaseChildChildChildChild);
      this.bodyBaseChildChildChildChild_15.addChild(this.bodyBaseChildChildChildChildChild_6);
      this.bodyBaseChild_5.addChild(this.bodyBaseChildChild_23);
      this.bodyBaseChildChildChild_6.addChild(this.bodyBaseChildChildChildChild_2);
      this.bodyBaseChildChild_16.addChild(this.bodyBaseChildChildChild_16);
      this.headJointChild.addChild(this.headJointChildChild_10);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_3);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_8);
      this.bodyBase.addChild(this.bodyBaseChild_8);
      this.bodyBaseChildChild_9.addChild(this.bodyBaseChildChildChild_10);
      this.headJointChildChildChild_24.addChild(this.headJointChildChildChildChild_4);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_9);
      this.bodyBaseChildChildChildChild_15.addChild(this.bodyBaseChildChildChildChildChild_7);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_29);
      this.bodyBase.addChild(this.bodyBaseChild_9);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_17);
      this.bodyBase.addChild(this.bodyBaseChild_7);
      this.bodyBaseChildChild_13.addChild(this.bodyBaseChildChildChild_13);
      this.bodyBaseChildChild_27.addChild(this.bodyBaseChildChildChild_27);
      this.bodyBase.addChild(this.bodyBaseChild_3);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_13);
      this.bodyBaseChildChildChild_17.addChild(this.bodyBaseChildChildChildChild_10);
      this.headJointChildChildChild.addChild(this.headJointChildChildChildChild);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_14);
      this.bodyBaseChildChild_14.addChild(this.bodyBaseChildChildChild_14);
      this.bodyBaseChild_8.addChild(this.bodyBaseChildChild_27);
      this.bodyBaseChild_2.addChild(this.bodyBaseChildChild_7);
      this.bodyBaseChild_7.addChild(this.bodyBaseChildChild_26);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_15);
      this.headJointChildChild_10.addChild(this.headJointChildChildChild_20);
      this.bodyBaseChild_3.addChild(this.bodyBaseChildChild_20);
      this.headJointChildChild.addChild(this.headJointChildChildChild_10);
      this.bodyBaseChild_9.addChild(this.bodyBaseChildChild_29);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_14);
      this.headJointChildChildChild.addChild(this.headJointChildChildChildChild_1);
      this.headJoint.addChild(this.headJointChild);
      this.headJointChildChild.addChild(this.headJointChildChildChild_1);
      this.bodyBaseChildChildChildChild_2.addChild(this.bodyBaseChildChildChildChildChild_1);
      this.bodyBaseChildChildChildChild_4.addChild(this.bodyBaseChildChildChildChildChild_3);
      this.bodyBaseChildChildChild_27.addChild(this.bodyBaseChildChildChildChild_17);
      this.bodyBaseChild_6.addChild(this.bodyBaseChildChild_24);
      this.headJointChildChild_6.addChild(this.headJointChildChildChild_12);
      this.headJointChildChild.addChild(this.headJointChildChildChild_2);
      this.bodyBaseChildChildChild_4.addChild(this.bodyBaseChildChildChildChild_1);
      this.bodyBaseChildChild_15.addChild(this.bodyBaseChildChildChild_15);
      this.bodyBaseChildChildChild_19.addChild(this.bodyBaseChildChildChildChild_12);
      this.headJointChild.addChild(this.headJointChildChild_2);
      this.headJointChildChildChild_12.addChild(this.headJointChildChildChildChild_3);
      this.headJointChildChild.addChild(this.headJointChildChildChild_9);
      this.bodyBaseChildChildChildChild.addChild(this.bodyBaseChildChildChildChildChild);
      this.headJointChildChildChild_12.addChild(this.headJointChildChildChildChild_2);
      this.bodyBaseChild_4.addChild(this.bodyBaseChildChild_22);
      this.bodyBaseChildChild_6.addChild(this.bodyBaseChildChildChild_5);
      this.bodyBaseChildChild_7.addChild(this.bodyBaseChildChildChild_6);
      this.bodyBaseChildChildChild_18.addChild(this.bodyBaseChildChildChildChild_11);
    }

    public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
      this.headJoint.render(f5);
      this.bodyBase.render(f5);
    }

    public void setRotateAngle(ModelRenderer modelRenderer, float x, float y, float z) {
      modelRenderer.rotateAngleX = x;
      modelRenderer.rotateAngleY = y;
      modelRenderer.rotateAngleZ = z;
    }

    public void setRotationAngles(float f, float f1, float f2, float f3, float f4, float f5, Entity e) {
      super.setRotationAngles(f, f1, f2, f3, f4, f5, e);
      this.headJoint.rotateAngleY = f3 / 57.295776F;
      this.headJoint.rotateAngleX = f4 / 57.295776F;
    }
  }
}

