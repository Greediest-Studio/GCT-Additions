package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.client.render.RenderBeholder;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import com.shiver.gct_additions.common.blocks.BlockBlueFire;
import com.shiver.gct_additions.common.potions.PotionStop;
import com.shiver.gct_additions.common.potions.PotionZjarugothDamage;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.RegistryNamespaced;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class EntityZjarugoth {


  private Biome[] allbiomes(RegistryNamespaced<ResourceLocation, Biome> in) {
    Iterator<Biome> itr = in.iterator();
    ArrayList<Biome> ls = new ArrayList<>();
    while (itr.hasNext())
      ls.add(itr.next());
    return ls.<Biome>toArray(new Biome[ls.size()]);
  }

  @SideOnly(Side.CLIENT)
  public static void registerRenderers(FMLPreInitializationEvent event) {
    RenderingRegistry.registerEntityRenderingHandler(ZjarugothEntity.class,
        manager -> new RenderBeholder<>(manager, "zjarugoth", ZjarugothEntity.MODEL_SCALE, 0.8F,
            ZjarugothEntity.MODEL_BASE_Y));
  }

  public static class ZjarugothEntity extends EntityMob {
    private static final ResourceLocation LOOT_TABLE = new ResourceLocation(Tags.MOD_ID, "entities/zjarugoth");
    public static final int ROAR_ANIMATION_TICKS = 112;
    private static final int ROAR_WINDUP_TICKS = 11;
    private static final byte ROAR_STATUS = 66;
    private static final double FOLLOW_RANGE = 32.0D;
    private static final DataParameter<Integer> SOUL_BEAM_EYES =
        EntityDataManager.createKey(ZjarugothEntity.class, DataSerializers.VARINT);
    private static final int SOUL_BEAM_CHARGE = 20;
    private static final int SOUL_BEAM_COOLDOWN = 100;
    private static final double SOUL_BEAM_MIN_RANGE_SQ = 8.0D * 8.0D;
    private static final double SOUL_BEAM_MAX_RANGE_SQ = 64.0D * 64.0D;
    private static final float MODEL_SCALE = 0.90F;
    // The lowest resting jaw cuboid starts at model Y=9 and the idle hover moves it by 1.5 pixels.
    private static final float MODEL_BASE_Y = 7.5F;
    // Eye fronts in model pixels, in eyestalk_01 through eyestalk_08 order.
    private static final Vec3d[] SOUL_BEAM_ORIGINS = {
        new Vec3d(-28, 65, -12), new Vec3d(-10, 73, -6), new Vec3d(11, 75, 0),
        new Vec3d(27, 65, -9), new Vec3d(34, 44, -10), new Vec3d(-36, 42, -9),
        new Vec3d(-29, 25, -2), new Vec3d(32, 27, -2)
    };
    private final BossInfoServer bossInfo;
    private EntityPlayer soulBeamTarget;
    private int soulBeamCharge;
    private int soulBeamCooldown;
    private int roarTicks;

    public ZjarugothEntity(World world) {
      super(world);
      this.bossInfo = new BossInfoServer(getDisplayName(), BossInfo.Color.BLUE, BossInfo.Overlay.NOTCHED_6);
      setSize(2.6F, 2.7F);
      setPosition(this.posX, this.posY, this.posZ);
      this.experienceValue = 100;
      this.isImmuneToFire = true;
      setNoAI(false);
      enablePersistence();
      this.navigator = (PathNavigate)new PathNavigateFlying((EntityLiving)this, this.world);
      this.moveHelper = new ChaseFlightHelper(this);
    }

    @Override
    protected void entityInit() {
      super.entityInit();
      this.dataManager.register(SOUL_BEAM_EYES, 0);
    }

    public int getSoulBeamEyes() {
      return this.dataManager.get(SOUL_BEAM_EYES);
    }

    @Override
    public float getEyeHeight() {
      return (39.5F - MODEL_BASE_Y) * MODEL_SCALE / 16.0F;
    }

    public int getRoarTicks() {
      return this.roarTicks;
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
    public void handleStatusUpdate(byte id) {
      if (id == ROAR_STATUS) {
        this.roarTicks = ROAR_ANIMATION_TICKS;
      } else {
        super.handleStatusUpdate(id);
      }
    }

    protected void initEntityAI() {
      super.initEntityAI();
      this.tasks.addTask(1, new EntityAIFlyingChaseAttack(this, 1.05D, Double.POSITIVE_INFINITY, 12));
      this.tasks.addTask(2, (EntityAIBase)new EntityAIWander((EntityCreature)this, 3.0D, 20) {
            protected Vec3d getPosition() {
              Random random = EntityZjarugoth.ZjarugothEntity.this.getRNG();
              double dir_x = EntityZjarugoth.ZjarugothEntity.this.posX + ((random.nextFloat() * 2.0F - 1.0F) * 16.0F);
              double dir_y = EntityZjarugoth.ZjarugothEntity.this.posY + ((random.nextFloat() * 2.0F - 1.0F) * 16.0F);
              double dir_z = EntityZjarugoth.ZjarugothEntity.this.posZ + ((random.nextFloat() * 2.0F - 1.0F) * 16.0F);
              return new Vec3d(dir_x, dir_y, dir_z);
            }
          });
      this.tasks.addTask(4, (EntityAIBase)new EntityAILookIdle((EntityLiving)this));
      this.targetTasks.addTask(5, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, 0, false, false, null));
      this.targetTasks.addTask(6, (EntityAIBase)new EntityAIHurtByTarget((EntityCreature)this, false, new Class[0]));
    }

    public EnumCreatureAttribute getCreatureAttribute() {
      return EnumCreatureAttribute.UNDEFINED;
    }

    protected boolean canDespawn() {
      return false;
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

    public void fall(float l, float d) {}

    public boolean attackEntityFrom(DamageSource source, float amount) {
      if (PlagueFaction.isFriendlyDamage(this, source)) return false;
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
      boolean accepted = super.attackEntityFrom(source, amount);
      if (accepted && !this.world.isRemote && isEntityAlive() && this.rand.nextDouble() < 0.02D) {
        applyPotionToNearbyPlayers(128.0D, PotionStop.potion, 60, 0, false, false);
      }
      return accepted;
    }

    public void onDeath(DamageSource source) {
      super.onDeath(source);
      sendMessageToNearbyPlayers(64.0D, "<Zjarugoth>不好意思，我似乎不是一个合格的旧日支配者。");
    }

    public void onEntityUpdate() {
      super.onEntityUpdate();
      if (!this.world.isRemote && isEntityAlive()) {
        if (!getActivePotionEffects().isEmpty()) clearActivePotions();
        runZjarugothSkills();
        updateSoulBeam();
      }
    }

    private void updateSoulBeam() {
      if (this.soulBeamCharge > 0) {
        EntityPlayer target = this.soulBeamTarget;
        if (!isEntityAlive() || !canFireSoulBeamAt(target)) {
          endSoulBeam();
          return;
        }
        this.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        if (--this.soulBeamCharge == 0) {
          fireSoulBeam((WorldServer) this.world, target, getSoulBeamEyes());
          endSoulBeam();
        }
        return;
      }
      if (this.soulBeamCooldown > 0) {
        this.soulBeamCooldown--;
        return;
      }

      EntityLivingBase target = getAttackTarget();
      if (this.roarTicks == 0 && isEntityAlive() && target instanceof EntityPlayer
          && canFireSoulBeamAt((EntityPlayer) target)
          && getDistanceSq(target) > SOUL_BEAM_MIN_RANGE_SQ && canEntityBeSeen(target)) {
        this.soulBeamTarget = (EntityPlayer) target;
        this.soulBeamCharge = SOUL_BEAM_CHARGE;
        this.dataManager.set(SOUL_BEAM_EYES, selectSoulBeamEyes(this.rand));
        this.playSound(SoundEvents.EVOCATION_ILLAGER_PREPARE_ATTACK, 1.5F, 0.65F);
      }
    }

    static int selectSoulBeamEyes(Random random) {
      int mask = 0;
      int count = 2 + random.nextInt(5);
      while (Integer.bitCount(mask) < count) {
        mask |= 1 << random.nextInt(SOUL_BEAM_ORIGINS.length);
      }
      return mask;
    }

    private boolean canFireSoulBeamAt(EntityPlayer player) {
      return player != null && player.world == this.world && player.isEntityAlive()
          && !player.isSpectator() && !player.capabilities.disableDamage
          && getDistanceSq(player) <= SOUL_BEAM_MAX_RANGE_SQ;
    }

    private void endSoulBeam() {
      this.dataManager.set(SOUL_BEAM_EYES, 0);
      this.soulBeamTarget = null;
      this.soulBeamCharge = 0;
      this.soulBeamCooldown = SOUL_BEAM_COOLDOWN;
    }

    private void fireSoulBeam(WorldServer server, EntityPlayer target, int eyes) {
      Vec3d aim = target.getPositionVector().add(0.0D, target.height * 0.6D, 0.0D);
      Vec3d center = getPositionEyes(1.0F);
      float radians = (float) Math.PI / 180.0F;
      float yaw = this.renderYawOffset + MathHelper.clamp(
          this.rotationYawHead - this.renderYawOffset, -55.0F, 55.0F) * 0.65F;
      float pitch = MathHelper.clamp(this.rotationPitch, -35.0F, 35.0F) * 0.45F * radians;
      int hits = 0;
      for (int eye = 0; eye < SOUL_BEAM_ORIGINS.length; eye++) {
        if ((eyes & (1 << eye)) == 0) {
          continue;
        }
        Vec3d offset = SOUL_BEAM_ORIGINS[eye];
        Vec3d origin = new Vec3d(offset.x, offset.y - 33.0D, -offset.z).rotatePitch(-pitch)
            .add(0.0D, 33.0D - MODEL_BASE_Y, 0.0D).rotateYaw(-yaw * radians)
            .scale(MODEL_SCALE / 16.0D).add(getPositionVector());
        if (traceSoulBeam(center, origin) != null) {
          continue;
        }
        RayTraceResult obstacle = traceSoulBeam(origin, aim);
        spawnSoulBeam(server, origin, obstacle == null ? aim : obstacle.hitVec);
        if (obstacle == null) {
          hits++;
        }
      }
      if (hits > 0) {
        // Apply the simultaneous hits together so vanilla damage immunity does not swallow identical beams.
        target.attackEntityFrom(new EntityDamageSource("zjarugoth_soul_beam", this)
            .setDamageBypassesArmor().setMagicDamage(), 5.0F * hits);
      }
      this.playSound(SoundEvents.EVOCATION_ILLAGER_CAST_SPELL, 1.5F, 0.8F);
    }

    private RayTraceResult traceSoulBeam(Vec3d start, Vec3d end) {
      return this.world.rayTraceBlocks(start, end, false, true, false);
    }

    private static void spawnSoulBeam(WorldServer server, Vec3d start, Vec3d end) {
      int steps = MathHelper.clamp(MathHelper.ceil(start.distanceTo(end) * 2.5D), 1, 64);
      Vec3d step = end.subtract(start).scale(1.0D / steps);
      for (int i = 0; i <= steps; i++) {
        Vec3d pos = start.add(step.scale(i));
        server.spawnParticle(EnumParticleTypes.SPELL_MOB, true, pos.x, pos.y, pos.z,
            0, 0.23D, 0.62D, 1.0D, 1.0D);
        if (i % 4 == 0) {
          server.spawnParticle(EnumParticleTypes.END_ROD, true, pos.x, pos.y, pos.z,
              1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
      }
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
      return false;
    }

    private void runZjarugothSkills() {
      if (this.rand.nextDouble() < 0.005D) {
        sendMessageToNearbyPlayers(64.0D, "<Zjarugoth>哈，你似乎认为我比扎哈尔那家伙弱？");
      }
      if (this.rand.nextDouble() < 0.008D) {
        sendMessageToNearbyPlayers(64.0D, "<Zjarugoth>Ymg' uaaah ya lloigazath!");
        createRandomExplosion();
      }
      if (this.rand.nextDouble() < 0.008D && isEntityAlive() && this.roarTicks == 0 && this.soulBeamCharge == 0) {
        this.roarTicks = ROAR_ANIMATION_TICKS;
        this.world.setEntityState(this, ROAR_STATUS);
        playRoar();
      }
      if (this.rand.nextDouble() < 0.002D) {
        sendMessageToNearbyPlayers(64.0D, "<Zjarugoth>Fm'latghor, fm'latgh!");
        placeBlueFireRing();
      }
    }

    private void playRoar() {
      sendMessageToNearbyPlayers(64.0D, "<Zjarugoth>Ymg' uaaah ya lloigazath!");
      SoundEvent roar = SoundEvent.REGISTRY.getObject(new ResourceLocation("gct_additions:zjarugoth_roar"));
      if (roar != null) {
        this.world.playSound(null, this.posX, this.posY, this.posZ, roar, SoundCategory.NEUTRAL, 4.0F, 1.0F);
      }
    }

    private void createRandomExplosion() {
      int x = (int)this.posX + (this.rand.nextBoolean() ? 6 : -6) + this.rand.nextInt(10);
      int y = (int)this.posY - 5 + this.rand.nextInt(10);
      int z = (int)this.posZ + (this.rand.nextBoolean() ? 6 : -6) + this.rand.nextInt(10);
      boolean mobGriefing = net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(this.world, this);
      this.world.createExplosion(this, x, y, z, 4.0F, mobGriefing);
    }

    private void placeBlueFireRing() {
      if (!net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(this.world, this)) {
        return;
      }
      BlockPos center = getPosition().up(6);
      int[][] offsets = {
          { 3, 0 }, { 3, 1 }, { 3, -1 }, { -3, 0 }, { -3, 1 }, { -3, -1 },
          { 0, 3 }, { 1, 3 }, { -1, 3 }, { 0, -3 }, { 1, -3 }, { -1, -3 },
          { 2, 2 }, { -2, 2 }, { 2, -2 }, { -2, -2 }
      };
      for (int[] offset : offsets) {
        BlockBlueFire.summon(this.world, center.add(offset[0], 0, offset[1]));
      }
    }

    private void sendMessageToNearbyPlayers(double radius, String message) {
      if (this.world.isRemote) {
        return;
      }
      AxisAlignedBB area = new AxisAlignedBB(getPosition()).grow(radius);
      double maxDistance = radius * radius;
      TextComponentString component = new TextComponentString(message);
      for (EntityPlayer player : this.world.getEntitiesWithinAABB(EntityPlayer.class, area,
          player -> player.getDistanceSq(this) <= maxDistance)) {
        player.sendMessage(component);
      }
    }

    private void applyPotionToNearbyPlayers(double radius, Potion potion, int ticks, int amplifier,
        boolean ambient, boolean particles) {
      if (this.world.isRemote || potion == null) {
        return;
      }
      AxisAlignedBB area = new AxisAlignedBB(getPosition()).grow(radius);
      double maxDistance = radius * radius;
      for (EntityPlayer player : this.world.getEntitiesWithinAABB(EntityPlayer.class, area,
          player -> player.getDistanceSq(this) <= maxDistance)) {
        player.addPotionEffect(new PotionEffect(potion, ticks, amplifier, ambient, particles));
      }
    }

    protected void applyEntityAttributes() {
      super.applyEntityAttributes();
      getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(FOLLOW_RANGE);
      if (getEntityAttribute(SharedMonsterAttributes.ARMOR) != null)
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(6.0D);
      if (getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED) != null)
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.4D);
      if (getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH) != null)
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(108000.0D);
      if (getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE) != null)
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(15.0D);
      getAttributeMap().registerAttribute(SharedMonsterAttributes.FLYING_SPEED);
      getEntityAttribute(SharedMonsterAttributes.FLYING_SPEED).setBaseValue(0.4D);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
      super.readEntityFromNBT(tag);
      IAttributeInstance range = getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE);
      // Old saves retain the inherited vanilla follow range in their attribute list.
      if (range.getBaseValue() == 16.0D) {
        range.setBaseValue(FOLLOW_RANGE);
      }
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

    public void onUpdate() {
      if (this.roarTicks > 0 && --this.roarTicks == ROAR_ANIMATION_TICKS - ROAR_WINDUP_TICKS
          && !this.world.isRemote && isEntityAlive()) {
        applyPotionToNearbyPlayers(64.0D, PotionZjarugothDamage.potion, 1, 0, false, false);
      }
      super.onUpdate();
      setNoGravity(true);
      this.bossInfo.setPercent(getHealth() / getMaxHealth());
    }

    protected void updateFallState(double y, boolean onGroundIn, IBlockState state, BlockPos pos) {}

    public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
    }
  }

  private static final class ChaseFlightHelper extends EntityFlyHelper {
    private static final float TURN_RATE = 25.0F;
    private static final double STEERING = 0.4D;

    ChaseFlightHelper(ZjarugothEntity boss) {
      super(boss);
    }

    @Override
    public void onUpdateMoveHelper() {
      EntityLivingBase target = this.entity.getAttackTarget();
      if (target == null || !target.isEntityAlive()) {
        super.onUpdateMoveHelper();
        return;
      }

      this.entity.setAIMoveSpeed(0.0F);
      this.entity.setMoveStrafing(0.0F);
      this.entity.setMoveVertical(0.0F);
      this.entity.setNoGravity(true);
      Vec3d eyes = target.getPositionEyes(1.0F);
      double dx = eyes.x - this.entity.posX;
      double dz = eyes.z - this.entity.posZ;
      if (dx * dx + dz * dz > 1.0E-7D) {
        float yaw = (float) Math.toDegrees(MathHelper.atan2(dz, dx)) - 90.0F;
        this.entity.rotationYaw = limitAngle(this.entity.rotationYaw, yaw, TURN_RATE);
      }
      this.entity.getLookHelper().setLookPositionWithEntity(target, TURN_RATE, TURN_RATE);

      // Airborne movement normalizes the vanilla forward input. Steer the boss's velocity instead.
      Vec3d velocity = Vec3d.ZERO;
      if (this.action == Action.MOVE_TO) {
        this.action = Action.WAIT;
        Vec3d offset = new Vec3d(this.posX - this.entity.posX, this.posY - this.entity.posY,
            this.posZ - this.entity.posZ);
        double flightSpeed = this.speed * this.entity.getEntityAttribute(SharedMonsterAttributes.FLYING_SPEED)
            .getAttributeValue();
        velocity = offset.normalize().scale(Math.min(flightSpeed, offset.length() * 0.25D));
      }
      this.entity.motionX += (velocity.x - this.entity.motionX) * STEERING;
      this.entity.motionY += (velocity.y - this.entity.motionY) * STEERING;
      this.entity.motionZ += (velocity.z - this.entity.motionZ) * STEERING;
    }
  }
}
