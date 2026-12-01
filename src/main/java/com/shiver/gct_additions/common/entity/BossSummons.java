package com.shiver.gct_additions.common.entity;

import com.shiver.gct_additions.Tags;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** 归属与名额随世界保存；卸载的召唤物仍占名额，死亡或自然消失才释放。 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public class BossSummons extends WorldSavedData implements IWorldEventListener {
    private static final String DATA = "gct_boss_summons";
    private static final String OWNER = "gctSummoner";
    private final Map<UUID, Set<UUID>> summons = new HashMap<>();

    public BossSummons(String name) { super(name); }

    private static BossSummons get(World world) {
        BossSummons data = (BossSummons) world.getPerWorldStorage().getOrLoadData(BossSummons.class, DATA);
        if (data == null) {
            data = new BossSummons(DATA);
            world.getPerWorldStorage().setData(DATA, data);
        }
        return data;
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        if (!event.getWorld().isRemote) event.getWorld().addEventListener(get(event.getWorld()));
    }

    public static boolean spawn(Entity owner, Entity summon, int limit) {
        if (owner.world.isRemote || !owner.isEntityAlive()) return false;
        BossSummons data = get(owner.world);
        Set<UUID> ids = data.summons.computeIfAbsent(owner.getUniqueID(), key -> new HashSet<>());
        if (ids.size() >= limit) return false;
        summon.getEntityData().setUniqueId(OWNER, owner.getUniqueID());
        ids.add(summon.getUniqueID());
        data.markDirty();
        if (owner.world.spawnEntity(summon)) return true;
        ids.remove(summon.getUniqueID());
        return false;
    }

    public static boolean hasCapacity(Entity owner, int limit) {
        Set<UUID> ids = get(owner.world).summons.get(owner.getUniqueID());
        return (ids == null ? 0 : ids.size()) < limit;
    }

    public static void clear(Entity owner) {
        if (!(owner.world instanceof WorldServer)) return;
        BossSummons data = get(owner.world);
        Set<UUID> ids = data.summons.remove(owner.getUniqueID());
        if (ids == null) return;
        data.markDirty();
        for (UUID id : ids) {
            Entity summon = ((WorldServer) owner.world).getEntityFromUuid(id);
            if (summon != null) summon.setDead();
        }
        // 未加载的召唤物在 onEntityAdded 中清理，不为清理而加载区块。
    }

    @Override
    public void onEntityAdded(Entity entity) {
        NBTTagCompound tag = entity.getEntityData();
        if (!tag.hasUniqueId(OWNER)) return;
        Set<UUID> ids = summons.get(tag.getUniqueId(OWNER));
        if (ids == null || !ids.contains(entity.getUniqueID())) entity.setDead();
    }

    @Override
    public void onEntityRemoved(Entity entity) {
        NBTTagCompound tag = entity.getEntityData();
        if (!entity.isDead || !tag.hasUniqueId(OWNER)) return;
        UUID owner = tag.getUniqueId(OWNER);
        Set<UUID> ids = summons.get(owner);
        if (ids != null && ids.remove(entity.getUniqueID())) {
            if (ids.isEmpty()) summons.remove(owner);
            markDirty();
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        summons.clear();
        NBTTagList entries = tag.getTagList("summons", 10);
        for (int i = 0; i < entries.tagCount(); i++) {
            NBTTagCompound entry = entries.getCompoundTagAt(i);
            summons.computeIfAbsent(entry.getUniqueId("owner"), key -> new HashSet<>()).add(entry.getUniqueId("entity"));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList entries = new NBTTagList();
        summons.forEach((owner, ids) -> ids.forEach(id -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setUniqueId("owner", owner);
            entry.setUniqueId("entity", id);
            entries.appendTag(entry);
        }));
        tag.setTag("summons", entries);
        return tag;
    }

    public void notifyBlockUpdate(World w, BlockPos p, IBlockState old, IBlockState state, int flags) {}
    public void notifyLightSet(BlockPos pos) {}
    public void markBlockRangeForRenderUpdate(int a, int b, int c, int d, int e, int f) {}
    public void playSoundToAllNearExcept(EntityPlayer p, SoundEvent s, SoundCategory c, double x, double y, double z, float v, float pitch) {}
    public void playRecord(SoundEvent sound, BlockPos pos) {}
    public void spawnParticle(int id, boolean range, double x, double y, double z, double sx, double sy, double sz, int... args) {}
    public void spawnParticle(int id, boolean range, boolean minimal, double x, double y, double z, double sx, double sy, double sz, int... args) {}
    public void broadcastSound(int id, BlockPos pos, int data) {}
    public void playEvent(EntityPlayer player, int type, BlockPos pos, int data) {}
    public void sendBlockBreakProgress(int id, BlockPos pos, int progress) {}
}
