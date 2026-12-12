package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationEvents;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeMap;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The boss form of the plaguechanged maw. Roaring commits the boss to its casting position. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class EntityTheMadMow extends EntityPlaguechangedMaw {
    public static final double MAX_HEALTH = 1200000.0D;
    public static final float MAX_DAMAGE_PER_HIT = 12000.0F;
    public static final float MODEL_SCALE = 1.35F;
    public static final int PLAGUE_ROAR = 5;
    public static final int ROAR_TICKS = 100;
    public static final int ROAR_RELEASE_TICK = 40;
    public static final int WAVE_RADIUS = 16;
    public static final int WAVE_TICKS = 100;
    private static final int ROAR_COOLDOWN = 600;
    private static final String HEALTH_VERSION = "MadMowHealthVersion";
    private static final ResourceLocation LOOT = new ResourceLocation(Tags.MOD_ID, "entities/the_mad_mow");
    private static final IAttribute BOSS_HEALTH = new RangedAttribute(null,
            SharedMonsterAttributes.MAX_HEALTH.getName(), SharedMonsterAttributes.MAX_HEALTH.getDefaultValue(),
            0.0D, Double.MAX_VALUE).setDescription("Max Health").setShouldWatch(true);
    // Initialized lazily from the superclass constructor; do not reset this field in a field initializer.
    private AbstractAttributeMap bossAttributes;
    private final BossInfoServer bossInfo = new BossInfoServer(getDisplayName(), BossInfo.Color.PURPLE, BossInfo.Overlay.NOTCHED_10);
    private int roarCooldown = 100;

    public EntityTheMadMow(World world) {
        super(world);
        setSize(2.4F * MODEL_SCALE, 5.0F * MODEL_SCALE);
        enablePersistence();
        experienceValue = 100;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(MAX_HEALTH);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(16.0D);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(24.0D);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(52.0D);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
    }

    @Override
    public AbstractAttributeMap getAttributeMap() {
        if (bossAttributes == null) {
            bossAttributes = new AttributeMap() {
                @Override public IAttributeInstance registerAttribute(IAttribute attribute) {
                    // Same vanilla name preserves lookups, attribute modifiers, NBT and network synchronization.
                    return super.registerAttribute(attribute.equals(SharedMonsterAttributes.MAX_HEALTH) ? BOSS_HEALTH : attribute);
                }
            };
        }
        return bossAttributes;
    }

    /** Cap actual health damage after armor, potion effects, absorption and damage amplification. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void limitIncomingDamage(LivingDamageEvent event) {
        if (!(event.getEntityLiving() instanceof EntityTheMadMow)) return;
        float damage = event.getAmount();
        if (Float.isNaN(damage)) event.setAmount(0.0F);
        else if (damage > MAX_DAMAGE_PER_HIT) event.setAmount(MAX_DAMAGE_PER_HIT);
    }

    @Override public float getMawScale() { return MODEL_SCALE; }
    @Override public double getBreathRange() { return 40.0D; }
    @Override public double getBreathRadius() { return 1.8D; }
    @Override protected float getBreathDamage() { return 10.0F; }
    @Override protected double getMeleeReach() { return 6.0D; }
    @Override protected float getSlamRadius() { return 6.0F; }
    @Override protected float getSlamDamage() { return 28.0F; }
    @Override protected int getVolleyInterval() { return 4; }
    @Override public boolean isNonBoss() { return false; }
    @Override protected ResourceLocation getLootTable() { return LOOT; }

    @Override
    protected boolean trySpecialAction(EntityLivingBase target, double distanceSq) {
        if (roarCooldown > 0 || distanceSq > WAVE_RADIUS * WAVE_RADIUS || !beginAction(PLAGUE_ROAR, target)) return false;
        // Commit the cooldown up front so reloading or interrupting a cast cannot replay it.
        roarCooldown = ROAR_COOLDOWN;
        return true;
    }

    @Override
    protected int updateSpecialAction(int action, int elapsed) {
        if (action != PLAGUE_ROAR || !(world instanceof WorldServer)) return 0;
        WorldServer server = (WorldServer) world;
        if (elapsed < ROAR_RELEASE_TICK && elapsed % 4 == 0) {
            server.spawnParticle(EnumParticleTypes.SPELL_MOB, posX, posY + height * 0.72D, posZ,
                    12, width * 0.45D, 0.6D, width * 0.45D, 0.08D);
        }
        if (elapsed == ROAR_RELEASE_TICK) {
            playSound(SoundEvents.ENTITY_ENDERDRAGON_GROWL, 2.4F, 0.55F);
            ArcaneDetonationEvents.startPlagueWave(server, getPosition(), WAVE_RADIUS, WAVE_TICKS);
        }
        return ROAR_TICKS;
    }

    @Override
    public void onLivingUpdate() {
        if (!world.isRemote && roarCooldown > 0) roarCooldown--;
        super.onLivingUpdate();
        if (!world.isRemote) bossInfo.setPercent(MathHelper.clamp(getHealth() / getMaxHealth(), 0, 1));
    }

    @Override public void addTrackingPlayer(EntityPlayerMP player) {
        super.addTrackingPlayer(player);
        bossInfo.addPlayer(player);
    }

    @Override public void removeTrackingPlayer(EntityPlayerMP player) {
        super.removeTrackingPlayer(player);
        bossInfo.removePlayer(player);
    }

    @Override public void setCustomNameTag(String name) {
        super.setCustomNameTag(name);
        bossInfo.setName(getDisplayName());
    }

    @Override public void onDeath(DamageSource source) {
        bossInfo.setVisible(false);
        super.onDeath(source);
    }

    @Override public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger(HEALTH_VERSION, 1);
        tag.setInteger("RoarCooldown", roarCooldown);
    }

    @Override public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        IAttributeInstance health = getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        if (tag.getInteger(HEALTH_VERSION) < 1 && health.getBaseValue() == 800.0D) {
            float fraction = MathHelper.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F);
            health.setBaseValue(MAX_HEALTH);
            setHealth(getMaxHealth() * fraction);
        }
        roarCooldown = tag.hasKey("RoarCooldown") ? MathHelper.clamp(tag.getInteger("RoarCooldown"), 0, ROAR_COOLDOWN) : 100;
        bossInfo.setName(getDisplayName());
        bossInfo.setPercent(MathHelper.clamp(getHealth() / getMaxHealth(), 0, 1));
    }
}
