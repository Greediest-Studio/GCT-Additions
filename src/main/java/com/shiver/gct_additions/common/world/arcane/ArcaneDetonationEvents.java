package com.shiver.gct_additions.common.world.arcane;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.blocks.ArcanePlagueBlocks;
import com.shiver.gct_additions.common.blocks.BlockArcaneBomb;
import com.shiver.gct_additions.common.blocks.BlockPlagueBlueFire;
import com.shiver.gct_additions.common.blocks.BlockWarprack;
import com.shiver.gct_additions.common.blocks.WarpedRuinBlocks;
import com.shiver.gct_additions.common.entity.EntityUnstableFarRealmRift;
import com.shiver.gct_additions.common.network.ArcaneBiomeUpdateMessage;
import com.shiver.gct_additions.common.network.ArcaneDetonationMessage;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationData.Detonation;
import com.shiver.gct_additions.common.world.arcane.ArcaneDetonationData.RiftSite;
import com.shiver.gct_additions.common.world.biome.ArcanePlagueBiomes;
import com.shiver.gct_additions.common.world.dimension.WorldWarpedRuin;
import com.shiver.gct_additions.network.GctAdditionsNetwork;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry.TargetPoint;

/** Bounded, main-thread work. No event ever force-loads the surrounding 16-chunk radius. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ArcaneDetonationEvents {
    private static final String CHUNK_KEY = "GctArcaneColumns";
    private static final Map<WorldServer, WorkState> RUNTIME = new WeakHashMap<>();
    private static final IBlockState AIR = Blocks.AIR.getDefaultState();
    private static final List<BlockPos> RIFT_OFFSETS = riftOffsets();
    private static final double RIFT_BASE_OFFSET = 1.15D;

    private ArcaneDetonationEvents() {}

    /** Release the conversion front directly, without arming a bomb or invoking its blast. */
    public static Detonation startPlagueWave(WorldServer world, BlockPos center, int radius, int durationTicks) {
        if (radius < 1 || radius > 2048 || durationTicks < 1 || durationTicks > 24000) {
            throw new IllegalArgumentException("Invalid arcane wave radius or duration");
        }
        boolean plague = world.provider.getDimension() == WorldWarpedRuin.DIMID;
        Detonation event = new Detonation(UUID.randomUUID(), center, world.getTotalWorldTime(),
                plague, true, radius, durationTicks);
        if (plague) {
            ArcaneDetonationData data = ArcaneDetonationData.find(world, true);
            data.getEvents().add(event);
            data.markDirty();
            RUNTIME.computeIfAbsent(world, key -> new WorkState()).refreshAt = Long.MIN_VALUE;
        }
        sendSnapshot(world, event);
        return event;
    }

    public static void sendSnapshot(WorldServer world, Detonation event) {
        if (world.playerEntities.isEmpty()) return;
        double visibleRadius = visibleWaveRadius(world, event);
        int duration = event.duration;
        long elapsed = world.getTotalWorldTime() - event.detonateTime;
        if (visibleRadius + 2.0 < event.waveRadius(world.getTotalWorldTime())) {
            duration = (int) Math.min(24000L, Math.max(duration, elapsed + 100L));
        }
        GctAdditionsNetwork.CHANNEL.sendToAllAround(new ArcaneDetonationMessage(event.id,
                world.provider.getDimension(), event.center, event.startTime, event.detonateTime,
                event.radius + event.fringe, event.plague, event.waveOnly && !event.plague ? -1.0F : (float) visibleRadius)
                .withWaveOnly(event.waveOnly)
                .withDuration(duration).withCancelled(event.cancelled), new TargetPoint(world.provider.getDimension(),
                event.center.getX() + 0.5, event.center.getY(), event.center.getZ() + 0.5, event.radius + 96.0));
    }

    private static double visibleWaveRadius(WorldServer world, Detonation event) {
        double radius = event.waveRadius(world.getTotalWorldTime());
        WorkState work = RUNTIME.get(world);
        if (work != null && event.detonated) for (ChunkWork task : work.tasks.values()) {
            if (task.event == event) radius = Math.min(radius, task.nextDistance());
        }
        return radius;
    }

    @SubscribeEvent
    public static void tick(TickEvent.WorldTickEvent tick) {
        if (tick.phase != TickEvent.Phase.END || !(tick.world instanceof WorldServer)) return;
        WorldServer world = (WorldServer) tick.world;
        ArcaneDetonationData data = ArcaneDetonationData.find(world, false);
        if (data == null || data.getEvents().isEmpty()) return;
        tickWorld(world, data);
    }

    public static void tickWorld(WorldServer world, ArcaneDetonationData data) {
        long time = world.getTotalWorldTime();
        WorkState work = RUNTIME.computeIfAbsent(world, key -> new WorkState());
        for (Detonation event : data.getEvents()) {
            if (event.cancelled) continue;
            if (!event.detonated) {
                if (!loaded(world, event.center.getX(), event.center.getZ())) continue;
                TileEntity tile = world.getTileEntity(event.center);
                if (world.getBlockState(event.center).getBlock() != BlockArcaneBomb.block
                        || !(tile instanceof TileEntityArcaneBomb)
                        || !event.id.equals(((TileEntityArcaneBomb) tile).getEventId())) {
                    event.cancelled = true;
                    data.markDirty();
                    sendSnapshot(world, event);
                    continue;
                }
                if (time >= event.detonateTime) {
                    event.detonateTime = time;
                    event.detonated = true;
                    world.setBlockToAir(event.center);
                    detonationImpact(world, event);
                    work.refreshAt = Long.MIN_VALUE;
                    data.markDirty();
                } else if (time % 40 == 0) {
                    world.playSound(null, event.center, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
                            SoundCategory.BLOCKS, 0.8F, 0.6F + (time - event.startTime) / 240.0F);
                }
            }
            if (time % 20 == 0 && (time <= event.detonateTime + event.duration + 200L
                    || time <= event.detonateTime + 24000L && work.hasPending(event))) sendSnapshot(world, event);
        }
        Budget budget = new Budget();
        if (time >= work.refreshAt) {
            work.refresh(world, data, time);
            work.refreshAt = time + 20;
        }
        int attempts = work.queue.size();
        while (budget.available() && attempts-- > 0 && !work.queue.isEmpty()) {
            ChunkWork task = work.queue.removeFirst();
            if (task.event.cancelled || world.getChunkProvider().getLoadedChunk(task.chunk.x, task.chunk.z) != task.chunk) {
                work.tasks.remove(task.key());
                continue;
            }
            task.advance(world, data, work, budget, time);
            if (!task.complete()) work.queue.addLast(task);
            else {
                work.tasks.remove(task.key());
                if (task.event.plague) work.checkedBiomeChunks
                        .computeIfAbsent(task.chunk, key -> new HashSet<>()).add(task.event.id);
            }
        }
        for (Detonation event : data.getEvents()) {
            ArcanePlagueExposure.advance(world, data, event, visibleWaveRadius(world, event));
        }
        if (time % 20 == 0) {
            flushBiomes(world, work);
            // A handful of sites per tick keeps an event in an unloaded area inexpensive.
            for (Detonation event : data.getEvents()) {
                if (event.detonated && !event.cancelled && event.plague
                        && world.provider.getDimension() == WorldWarpedRuin.DIMID) spawnRifts(world, data, event, time);
            }
        }
    }

    private static void detonationImpact(WorldServer world, Detonation event) {
        world.playSound(null, event.center, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 6.0F, 0.65F);
        double reach = event.blastRadius * 2.0;
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class,
                new AxisAlignedBB(event.center).grow(reach))) {
            if (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.isCreativeMode) continue;
            double distance = target.getDistance(event.center.getX() + 0.5, event.center.getY() + 0.5, event.center.getZ() + 0.5);
            if (distance >= reach) continue;
            double force = 1.0 - distance / reach;
            target.attackEntityFrom(new DamageSource("arcane_detonation").setMagicDamage().setExplosion(),
                    (float) (4.0 + 36.0 * force * force));
            double dx = target.posX - event.center.getX() - 0.5;
            double dz = target.posZ - event.center.getZ() - 0.5;
            double horizontal = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
            target.addVelocity(dx / horizontal * force * 1.8, force * 0.7, dz / horizontal * force * 1.8);
            target.velocityChanged = true;
        }
    }

    private static void flushBiomes(WorldServer world, WorkState state) {
        for (Chunk chunk : state.dirtyBiomes) {
            if (world.getChunkProvider().getLoadedChunk(chunk.x, chunk.z) != chunk) continue;
            PlayerChunkMapEntry watchers = world.getPlayerChunkMap().getEntry(chunk.x, chunk.z);
            if (watchers == null || !watchers.isSentToPlayers()) continue;
            ArcaneBiomeUpdateMessage message = new ArcaneBiomeUpdateMessage(world.provider.getDimension(), chunk);
            for (EntityPlayerMP player : watchers.getWatchingPlayers()) GctAdditionsNetwork.CHANNEL.sendTo(message, player);
        }
        state.dirtyBiomes.clear();
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event) {
        if (event.getWorld() instanceof WorldServer) {
            WorkState state = RUNTIME.get(event.getWorld());
            if (state != null) state.refreshAt = Long.MIN_VALUE;
        }
    }

    @SubscribeEvent
    public static void loadChunkData(ChunkDataEvent.Load event) {
        if (!(event.getWorld() instanceof WorldServer)) return;
        WorldServer world = (WorldServer) event.getWorld();
        ArcaneDetonationData data = ArcaneDetonationData.find(world, false);
        if (data == null) return;
        Chunk chunk = event.getChunk();
        NBTTagList stored = event.getData().getTagList(CHUNK_KEY, 10);
        for (Detonation detonation : data.getEvents()) {
            if (!detonation.overlapsChunk(chunk.x, chunk.z)) continue;
            BitSet columns = detonation.columns(chunk.x, chunk.z);
            BitSet terrain = detonation.terrainColumns(chunk.x, chunk.z);
            BitSet landscape = detonation.landscapeColumns(chunk.x, chunk.z);
            // Chunk-local progress and its blocks are saved together. This also repairs
            // a save interrupted between the world catalogue and the chunk write.
            columns.clear();
            terrain.clear();
            landscape.clear();
            for (int i = 0; i < stored.tagCount(); i++) {
                NBTTagCompound tag = stored.getCompoundTagAt(i);
                if (tag.hasUniqueId("Event") && detonation.id.equals(tag.getUniqueId("Event"))) {
                    columns.or(BitSet.valueOf(tag.getByteArray("Columns")));
                    terrain.or(BitSet.valueOf(tag.getByteArray("Terrain")));
                    landscape.or(BitSet.valueOf(tag.getByteArray("Landscape")));
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void saveChunkData(ChunkDataEvent.Save event) {
        if (!(event.getWorld() instanceof WorldServer)) return;
        ArcaneDetonationData data = ArcaneDetonationData.find((WorldServer) event.getWorld(), false);
        if (data == null) return;
        NBTTagList stored = new NBTTagList();
        Chunk chunk = event.getChunk();
        for (Detonation detonation : data.getEvents()) {
            if (!detonation.overlapsChunk(chunk.x, chunk.z)) continue;
            BitSet columns = detonation.columns(chunk.x, chunk.z);
            if (columns.isEmpty() && detonation.terrainColumns(chunk.x, chunk.z).isEmpty()
                    && detonation.landscapeColumns(chunk.x, chunk.z).isEmpty()) continue;
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Event", detonation.id);
            tag.setByteArray("Columns", columns.toByteArray());
            tag.setByteArray("Terrain", detonation.terrainColumns(chunk.x, chunk.z).toByteArray());
            tag.setByteArray("Landscape", detonation.landscapeColumns(chunk.x, chunk.z).toByteArray());
            stored.appendTag(tag);
        }
        event.getData().setTag(CHUNK_KEY, stored);
    }

    @SubscribeEvent
    public static void unload(WorldEvent.Unload event) { RUNTIME.remove(event.getWorld()); }

    private static boolean loaded(WorldServer world, int x, int z) {
        Chunk chunk = world.getChunkProvider().getLoadedChunk(x >> 4, z >> 4);
        return chunk != null && chunk.isTerrainPopulated();
    }

    private static void spawnRifts(WorldServer world, ArcaneDetonationData data, Detonation event, long time) {
        if (time < event.detonateTime + 300L) return;
        double wave = event.waveRadius(time);
        for (RiftSite site : event.rifts) {
            UUID entityId = UUID.nameUUIDFromBytes((event.id + ":rift:" + site.index).getBytes(StandardCharsets.UTF_8));
            if (com.shiver.gct_additions.common.entity.RiftEncounterData.isFinished(world, entityId)) continue;
            if (site.spawned && (site.position == null || !loaded(world, site.position.getX(), site.position.getZ()))) continue;
            Entity existing = world.getEntityFromUuid(entityId);
            if (existing != null) {
                if (!site.spawned) { site.spawned = true; data.markDirty(); }
                continue;
            }
            // A catalogue save may precede its entity's chunk save. Its deterministic
            // UUID lets the same tear be recovered without creating a second one.
            int cursorBefore = site.searchCursor;
            BlockPos pos = site.spawned ? site.position : findRiftSite(world, event, site, wave);
            if (site.searchCursor != cursorBefore) data.markDirty();
            if (pos == null) continue;
            EntityUnstableFarRealmRift rift = new EntityUnstableFarRealmRift(world);
            rift.configure(event.id, site.index, time, site.yaw, site.height, site.width);
            rift.setUniqueId(entityId);
            rift.setLocationAndAngles(pos.getX() + 0.5, pos.getY() + RIFT_BASE_OFFSET, pos.getZ() + 0.5, site.yaw, 0.0F);
            if (world.spawnEntity(rift)) {
                site.position = pos;
                site.spawned = true;
                data.markDirty();
            }
        }
    }

    @Nullable
    private static BlockPos findRiftSite(WorldServer world, Detonation event, RiftSite site, double wave) {
        for (int attempt = 0; attempt < 24; attempt++) {
            int cursor = site.searchCursor++;
            int x;
            int z;
            if (cursor < RIFT_OFFSETS.size()) {
                BlockPos offset = RIFT_OFFSETS.get(cursor);
                x = site.x + offset.getX();
                z = site.z + offset.getZ();
            } else {
                double angle = event.randomAt(site.index, cursor, 71) * Math.PI * 2.0;
                double base = Math.sqrt(event.distanceSquared(site.x, site.z));
                double distance = cursor < 1200
                        ? Math.min(event.radius - 2.0, base * (0.7 + event.randomAt(site.index, cursor, 89) * 0.5))
                        : event.radius * Math.sqrt(0.02 + event.randomAt(site.index, cursor, 89) * 0.93);
                x = event.center.getX() + (int) Math.round(Math.cos(angle) * distance);
                z = event.center.getZ() + (int) Math.round(Math.sin(angle) * distance);
            }
            double distanceSq = event.distanceSquared(x, z);
            if (!loaded(world, x, z) || distanceSq > wave * wave || distanceSq > (double) event.radius * event.radius) continue;
            Chunk chunk = world.getChunkProvider().getLoadedChunk(x >> 4, z >> 4);
            Biome biome = ArcaneBiomeAccess.getBiome(chunk, (x & 15) + (z & 15) * 16);
            if (!ArcanePlagueBiomes.isPlagued(biome)) continue;
            // Height maps track opacity, so transparent lava can lie above them.
            int y = Math.min(254, chunk.getTopFilledSegment() + 16);
            while (y > 1 && !chunk.getBlockState(x & 15, y - 1, z & 15).getMaterial().blocksMovement()
                    && !chunk.getBlockState(x & 15, y - 1, z & 15).getMaterial().isLiquid()) y--;
            if (y < 2 || y + site.height + RIFT_BASE_OFFSET >= 255) continue;
            BlockPos pos = new BlockPos(x, y, z);
            IBlockState support = chunk.getBlockState(pos.down());
            boolean suspendedAboveLava = cursor >= 1200 && support.getBlock() == ArcanePlagueBlocks.BLUEFLAME_LAVA;
            if (!world.getWorldBorder().contains(pos) || !support.isFullCube() && !suspendedAboveLava) continue;
            boolean clear = true;
            for (int h = 0; h <= MathHelper.ceil(site.height + RIFT_BASE_OFFSET); h++) {
                IBlockState state = chunk.getBlockState(pos.up(h));
                if (state.getMaterial().blocksMovement() || state.getMaterial().isLiquid()) { clear = false; break; }
            }
            if (!clear) continue;
            boolean separated = true;
            for (RiftSite other : event.rifts) {
                if (other.position != null && other.position.distanceSq(pos) < 24 * 24) { separated = false; break; }
            }
            if (separated) return pos;
        }
        return null;
    }

    private static List<BlockPos> riftOffsets() {
        List<BlockPos> offsets = new ArrayList<>();
        for (int radius = 0; radius <= 12; radius++) {
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) == radius) offsets.add(new BlockPos(x, 0, z));
            }
        }
        return offsets;
    }

    private static final class WorkState {
        long refreshAt = Long.MIN_VALUE;
        final ArrayDeque<ChunkWork> queue = new ArrayDeque<>();
        final Map<String, ChunkWork> tasks = new HashMap<>();
        final Set<Chunk> dirtyBiomes = new HashSet<>();
        // Recheck saved completed columns once per loaded chunk, including worlds
        // converted by versions that wrote only the legacy byte biome array.
        final Map<Chunk, Set<UUID>> checkedBiomeChunks = new WeakHashMap<>();

        boolean hasPending(Detonation event) {
            for (ChunkWork task : tasks.values()) if (task.event == event) return true;
            return false;
        }

        void refresh(WorldServer world, ArcaneDetonationData data, long time) {
            queue.clear();
            Set<String> active = new HashSet<>();
            for (Detonation event : data.getEvents()) {
                if (!event.detonated || event.cancelled) continue;
                if (event.plague && world.provider.getDimension() != WorldWarpedRuin.DIMID) continue;
                double extent = event.plague ? event.radius + event.fringe : event.blastRadius;
                for (Chunk chunk : world.getChunkProvider().getLoadedChunks()) {
                    if (!chunk.isTerrainPopulated() || chunk.unloadQueued) continue;
                    int nearX = MathHelper.clamp(event.center.getX(), chunk.x * 16, chunk.x * 16 + 15);
                    int nearZ = MathHelper.clamp(event.center.getZ(), chunk.z * 16, chunk.z * 16 + 15);
                    if (event.distanceSquared(nearX, nearZ) > extent * extent) continue;
                    BitSet columns = event.columns(chunk.x, chunk.z);
                    if (columns.cardinality() == 256 && (!event.plague
                            || checkedBiomeChunks.getOrDefault(chunk, java.util.Collections.emptySet()).contains(event.id)
                            && (!ArcaneDetonationConfig.plagueLandscape
                                || event.landscapeColumns(chunk.x, chunk.z).cardinality() == 256))) continue;
                    String key = event.id + ":" + chunk.x + ":" + chunk.z;
                    ChunkWork task = tasks.get(key);
                    if (task == null || task.chunk != chunk) {
                        task = new ChunkWork(event, chunk, columns);
                        tasks.put(key, task);
                    }
                    active.add(key);
                    queue.add(task);
                }
            }
            tasks.keySet().retainAll(active);
            List<ChunkWork> sorted = new ArrayList<>(queue);
            sorted.sort(Comparator.comparingDouble(task -> task.closest));
            queue.clear();
            queue.addAll(sorted);
        }
    }

    static final class Budget {
        final long deadline = System.nanoTime() + Math.max(1, ArcaneDetonationConfig.workMillisecondsPerTick) * 1000000L;
        int writes = Math.max(1, ArcaneDetonationConfig.blockChangesPerTick);
        int reads = Math.max(1, ArcaneDetonationConfig.blockReadsPerTick);
        boolean available() { return writes > 0 && reads > 16 && System.nanoTime() < deadline; }
    }

    private static final class ChunkWork {
        final Detonation event;
        final Chunk chunk;
        final BitSet done;
        final BitSet terrainDone;
        final BitSet landscapeDone;
        final BitSet biomesChecked = new BitSet(256);
        final Integer[] order = new Integer[256];
        final double closest;
        @Nullable ColumnWork column;
        @Nullable ArcanePlagueLandscape.Plan landscape;
        int landscapeIndex = -1;

        ChunkWork(Detonation event, Chunk chunk, BitSet done) {
            this.event = event;
            this.chunk = chunk;
            this.done = done;
            terrainDone = event.terrainColumns(chunk.x, chunk.z);
            landscapeDone = event.landscapeColumns(chunk.x, chunk.z);
            for (int i = 0; i < 256; i++) order[i] = i;
            Arrays.sort(order, Comparator.comparingDouble(this::distance));
            closest = distance(order[0]);
        }
        String key() { return event.id + ":" + chunk.x + ":" + chunk.z; }
        boolean complete() {
            return done.cardinality() == 256 && (!event.plague || biomesChecked.cardinality() == 256
                    && (!ArcaneDetonationConfig.plagueLandscape || landscapeDone.cardinality() == 256));
        }
        double distance(int index) { return event.distanceSquared(chunk.x * 16 + (index & 15), chunk.z * 16 + (index >> 4)); }

        double nextDistance() {
            for (int index : order) {
                if (!done.get(index)) {
                    int x = chunk.x * 16 + (index & 15);
                    int z = chunk.z * 16 + (index >> 4);
                    if (event.affectsColumn(x, z)) return Math.sqrt(distance(index));
                }
            }
            return Double.MAX_VALUE;
        }

        void advance(WorldServer world, ArcaneDetonationData data, WorkState work, Budget budget, long time) {
            double wave = event.waveRadius(time);
            for (int index : order) {
                if (!budget.available()) return;
                int x = chunk.x * 16 + (index & 15);
                int z = chunk.z * 16 + (index >> 4);
                if (done.get(index)) {
                    if (event.plague && !biomesChecked.get(index)) {
                        if (event.affectsColumn(x, z)) convertBiome(world, work, budget, index, x, z);
                        biomesChecked.set(index);
                    }
                    if (event.plague && !landscapeDone.get(index) && landscapeReady(world, x, z)
                            && !decorateLandscape(world, data, budget, index, x, z)) return;
                    continue;
                }
                if (!event.affectsColumn(x, z)) {
                    done.set(index);
                    biomesChecked.set(index);
                    landscapeDone.set(index);
                    chunk.markDirty();
                    data.markDirty();
                    continue;
                }
                if (distance(index) > wave * wave) return;
                if (column == null || column.index != index) column = new ColumnWork(index, x, z, chunk, event);
                if (!column.advance(world, chunk, event, budget)) return;
                if (event.deformTerrain && !terrainDone.get(index)) {
                    if (!budget.available() || budget.reads < 1024
                            || !ArcaneTerrainAnomalies.ready(world, event, x, z)) return;
                    if (!column.terrainPrepared) {
                        column.terrain = ArcaneTerrainAnomalies.prepare(world, chunk, event, x, z, budget);
                        column.terrainPrepared = true;
                    }
                    if (column.terrain != null && !column.terrain.apply(world, chunk, budget)) return;
                    terrainDone.set(index);
                    chunk.markDirty();
                    data.markDirty();
                }
                if (event.plague && event.randomAt(x, 241, z) < event.surfaceFireChance) {
                    if (!budget.available()) return;
                    BlockPos fire = new BlockPos(x, ArcaneTerrainAnomalies.surfaceY(chunk, x, z) + 1, z);
                    if (BlockPlagueBlueFire.place(world, fire)) budget.writes--;
                }
                if (event.plague) {
                    if (!budget.available()) return;
                    convertBiome(world, work, budget, index, x, z);
                    biomesChecked.set(index);
                }
                done.set(index);
                chunk.markDirty();
                data.markDirty();
                column = null;
                if (event.plague && landscapeReady(world, x, z)
                        && !decorateLandscape(world, data, budget, index, x, z)) return;
            }
        }

        private boolean landscapeReady(WorldServer world, int x, int z) {
            if (!ArcaneDetonationConfig.plagueLandscape || !event.deformTerrain) return true;
            // A rock placed now would look like a structure to a neighboring
            // collapse/lift check. Let those columns settle first, without
            // preventing the conversion worker from advancing to them.
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx, nz = z + dz;
                if (event.affectsColumn(nx, nz)
                        && ArcaneTerrainAnomalies.displacement(event, world.getSeed(), nx, nz) != 0
                        && !event.terrainColumns(nx >> 4, nz >> 4).get((nx & 15) + (nz & 15) * 16)) return false;
            }
            return true;
        }

        private boolean decorateLandscape(WorldServer world, ArcaneDetonationData data, Budget budget,
                int index, int x, int z) {
            if (!ArcaneDetonationConfig.plagueLandscape || landscapeDone.get(index)) return true;
            if (event.affectsColumn(x, z) && ArcanePlagueLandscape.candidate(event, x, z)) {
                if (!budget.available()) return false;
                if (landscapeIndex != index) {
                    if (budget.reads < 1024) return false;
                    landscape = ArcanePlagueLandscape.prepare(world, chunk, event, x, z, budget);
                    landscapeIndex = index;
                }
                if (landscape != null && !landscape.apply(world, chunk, budget)) return false;
            }
            landscapeDone.set(index);
            chunk.markDirty();
            data.markDirty();
            landscape = null;
            landscapeIndex = -1;
            return true;
        }

        private void convertBiome(WorldServer world, WorkState work, Budget budget, int index, int x, int z) {
            Biome before = ArcaneBiomeAccess.getBiome(chunk, index);
            Biome after = ArcanePlagueBiomes.convert(before);
            // Legacy byte truncation can resolve to an unrelated, valid biome.
            // Recover the original DIM55 variant from its unchanged generation map.
            if (!ArcanePlagueBiomes.isPlagued(after)) {
                after = ArcanePlagueBiomes.convert(world.getBiomeProvider().getBiome(new BlockPos(x, 0, z)));
            }
            budget.reads--;
            if (ArcanePlagueBiomes.isPlagued(after) && ArcaneBiomeAccess.setBiome(chunk, index, after)) {
                budget.writes--;
                chunk.markDirty();
                work.dirtyBiomes.add(chunk);
            }
        }
    }

    private static final class ColumnWork {
        final int index;
        final int x;
        final int z;
        final double distance;
        int y;
        int surfaceDepth;
        boolean openAbove = true;
        boolean firstSurface = true;
        boolean ashPlaced;
        boolean terrainPrepared;
        @Nullable ArcaneTerrainAnomalies.Plan terrain;

        ColumnWork(int index, int x, int z, Chunk chunk, Detonation event) {
            this.index = index;
            this.x = x;
            this.z = z;
            distance = Math.sqrt(event.distanceSquared(x, z));
            y = Math.min(254, Math.max(chunk.getHeightValue(x & 15, z & 15), event.center.getY() + 8));
        }

        boolean advance(WorldServer world, Chunk chunk, Detonation event, Budget budget) {
            while (y > 0) {
                if (!budget.available()) return false;
                BlockPos pos = new BlockPos(x, y, z);
                IBlockState before = chunk.getBlockState(pos);
                budget.reads--;
                Block block = before.getBlock();
                if (before.getMaterial() == Material.AIR) { openAbove = true; surfaceDepth = 0; y--; continue; }
                if (block.hasTileEntity(before) || before.getBlockHardness(world, pos) < 0
                        || (block == BlockWarprack.block || block == ArcanePlagueBlocks.WARPRACK)
                            && portalFrame(world, pos)) {
                    openAbove = false;
                    surfaceDepth = 0;
                    y--;
                    continue;
                }
                boolean natural = naturalStone(block);
                if (natural && openAbove) {
                    surfaceDepth = firstSurface || y >= world.getSeaLevel() - 8 ? 8 : 2;
                    firstSurface = false;
                }
                boolean crater = inCrater(event, y) && destructible(before);
                IBlockState after = before;
                if (crater) after = AIR;
                else if (event.plague && ArcanePlagueBlocks.isConvertible(block)) {
                    if (!natural || surfaceDepth > 0 || exposedSide(world, pos, budget)) after = ArcanePlagueBlocks.convert(before);
                }
                if (after != before) {
                    world.setBlockState(pos, after, 2);
                    budget.writes--;
                    if (after == AIR) {
                        openAbove = true;
                        surfaceDepth = 0;
                        y--;
                        continue;
                    }
                }
                if (natural) {
                    if (!ashPlaced && event.plague && distance < 48 && openAbove && y < 254
                            && after.isFullCube() && event.randomAt(x, y, z) < 0.24) {
                        BlockPos above = pos.up();
                        if (chunk.getBlockState(above).getMaterial() == Material.AIR && budget.writes > 0) {
                            world.setBlockState(above, ArcanePlagueBlocks.ASH.getDefaultState(), 2);
                            budget.writes--;
                        }
                        ashPlaced = true;
                    }
                    surfaceDepth = Math.max(0, surfaceDepth - 1);
                }
                openAbove = !after.getMaterial().blocksMovement();
                y--;
            }
            return true;
        }

        private boolean inCrater(Detonation event, int height) {
            if (event.waveOnly || distance > event.blastRadius) return false;
            double shape = 1.0 - distance * distance / (event.blastRadius * (double) event.blastRadius);
            int depth = Math.max(1, (int) (shape * 13.0 + event.randomAt(x, 4, z) * 2.0));
            int roof = event.center.getY() + (int) (shape * 7.0) + 1;
            return height >= event.center.getY() - depth && height <= roof;
        }
    }

    private static boolean naturalStone(Block block) {
        return block == BlockWarprack.block || block == WarpedRuinBlocks.BOG_CRUST
                || block == WarpedRuinBlocks.RIFT_SHALE || block == WarpedRuinBlocks.FARSTONE
                || block == ArcanePlagueBlocks.WARPRACK || block == ArcanePlagueBlocks.BOG_CRUST
                || block == ArcanePlagueBlocks.RIFT_SHALE || block == ArcanePlagueBlocks.FARSTONE;
    }

    private static boolean portalFrame(WorldServer world, BlockPos pos) {
        for (EnumFacing facing : EnumFacing.values()) {
            BlockPos neighbor = pos.offset(facing);
            Chunk chunk = world.getChunkProvider().getLoadedChunk(neighbor.getX() >> 4, neighbor.getZ() >> 4);
            if (chunk != null && chunk.getBlockState(neighbor).getBlock() instanceof BlockPortal) return true;
        }
        return false;
    }

    private static boolean destructible(IBlockState state) {
        Block block = state.getBlock();
        if (block.hasTileEntity(state) || state.getMaterial().isLiquid() || block == Blocks.BEDROCK) return false;
        if (ArcanePlagueBlocks.isConvertible(block) || ArcanePlagueBlocks.isPlagued(block)) return true;
        net.minecraft.util.ResourceLocation name = block.getRegistryName();
        if (name == null || !"minecraft".equals(name.getNamespace())) return false;
        Material material = state.getMaterial();
        return material == Material.ROCK || material == Material.GROUND || material == Material.GRASS
                || material == Material.SAND || material == Material.WOOD || material == Material.LEAVES
                || material == Material.PLANTS || material == Material.VINE || material == Material.SNOW;
    }

    private static boolean exposedSide(WorldServer world, BlockPos pos, Budget budget) {
        for (EnumFacing facing : EnumFacing.values()) {
            for (int distance = 1; distance <= 2; distance++) {
                BlockPos neighbor = pos.offset(facing, distance);
                Chunk chunk = world.getChunkProvider().getLoadedChunk(neighbor.getX() >> 4, neighbor.getZ() >> 4);
                if (chunk == null) break;
                IBlockState state = chunk.getBlockState(neighbor);
                budget.reads--;
                if (!state.getMaterial().blocksMovement()) return true;
            }
        }
        return false;
    }
}
