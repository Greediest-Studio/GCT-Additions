package com.shiver.gct_additions.common.entity;

import com.shinoow.abyssalcraft.api.AbyssalCraftAPI;
import com.shinoow.abyssalcraft.api.block.ACBlocks;
import com.shinoow.abyssalcraft.api.entity.EntityUtil;
import com.shinoow.abyssalcraft.common.blocks.BlockACStone;
import com.shinoow.abyssalcraft.common.blocks.BlockShoggothOoze;
import com.shinoow.abyssalcraft.common.entity.EntityAbyssalZombie;
import com.shinoow.abyssalcraft.common.entity.EntityAcidProjectile;
import com.shinoow.abyssalcraft.common.entity.EntityDepthsGhoul;
import com.shinoow.abyssalcraft.common.entity.EntityDreadSpawn;
import com.shinoow.abyssalcraft.common.entity.EntityDreadguard;
import com.shinoow.abyssalcraft.common.entity.EntityDreadling;
import com.shinoow.abyssalcraft.common.entity.EntityGatekeeperMinion;
import com.shinoow.abyssalcraft.common.entity.EntityLesserShoggoth;
import com.shinoow.abyssalcraft.common.entity.EntityOmotholGhoul;
import com.shinoow.abyssalcraft.common.entity.EntityOmotholWarden;
import com.shinoow.abyssalcraft.common.entity.EntityRemnant;
import com.shinoow.abyssalcraft.common.entity.EntitySkeletonGoliath;
import com.shinoow.abyssalcraft.common.entity.ai.EntityAIWorship;
import com.shinoow.abyssalcraft.common.entity.demon.EntityDemonPig;
import com.shinoow.abyssalcraft.common.handlers.AbyssalCraftEventHooks;
import com.shinoow.abyssalcraft.common.items.armor.ItemEthaxiumArmor;
import com.shinoow.abyssalcraft.lib.ACConfig;
import com.shinoow.abyssalcraft.lib.ACSounds;
import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.entity.EntityDarkerLesserShoggoth.DarkerLesserShoggothEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

final class DarkerShoggothCompat {
    private static final DamageSource FALLBACK_ACID =
            new DamageSource("gct_additions.shoggoth_acid").setDamageBypassesArmor().setDamageIsAbsolute();

    private DarkerShoggothCompat() {
    }

    static boolean hardcore() {
        return installed() && AbyssalCraft.hardcore();
    }

    static double damageAmplifier() {
        return installed() ? AbyssalCraft.damageAmplifier() : 1.0D;
    }

    static int acidSpitFrequency() {
        return installed() ? AbyssalCraft.acidSpitFrequency() : 120;
    }

    static boolean projectileImmune() {
        return !installed() || AbyssalCraft.projectileImmune();
    }

    static boolean consumesItems() {
        return installed() && AbyssalCraft.consumesItems();
    }

    static boolean leavesOoze() {
        return installed() && AbyssalCraft.leavesOoze();
    }

    static boolean isPrey(EntityLivingBase target) {
        if (installed()) {
            return AbyssalCraft.isPrey(target);
        }
        return target instanceof EntityAnimal || target instanceof EntityAmbientCreature
                || target instanceof EntityWaterMob || target instanceof EntitySpider;
    }

    static boolean isNativeShoggoth(Entity entity) {
        return installed() && AbyssalCraft.isNativeShoggoth(entity);
    }

    static boolean isRadiationDamage(DamageSource source) {
        return installed() && AbyssalCraft.isRadiationDamage(source);
    }

    static boolean isNativeAcid(DamageSource source) {
        return installed() && AbyssalCraft.isNativeAcid(source);
    }

    static void applyCoraliumPlague(EntityLivingBase target) {
        if (installed()) {
            AbyssalCraft.applyCoraliumPlague(target);
        }
    }

    static void placeOoze(World world, BlockPos pos, boolean mayThicken) {
        if (leavesOoze()) {
            AbyssalCraft.placeOoze(world, pos, mayThicken);
        }
    }

    static SoundEvent sound(String action) {
        if (installed()) {
            SoundEvent sound = AbyssalCraft.sound(action);
            if (sound != null) {
                return sound;
            }
        }
        switch (action) {
            case "ambient":
            case "hurt":
            case "death":
                return SoundEvent.REGISTRY.getObject(new ResourceLocation(Tags.MOD_ID, "shoggoth_" + action));
            default:
                return null;
        }
    }

    static EntityThrowable createAcidProjectile(World world, EntityLivingBase shooter) {
        return installed() ? AbyssalCraft.createAcidProjectile(world, shooter) : null;
    }

    static EntityAIBase createWorshipGoal(EntityCreature creature) {
        return installed() ? AbyssalCraft.createWorshipGoal(creature) : null;
    }

    static void addWatchGoals(EntityLiving entity, EntityAITasks tasks) {
        if (installed()) {
            AbyssalCraft.addWatchGoals(entity, tasks);
        }
    }

    static boolean isMonolith(World world, BlockPos pos) {
        return installed() && AbyssalCraft.isMonolith(world.getBlockState(pos));
    }

    static boolean dissolveBlock(World world, BlockPos pos, Entity attacker) {
        IBlockState state = world.getBlockState(pos);
        float hardness = state.getBlockHardness(world, pos);
        boolean abyssalCraft = installed();
        double resistance = abyssalCraft ? AbyssalCraft.acidResistanceHardness() : 3.0D;
        return !state.getBlock().isAir(state, world, pos) && hardness >= 0.0F && hardness < resistance
                && !state.getBlock().hasTileEntity(state) && state.getBlock().canEntityDestroy(state, world, pos, attacker)
                && (!abyssalCraft || !AbyssalCraft.isProtectedBlock(state)) && world.destroyBlock(pos, false);
    }

    static void damageWithAcid(DarkerLesserShoggothEntity attacker, EntityLivingBase target) {
        if (installed()) {
            AbyssalCraft.damageWithAcid(attacker, target);
            return;
        }
        Vec3d towardAttacker = attacker.getPositionVector().subtract(target.getPositionVector()).normalize();
        ItemStack shield = target.getActiveItemStack();
        if (target.isActiveItemStackBlocking() && shield.getItem().isShield(shield, target)
                && target.getLook(1.0F).dotProduct(new Vec3d(towardAttacker.x, 0.0D, towardAttacker.z)) > 0.0D) {
            shield.damageItem(attacker.isChild() ? 6 : 12, target);
            target.attackEntityFrom(FALLBACK_ACID, 1.0F);
        } else if (target.attackEntityFrom(FALLBACK_ACID, Math.max(0.0F, 4.5F - attacker.getDistance(target)))) {
            for (ItemStack armor : target.getArmorInventoryList()) {
                armor.damageItem(attacker.isChild() ? 4 : 8, target);
            }
        }
    }

    private static boolean installed() {
        return Loader.isModLoaded("abyssalcraft");
    }

    // Keep optional mod types out of the class loaded by the standalone entity.
    private static final class AbyssalCraft {
        static boolean hardcore() {
            return ACConfig.hardcoreMode;
        }

        static double damageAmplifier() {
            return Math.max(1.0D, ACConfig.damageAmpl);
        }

        static int acidSpitFrequency() {
            return ACConfig.acidSpitFrequency;
        }

        static boolean projectileImmune() {
            return !ACConfig.no_projectile_damage_immunity;
        }

        static boolean consumesItems() {
            return ACConfig.consumeItems;
        }

        static boolean leavesOoze() {
            return ACConfig.shoggothOoze && ACBlocks.shoggoth_ooze != null;
        }

        static boolean isPrey(EntityLivingBase target) {
            return EntityUtil.isShoggothFood(target);
        }

        static boolean isNativeShoggoth(Entity entity) {
            return entity instanceof EntityLesserShoggoth;
        }

        static boolean isRadiationDamage(DamageSource source) {
            return AbyssalCraftEventHooks.isRadiationDamage(source);
        }

        static boolean isNativeAcid(DamageSource source) {
            return source == AbyssalCraftAPI.acid;
        }

        static void applyCoraliumPlague(EntityLivingBase target) {
            if (AbyssalCraftAPI.coralium_plague != null && !EntityUtil.isEntityCoralium(target)) {
                target.addPotionEffect(new PotionEffect(AbyssalCraftAPI.coralium_plague, 100));
            }
        }

        static void placeOoze(World world, BlockPos pos, boolean mayThicken) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == ACBlocks.shoggoth_ooze) {
                int layers = state.getValue(BlockShoggothOoze.LAYERS);
                if (mayThicken && layers < 8) {
                    world.setBlockState(pos, state.withProperty(BlockShoggothOoze.LAYERS, layers + 1));
                }
            } else if (!state.getMaterial().isLiquid() && state.getBlock().isReplaceable(world, pos)
                    && ACBlocks.shoggoth_ooze.canPlaceBlockAt(world, pos)) {
                world.setBlockState(pos, ACBlocks.shoggoth_ooze.getDefaultState());
            }
        }

        static SoundEvent sound(String action) {
            switch (action) {
                case "ambient": return ACSounds.shoggoth_ambient;
                case "hurt": return ACSounds.shoggoth_hurt;
                case "death": return ACSounds.shoggoth_death;
                case "step": return ACSounds.shoggoth_step;
                case "shoot": return ACSounds.shoggoth_shoot;
                case "birth": return ACSounds.shoggoth_birth;
                case "consume": return ACSounds.shoggoth_consume;
                default: return null;
            }
        }

        static EntityThrowable createAcidProjectile(World world, EntityLivingBase shooter) {
            return new EntityAcidProjectile(world, shooter);
        }

        static EntityAIBase createWorshipGoal(EntityCreature creature) {
            return new EntityAIWorship(creature);
        }

        static void addWatchGoals(EntityLiving entity, EntityAITasks tasks) {
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityDepthsGhoul.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityAbyssalZombie.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntitySkeletonGoliath.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityDreadling.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityDreadSpawn.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityDemonPig.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityDreadguard.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityOmotholWarden.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityOmotholGhoul.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityRemnant.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityLesserShoggoth.class, 8.0F));
            tasks.addTask(7, new EntityAIWatchClosest(entity, EntityGatekeeperMinion.class, 8.0F));
        }

        static double acidResistanceHardness() {
            return ACConfig.acidResistanceHardness;
        }

        static boolean isMonolith(IBlockState state) {
            return state.getBlock() == ACBlocks.stone
                    && state.getValue(BlockACStone.TYPE) == BlockACStone.EnumStoneType.MONOLITH_STONE;
        }

        static boolean isProtectedBlock(IBlockState state) {
            return isMonolith(state) || state.getBlock() == ACBlocks.shoggoth_biomass;
        }

        static void damageWithAcid(DarkerLesserShoggothEntity attacker, EntityLivingBase target) {
            if (ACConfig.shieldsBlockAcid && EntityUtil.canEntityBlockDamageSource(DamageSource.causeMobDamage(attacker), target)) {
                if (EntityUtil.damageShield(target, attacker.isChild() ? 6 : 12)) {
                    target.attackEntityFrom(AbyssalCraftAPI.acid, 1.0F);
                }
            } else if (target.attackEntityFrom(AbyssalCraftAPI.acid, Math.max(0.0F, 4.5F - attacker.getDistance(target)))) {
                for (ItemStack armor : target.getArmorInventoryList()) {
                    if (!(armor.getItem() instanceof ItemEthaxiumArmor)) {
                        armor.damageItem(attacker.isChild() ? 4 : 8, target);
                    }
                }
            }
        }
    }
}
