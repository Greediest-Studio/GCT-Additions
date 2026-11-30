package com.shiver.gct_additions.common.entity.starland;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.misc.GctAdditionsCreativeTab;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIAttackRanged;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.conditions.LootConditionManager;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class StarlandEntities {
    public static final ResourceLocation GUARDIAN_ID = id("starland_guardian");
    public static final ResourceLocation WIZARD_ID = id("starland_wizard");
    public static final Item AERONOUS_SHARD = new Item().setRegistryName(id("aeronous_shard"))
            .setTranslationKey("aeronous_shard").setCreativeTab(GctAdditionsCreativeTab.TAB);
    private static final ResourceLocation DRAGONFLY_LOOT = loot("starland_dragonfly");
    private static final ResourceLocation WANDERER_LOOT = loot("starland_wanderer");
    private static final ResourceLocation GUARDIAN_LOOT = loot("starland_guardian");
    private static final ResourceLocation WIZARD_LOOT = loot("starland_wizard");
    private static final ResourceLocation GOLEM_LOOT = loot("aeronous_golem");

    private StarlandEntities() {}

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(AERONOUS_SHARD);
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().registerAll(
                entry(Dragonfly.class, id("starland_dragonfly"), 100, 0x315a63, 0x81d8c8),
                entry(Wanderer.class, id("starland_wanderer"), 101, 0x29293e, 0xac7695),
                entry(Guardian.class, GUARDIAN_ID, 102, 0x35476e, 0xf7de89),
                entry(Wizard.class, WIZARD_ID, 103, 0x4d346b, 0xc6efff),
                entry(Golem.class, id("aeronous_golem"), 104, 0x535d7d, 0xb9eafa));
        LootConditionManager.registerCondition(new ItemPresent.Serializer());
    }

    public static void registerSpawns(Biome[] allBiomes, Biome[] woodlandBiomes) {
        EntityRegistry.addSpawn(Dragonfly.class, 11, 4, 6, EnumCreatureType.CREATURE, woodlandBiomes);
        EntityRegistry.addSpawn(Wanderer.class, 35, 1, 2, EnumCreatureType.MONSTER, allBiomes);
        EntityRegistry.addSpawn(Guardian.class, 16, 1, 2, EnumCreatureType.MONSTER, allBiomes);
        EntityRegistry.addSpawn(Wizard.class, 16, 1, 2, EnumCreatureType.MONSTER, allBiomes);
        EntityRegistry.addSpawn(Golem.class, 8, 1, 1, EnumCreatureType.MONSTER, allBiomes);
    }

    private static EntityEntry entry(Class<? extends Entity> type, ResourceLocation key, int id, int primary, int secondary) {
        return EntityEntryBuilder.create().entity(type).id(key, id).name(key.getPath())
                .tracker(80, 3, true).egg(primary, secondary).build();
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(Tags.MOD_ID, path);
    }

    private static ResourceLocation loot(String path) {
        return LootTableList.register(id("entities/" + path));
    }

    public static final class Dragonfly extends EntityAnimal {
        public Dragonfly(World world) {
            super(world);
            setSize(0.65F, 0.35F);
            setNoGravity(true);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(4);
        }

        @Override
        protected void initEntityAI() {
            tasks.addTask(1, new Fly(this, false));
        }

        @Override
        public boolean getCanSpawnHere() {
            BlockPos pos = new BlockPos(this);
            return world.getBlockState(pos.down()).getMaterial().isSolid() && !world.containsAnyLiquid(getEntityBoundingBox());
        }

        @Override
        public int getMaxSpawnedInChunk() {
            return 6;
        }

        @Override
        public boolean canMateWith(EntityAnimal other) {
            return false;
        }

        @Override
        public EntityAgeable createChild(EntityAgeable breedingPartner) {
            return null;
        }

        @Override
        public boolean isBreedingItem(ItemStack stack) {
            return false;
        }

        @Override
        public void travel(float strafe, float vertical, float forward) {
            fly(this);
        }

        @Override
        public void fall(float distance, float multiplier) {}

        @Override
        protected ResourceLocation getLootTable() {
            return DRAGONFLY_LOOT;
        }
    }

    public static final class Wanderer extends Hostile {
        public Wanderer(World world) {
            super(world);
            setSize(0.65F, 1.93F);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            stats(30, 8, 0.27);
        }

        @Override
        protected ResourceLocation getLootTable() {
            return WANDERER_LOOT;
        }
    }

    public static final class Guardian extends Hostile {
        public Guardian(World world) {
            super(world);
            setSize(0.95F, 1.82F);
            setNoGravity(true);
        }

        @Override
        protected void addAttackTask() {
            tasks.addTask(1, new Fly(this, true));
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            stats(80, 10, 0.28);
        }

        @Override
        public void travel(float strafe, float vertical, float forward) {
            fly(this);
        }

        @Override
        public void fall(float distance, float multiplier) {}

        @Override
        protected ResourceLocation getLootTable() {
            return GUARDIAN_LOOT;
        }
    }

    public static final class Wizard extends Hostile implements IRangedAttackMob {
        public Wizard(World world) {
            super(world);
            setSize(0.68F, 2.0F);
        }

        @Override
        protected void addAttackTask() {
            tasks.addTask(1, new EntityAIAttackRanged(this, 1.0, 40, 14.0F));
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            stats(80, 4, 0.24);
        }

        @Override
        public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
            if (!(world instanceof WorldServer) || !getEntitySenses().canSee(target)) {
                return;
            }
            Vec3d start = getPositionEyes(1.0F);
            Vec3d end = target.getPositionVector().add(0, target.height * 0.68, 0);
            WorldServer server = (WorldServer) world;
            int samples = Math.max(2, MathHelper.ceil(start.distanceTo(end) * 4));
            Vec3d delta = end.subtract(start).scale(1.0 / samples);
            for (int i = 0; i <= samples; i++) {
                Vec3d point = start.add(delta.scale(i));
                server.spawnParticle(EnumParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0.02, 0.02, 0.02, 0);
            }
            swingArm(EnumHand.MAIN_HAND);
            playSound(SoundEvents.EVOCATION_ILLAGER_CAST_SPELL, 1.0F, 1.15F);
            target.attackEntityFrom(new EntityDamageSource("starland_beam", this).setMagicDamage(), 4);
        }

        @Override
        public void setSwingingArms(boolean swingingArms) {}

        @Override
        protected ResourceLocation getLootTable() {
            return WIZARD_LOOT;
        }
    }

    public static final class Golem extends Hostile {
        public Golem(World world) {
            super(world);
            setSize(1.35F, 2.85F);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            stats(120, 16, 0.22);
            getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.75);
        }

        @Override
        public boolean getCanSpawnHere() {
            return super.getCanSpawnHere() && (world.getMoonPhase() == 0 || rand.nextInt(4) == 0);
        }

        @Override
        public int getMaxSpawnedInChunk() {
            return 1;
        }

        @Override
        protected ResourceLocation getLootTable() {
            return GOLEM_LOOT;
        }
    }

    private abstract static class Hostile extends EntityMob {
        Hostile(World world) {
            super(world);
        }

        @Override
        protected void initEntityAI() {
            addAttackTask();
            tasks.addTask(3, new EntityAISwimming(this));
            tasks.addTask(5, new EntityAIWanderAvoidWater(this, 0.9));
            tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 10));
            tasks.addTask(7, new EntityAILookIdle(this));
            targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
            targetTasks.addTask(2, new EntityAINearestAttackableTarget<>(this, EntityPlayer.class, true));
        }

        protected void addAttackTask() {
            tasks.addTask(1, new EntityAIAttackMelee(this, 1.05, true));
        }

        protected final void stats(double health, double damage, double speed) {
            getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(health);
            getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(damage);
            getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(speed);
            getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24);
            experienceValue = 8;
        }
    }

    private static void fly(EntityLiving entity) {
        if (!entity.world.isRemote) {
            entity.move(MoverType.SELF, entity.motionX, entity.motionY, entity.motionZ);
        }
        entity.motionX *= 0.8;
        entity.motionY *= 0.8;
        entity.motionZ *= 0.8;
    }

    private static final class Fly extends EntityAIBase {
        private final EntityLiving entity;
        private final boolean guardian;
        private Vec3d destination;
        private int changeDelay;
        private int attackDelay;

        Fly(EntityLiving entity, boolean guardian) {
            this.entity = entity;
            this.guardian = guardian;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return true;
        }

        @Override
        public void updateTask() {
            World world = entity.world;
            EntityLivingBase target = entity.getAttackTarget();
            Vec3d here = entity.getPositionVector();
            if (target != null && target.isEntityAlive()) {
                entity.getLookHelper().setLookPositionWithEntity(target, 30, 30);
                if (--attackDelay <= 0 && entity.getDistanceSq(target) < 3.3 && entity.getEntitySenses().canSee(target)) {
                    entity.swingArm(EnumHand.MAIN_HAND);
                    entity.attackEntityAsMob(target);
                    attackDelay = 20;
                }
                destination = target.getPositionVector().add(0, 0.35, 0);
            } else if (--changeDelay <= 0 || destination == null || entity.collidedHorizontally) {
                Random random = entity.getRNG();
                double x = here.x + random.nextInt(9) - 4;
                double z = here.z + random.nextInt(9) - 4;
                BlockPos column = new BlockPos(x, here.y, z);
                if (!world.isBlockLoaded(column)) {
                    return;
                }
                int floor = world.getTopSolidOrLiquidBlock(column).getY();
                double y = Math.min(floor + 1.0 + random.nextDouble() * 2.3, world.getHeight() - entity.height - 1);
                destination = new Vec3d(x, y, z);
                entity.getLookHelper().setLookPosition(x, y, z, 20, 20);
                changeDelay = 25 + random.nextInt(40);
            }
            if (destination == null) {
                return;
            }
            Vec3d offset = destination.subtract(here);
            if (offset.lengthSquared() > 0.25) {
                Vec3d speed = offset.normalize().scale(guardian ? 0.06 : 0.046);
                entity.motionX += speed.x;
                entity.motionY += speed.y;
                entity.motionZ += speed.z;
                float yaw = (float) (MathHelper.atan2(-offset.x, offset.z) * (180 / Math.PI));
                entity.rotationYaw += MathHelper.clamp(MathHelper.wrapDegrees(yaw - entity.rotationYaw), -12, 12);
            }
        }
    }

    private static final class ItemPresent implements LootCondition {
        private final ResourceLocation item;

        ItemPresent(ResourceLocation item) {
            this.item = item;
        }

        @Override
        public boolean testCondition(Random random, LootContext context) {
            return ForgeRegistries.ITEMS.containsKey(item);
        }

        private static final class Serializer extends LootCondition.Serializer<ItemPresent> {
            Serializer() {
                super(id("item_present"), ItemPresent.class);
            }

            @Override
            public void serialize(JsonObject json, ItemPresent condition, JsonSerializationContext context) {
                json.addProperty("item", condition.item.toString());
            }

            @Override
            public ItemPresent deserialize(JsonObject json, JsonDeserializationContext context) {
                return new ItemPresent(new ResourceLocation(JsonUtils.getString(json, "item")));
            }
        }
    }
}
