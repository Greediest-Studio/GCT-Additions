package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.common.blocks.BlockBlueFire;
import com.shiver.gct_additions.common.events.SanityEvents;
import com.shiver.gct_additions.common.potions.PotionBluefire;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;

/** Bounded, terrain-safe effects shared by the maw's two ranged attacks. */
public final class PlagueMawAttacks {
    public static final double BREATH_RANGE = 28.0D;
    public static final double BREATH_RADIUS = 1.20D;
    public static final double SPLASH_RADIUS = 4.5D;
    private static final int MAX_FIRES = 48;

    private PlagueMawAttacks() {}

    /** A high arc with an exact discrete ballistic solution, rather than an aimed fireball. */
    public static void launchVolley(World world, EntityLivingBase shooter, Vec3d mouth,
            Vec3d target, int volleyIndex) {
        if (world.isRemote || !shooter.isEntityAlive() || !finite(mouth) || !finite(target)
                || !world.isBlockLoaded(new BlockPos(mouth))) return;
        double angle = volleyIndex * 2.399963229728653D + world.rand.nextDouble() * 0.5D;
        boolean bossVolley = shooter instanceof EntityTheMadMow;
        double spread = volleyIndex == 0 ? 0.0D : 2.0D + world.rand.nextDouble() * (bossVolley ? 5.5D : 3.5D);
        double dx = target.x + Math.cos(angle) * spread - mouth.x;
        double dz = target.z + Math.sin(angle) * spread - mouth.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double maxRange = bossVolley ? 44.0D : 32.0D;
        if (horizontal > maxRange) { dx *= maxRange / horizontal; dz *= maxRange / horizontal; horizontal = maxRange; }
        int flight = 38 + (int) Math.ceil(horizontal * 0.40D);
        double targetY = MathHelper.clamp(target.y + 0.05D, mouth.y - 18.0D, mouth.y + 12.0D);
        double vy = (targetY - mouth.y + EntityPlagueMawFireball.GRAVITY * flight * (flight - 1) * 0.5D) / flight;
        EntityPlagueMawFireball ball = new EntityPlagueMawFireball(world, shooter, mouth);
        ball.motionX = dx / flight;
        ball.motionY = Math.max(0.55D, vy);
        ball.motionZ = dz / flight;
        ball.velocityChanged = true;
        world.spawnEntity(ball);
        world.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.ENTITY_BLAZE_SHOOT,
                SoundCategory.HOSTILE, 1.0F, 0.65F + world.rand.nextFloat() * 0.12F);
    }

    /** One damage window; the creature invokes this at ten-tick intervals. */
    public static void breath(World world, EntityLivingBase shooter, Vec3d mouth, Vec3d direction) {
        if (world.isRemote || !shooter.isEntityAlive() || !finite(mouth) || !finite(direction)
                || direction.lengthSquared() < 0.0001D) return;
        Vec3d normal = direction.normalize();
        EntityPlaguechangedMaw maw = shooter instanceof EntityPlaguechangedMaw ? (EntityPlaguechangedMaw) shooter : null;
        double range = maw == null ? BREATH_RANGE : maw.getBreathRange();
        double maxRadius = maw == null ? BREATH_RADIUS : maw.getBreathRadius();
        float damage = maw == null ? 6.0F : maw.getBreathDamage();
        Vec3d end = trace(world, mouth, normal, range);
        double length = mouth.distanceTo(end);
        if (length < 0.05D) return;
        AxisAlignedBB area = new AxisAlignedBB(mouth, end).grow(maxRadius);
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (!validVictim(shooter, target)) continue;
            AxisAlignedBB box = target.getEntityBoundingBox();
            Vec3d center = box.getCenter();
            double distance = MathHelper.clamp(center.subtract(mouth).dotProduct(normal), 0.0D, length);
            double radius = 0.38D + (maxRadius - 0.38D) * distance / range;
            Vec3d axis = mouth.add(normal.scale(distance));
            Vec3d contact = new Vec3d(MathHelper.clamp(axis.x, box.minX, box.maxX),
                    MathHelper.clamp(axis.y, box.minY, box.maxY), MathHelper.clamp(axis.z, box.minZ, box.maxZ));
            if (axis.squareDistanceTo(contact) > radius * radius || !visible(world, mouth, contact)) continue;
            if (target.attackEntityFrom(new EntityDamageSource("plague_maw_breath", shooter).setMagicDamage(), damage)) {
                target.addPotionEffect(new PotionEffect(PotionBluefire.potion, 100, 0, false, false));
            }
        }
        if (world instanceof WorldServer) {
            WorldServer server = (WorldServer) world;
            Vec3d right = Math.abs(normal.y) > 0.95D ? new Vec3d(1, 0, 0)
                    : normal.crossProduct(new Vec3d(0, 1, 0)).normalize();
            Vec3d up = right.crossProduct(normal).normalize();
            int sections = Math.min(28, Math.max(2, MathHelper.ceil(length)));
            for (int i = 0; i < sections; i++) {
                double t = (i + 0.5D) / sections;
                Vec3d center = mouth.add(normal.scale(length * t));
                double radius = (0.18D + t * 0.72D) * maxRadius / BREATH_RADIUS;
                for (int side = 0; side < 2; side++) {
                    double angle = i * 2.399963229728653D + side * Math.PI;
                    Vec3d point = center.add(right.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
                    server.spawnParticle(EnumParticleTypes.SPELL_MOB, point.x, point.y, point.z,
                            0, 0.13D, 0.60D + side * 0.12D, 1.0D, 1.0D);
                }
            }
        }
    }

    /** Quarter-block checks stop rays at missing terrain instead of loading it. */
    public static Vec3d trace(World world, Vec3d origin, Vec3d direction, double range) {
        if (!finite(origin) || !finite(direction) || !Double.isFinite(range) || range <= 0.0D
                || direction.lengthSquared() < 0.0001D) return origin;
        Vec3d step = direction.normalize();
        Vec3d previous = origin;
        int segments = Math.max(1, MathHelper.ceil(range * 4.0D));
        for (int i = 1; i <= segments; i++) {
            Vec3d next = origin.add(step.scale(range * i / segments));
            BlockPos min = new BlockPos(Math.min(previous.x, next.x), Math.min(previous.y, next.y), Math.min(previous.z, next.z));
            BlockPos max = new BlockPos(Math.max(previous.x, next.x), Math.max(previous.y, next.y), Math.max(previous.z, next.z));
            if (min.getY() < 0 || max.getY() >= world.getHeight() || !world.isAreaLoaded(min, max)
                    || !world.getWorldBorder().contains(new BlockPos(next))) return previous;
            RayTraceResult hit = world.rayTraceBlocks(previous, next, false, true, false);
            if (hit != null) return hit.hitVec;
            previous = next;
        }
        return previous;
    }

    static boolean validVictim(@Nullable EntityLivingBase shooter, EntityLivingBase target) {
        // A saved projectile can outlive its unloaded owner; it still belongs
        // to the plague faction and must not become an unowned friendly hit.
        if (!target.isEntityAlive() || PlagueFaction.isMember(target) || target == shooter || shooter != null
                && (target.world != shooter.world || shooter.isOnSameTeam(target) || target.getClass() == shooter.getClass())) return false;
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            return !player.isSpectator() && !player.capabilities.isCreativeMode && SanityEvents.canSanityTargetPlayer(player);
        }
        return true;
    }

    static boolean visible(World world, Vec3d from, Vec3d to) {
        Vec3d delta = to.subtract(from);
        return delta.lengthSquared() < 0.0001D || trace(world, from, delta, delta.length()).squareDistanceTo(to) < 0.0009D;
    }

    /** The splash leaves only existing ten-second summoned fire, never permanent plague fire. */
    static void splash(World world, @Nullable EntityLivingBase shooter, Vec3d impact) {
        splash(world, shooter, impact, shooter instanceof EntityTheMadMow);
    }

    static void splash(World world, @Nullable EntityLivingBase shooter, Vec3d impact, boolean bossVolley) {
        if (world.isRemote || !finite(impact) || !world.isBlockLoaded(new BlockPos(impact))) return;
        world.playSound(null, impact.x, impact.y, impact.z, SoundEvents.ENTITY_GENERIC_EXPLODE,
                SoundCategory.HOSTILE, 1.1F, 1.3F);
        if (world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.EXPLOSION_LARGE,
                    impact.x, impact.y + 0.2D, impact.z, 2, 0.6D, 0.2D, 0.6D, 0.0D);
        }
        double radius = bossVolley ? 6.5D : SPLASH_RADIUS;
        AxisAlignedBB area = new AxisAlignedBB(impact, impact).grow(radius, 2.5D, radius);
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            Vec3d point = target.getEntityBoundingBox().getCenter();
            if (validVictim(shooter, target) && target.getDistanceSq(impact.x, target.posY, impact.z) <= radius * radius
                    && visible(world, impact.add(0, 0.1D, 0), point)) {
                target.addPotionEffect(new PotionEffect(PotionBluefire.potion, 100, 0, false, false));
            }
        }
        if (shooter != null ? !ForgeEventFactory.getMobGriefingEvent(world, shooter)
                : !world.getGameRules().getBoolean("mobGriefing")) return;
        List<BlockPos> offsets = new ArrayList<>();
        int extent = MathHelper.floor(radius);
        for (int z = -extent; z <= extent; z++) for (int x = -extent; x <= extent; x++) {
            if (x * x + z * z <= radius * radius) offsets.add(new BlockPos(x, 0, z));
        }
        Collections.shuffle(offsets, world.rand);
        int fires = 0;
        BlockPos center = new BlockPos(impact);
        Vec3d from = impact.add(0.0D, 0.12D, 0.0D);
        for (BlockPos offset : offsets) {
            BlockPos fire = findSurface(world, center.add(offset));
            if (fire == null || !visible(world, from, new Vec3d(fire).add(0.5D, 0.15D, 0.5D))) continue;
            BlockBlueFire.summon(world, fire);
            if (world.getBlockState(fire).getBlock() == BlockBlueFire.block && ++fires >= (bossVolley ? 72 : MAX_FIRES)) break;
        }
    }

    @Nullable
    private static BlockPos findSurface(World world, BlockPos column) {
        int top = Math.min(world.getHeight() - 2, column.getY() + 2);
        int bottom = Math.max(1, column.getY() - 8);
        for (int y = top; y >= bottom; y--) {
            BlockPos pos = new BlockPos(column.getX(), y, column.getZ());
            if (!world.isBlockLoaded(pos) || !world.getWorldBorder().contains(pos)) return null;
            IBlockState state = world.getBlockState(pos);
            if (state.getMaterial() == Material.AIR) continue;
            Block block = state.getBlock();
            // Stop at the first obstruction. A wall or roof is never searched through
            // to ignite a hidden room, and no liquid, plant or block entity is replaced.
            if (state.getMaterial().isLiquid() || block.hasTileEntity(state)
                    || !state.getMaterial().blocksMovement() || !state.isSideSolid(world, pos, EnumFacing.UP)) return null;
            BlockPos above = pos.up();
            IBlockState space = world.getBlockState(above);
            return space.getMaterial() == Material.AIR && !space.getBlock().hasTileEntity(space) ? above : null;
        }
        return null;
    }

    private static boolean finite(Vec3d vector) {
        return Double.isFinite(vector.x) && Double.isFinite(vector.y) && Double.isFinite(vector.z);
    }
}
