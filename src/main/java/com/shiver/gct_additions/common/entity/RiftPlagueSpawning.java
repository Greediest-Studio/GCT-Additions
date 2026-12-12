package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.common.world.dimension.WorldWarpedRuin;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.eventhandler.Event.Result;

/** A spatial tear summons at most one creature per cycle without creating terrain or loading chunks. */
public final class RiftPlagueSpawning {
    public static final double POPULATION_RADIUS = 64.0D;
    public static final int POPULATION_THRESHOLD = 8;
    private static final int LOCATION_ATTEMPTS = 16;

    private RiftPlagueSpawning() {}

    public static int countNearby(EntityUnstableFarRealmRift rift) {
        int count = 0;
        AxisAlignedBB search = new AxisAlignedBB(rift.getPosition()).grow(POPULATION_RADIUS + 1.0D);
        for (EntityLivingBase entity : rift.world.getEntitiesWithinAABB(EntityLivingBase.class, search)) {
            if (entity.isEntityAlive() && PlagueFaction.isMember(entity)
                    && entity.getDistanceSq(rift) <= POPULATION_RADIUS * POPULATION_RADIUS) count++;
        }
        return count;
    }

    public static boolean summonFromDiffuser(EntityUnstableFarRealmRift rift, BooleanSupplier diffuserReady,
            Predicate<EntityLiving> paidSpawn) {
        World world = rift.world;
        if (world.isRemote || rift.isDead || rift.getStage() != EntityUnstableFarRealmRift.SUSTAINED
                || world.getDifficulty() == EnumDifficulty.PEACEFUL || !diffuserReady.getAsBoolean()) return false;
        double centerY = rift.posY + rift.getRiftHeight() * 0.5D;
        BlockPos center = new BlockPos(rift.posX, centerY, rift.posZ);
        Chunk chunk = world.getChunkProvider().getLoadedChunk(center.getX() >> 4, center.getZ() >> 4);
        if (chunk == null || chunk.unloadQueued || !world.getWorldBorder().contains(center)) return false;

        EntityLiving creature = diffuserCreature(world, world.rand.nextInt(34));
        creature.setLocationAndAngles(rift.posX, centerY, rift.posZ, rift.rotationYaw, 0);
        creature.onInitialSpawn(world.getDifficultyForLocation(center), null);
        double yaw = Math.toRadians(rift.rotationYaw);
        creature.motionX = -Math.sin(yaw) * 0.25D;
        creature.motionZ = Math.cos(yaw) * 0.25D;
        if (rift.isDead || rift.getStage() != EntityUnstableFarRealmRift.SUSTAINED
                || !diffuserReady.getAsBoolean() || !paidSpawn.test(creature)) return false;
        rift.flashForDiffuserSummon();
        return true;
    }

    public static boolean attempt(EntityUnstableFarRealmRift rift) {
        World world = rift.world;
        if (world.isRemote || rift.isDead || world.provider.getDimension() != WorldWarpedRuin.DIMID
                || world.getDifficulty() == EnumDifficulty.PEACEFUL
                || !loaded(world, rift.getPosition()) || countNearby(rift) > POPULATION_THRESHOLD) return false;
        EntityLiving creature = creature(world, world.rand.nextInt(4));
        for (int attempt = 0; attempt < LOCATION_ATTEMPTS; attempt++) {
            double angle = world.rand.nextDouble() * Math.PI * 2.0D;
            double radius = 2.0D + world.rand.nextDouble() * 4.0D;
            int x = MathHelper.floor(rift.posX + Math.cos(angle) * radius);
            int z = MathHelper.floor(rift.posZ + Math.sin(angle) * radius);
            int high = Math.min(world.getHeight() - MathHelper.ceil(creature.height) - 1, MathHelper.floor(rift.posY) + 3);
            int low = Math.max(1, MathHelper.floor(rift.posY) - 8);
            for (int y = high; y >= low; y--) {
                BlockPos floor = new BlockPos(x, y - 1, z);
                if (!loaded(world, floor)) break;
                IBlockState support = world.getBlockState(floor);
                if (support.getMaterial().isLiquid() || !support.getMaterial().blocksMovement()
                        || !support.isSideSolid(world, floor, EnumFacing.UP)) continue;
                creature.setLocationAndAngles(x + 0.5D, y, z + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
                if (!safe(world, creature)) continue;
                if (ForgeEventFactory.canEntitySpawn(creature, world, (float) creature.posX,
                        (float) creature.posY, (float) creature.posZ, (MobSpawnerBaseLogic) null) == Result.DENY) return false;
                if (!ForgeEventFactory.doSpecialSpawn(creature, world, (float) creature.posX,
                        (float) creature.posY, (float) creature.posZ, null)) {
                    creature.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(creature)), null);
                }
                // Forge callbacks can change the terrain, the creature or the summoner.
                if (rift.isDead || countNearby(rift) > POPULATION_THRESHOLD || !safe(world, creature)) return false;
                if (!world.spawnEntity(creature)) return false;
                if (world instanceof WorldServer) {
                    ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_MOB,
                            creature.posX, creature.posY + creature.height * 0.5D, creature.posZ,
                            0, 0.12D, 0.60D, 1.0D, 1.0D);
                }
                return true;
            }
        }
        return false;
    }

    private static EntityLiving creature(World world, int kind) {
        switch (kind) {
            case 0: return new EntityNothicMindwarp(world);
            case 1: return new EntityNothicPlaguegazer(world);
            case 2: return new EntityBlueFlameBeholder.BlueFlameBeholderEntity(world);
            default: return new EntityPlaguechangedRaider(world);
        }
    }

    private static EntityLiving diffuserCreature(World world, int roll) {
        if (roll < 10) return new EntityBlueFlameBeholder.BlueFlameBeholderEntity(world);
        if (roll < 20) return new EntityPlaguechangedRaider(world);
        if (roll < 25) return new EntityNothicMindwarp(world);
        if (roll < 30) return new EntityNothicPlaguegazer(world);
        if (roll < 33) return new EntityPlaguechangedMaw(world);
        return new EntityTheMadMow(world);
    }

    private static boolean safe(World world, EntityLiving creature) {
        AxisAlignedBB bounds = creature.getEntityBoundingBox();
        if (bounds.minY < 1 || bounds.maxY >= world.getHeight()) return false;
        // Include the collision engine's one-block fringe before invoking it.
        BlockPos low = new BlockPos(bounds.minX - 1, bounds.minY - 1, bounds.minZ - 1);
        BlockPos high = new BlockPos(bounds.maxX + 1, bounds.maxY + 1, bounds.maxZ + 1);
        for (int cx = low.getX() >> 4; cx <= high.getX() >> 4; cx++) {
            for (int cz = low.getZ() >> 4; cz <= high.getZ() >> 4; cz++) {
                Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
                if (chunk == null || !chunk.isTerrainPopulated() || chunk.unloadQueued) return false;
            }
        }
        if (!world.getWorldBorder().contains(new BlockPos(bounds.minX, bounds.minY, bounds.minZ))
                || !world.getWorldBorder().contains(new BlockPos(bounds.maxX, bounds.maxY, bounds.maxZ))) return false;
        int y = MathHelper.floor(bounds.minY) - 1;
        for (int x = MathHelper.floor(bounds.minX); x <= MathHelper.floor(bounds.maxX - 0.0001D); x++) {
            for (int z = MathHelper.floor(bounds.minZ); z <= MathHelper.floor(bounds.maxZ - 0.0001D); z++) {
                BlockPos floor = new BlockPos(x, y, z);
                IBlockState ground = world.getBlockState(floor);
                if (ground.getMaterial().isLiquid() || !ground.getMaterial().blocksMovement()
                        || !ground.isSideSolid(world, floor, EnumFacing.UP)) return false;
            }
        }
        return world.getCollisionBoxes(creature, bounds).isEmpty()
                && world.checkNoEntityCollision(bounds, creature) && !world.containsAnyLiquid(bounds);
    }

    private static boolean loaded(World world, BlockPos pos) {
        Chunk chunk = world.getChunkProvider().getLoadedChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && chunk.isTerrainPopulated() && !chunk.unloadQueued;
    }
}
