package com.shiver.gct_additions.common.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** Cross-chunk crystal deaths and terminal rifts outlive their individual entity saves. */
public final class RiftEncounterData extends WorldSavedData {
    private static final String KEY = "gct_additions_rift_encounters";
    private final Map<UUID, NBTTagCompound> records = new HashMap<>();

    public RiftEncounterData(String name) { super(name); }

    static RiftEncounterData get(World world) {
        MapStorage storage = world.getPerWorldStorage();
        RiftEncounterData data = (RiftEncounterData) storage.getOrLoadData(RiftEncounterData.class, KEY);
        if (data == null) {
            data = new RiftEncounterData(KEY);
            storage.setData(KEY, data);
        }
        return data;
    }

    NBTTagCompound record(UUID id) { return records.computeIfAbsent(id, key -> new NBTTagCompound()); }

    public static boolean isFinished(World world, UUID id) {
        NBTTagCompound tag = get(world).records.get(id);
        return tag != null && tag.getInteger("Stage") == EntityUnstableFarRealmRift.FINISHED;
    }

    public static void crystalHealth(World world, UUID parent, int index, float health) {
        if (world.isRemote || index < 0 || index > 1) return;
        RiftEncounterData data = get(world);
        data.record(parent).setFloat("CrystalHealth" + index, Math.max(0, Math.min(20, health)));
        data.markDirty();
    }

    public static void crystalDestroyed(World world, UUID parent, int index) {
        if (world.isRemote || index < 0 || index > 1) return;
        RiftEncounterData data = get(world);
        NBTTagCompound record = data.record(parent);
        record.setInteger("DestroyedCrystals", record.getInteger("DestroyedCrystals") | 1 << index);
        record.setFloat("CrystalHealth" + index, 0);
        data.markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound root) {
        records.clear();
        NBTTagList list = root.getTagList("Encounters", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            if (tag.hasUniqueId("Rift")) records.put(tag.getUniqueId("Rift"), tag.getCompoundTag("State").copy());
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound root) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<UUID, NBTTagCompound> entry : records.entrySet()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Rift", entry.getKey());
            tag.setTag("State", entry.getValue().copy());
            list.appendTag(tag);
        }
        root.setTag("Encounters", list);
        return root;
    }
}
