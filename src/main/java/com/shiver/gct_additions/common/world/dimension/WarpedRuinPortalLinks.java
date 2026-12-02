package com.shiver.gct_additions.common.world.dimension;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

public final class WarpedRuinPortalLinks extends WorldSavedData {
    private static final String DATA_NAME = "gct_additions_warped_ruin_portal_links";
    private final Map<BlockPos, BlockPos> fromDarkerRealm = new HashMap<>();
    private final Map<BlockPos, BlockPos> fromWarpedRuin = new HashMap<>();

    public WarpedRuinPortalLinks(String name) {
        super(name);
    }

    static WarpedRuinPortalLinks get(WorldServer world) {
        MapStorage storage = world.getMapStorage();
        WarpedRuinPortalLinks data = (WarpedRuinPortalLinks) storage.getOrLoadData(WarpedRuinPortalLinks.class, DATA_NAME);
        if (data == null) {
            data = new WarpedRuinPortalLinks(DATA_NAME);
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    @Nullable
    BlockPos find(boolean fromDarker, BlockPos source) {
        return (fromDarker ? fromDarkerRealm : fromWarpedRuin).get(source);
    }

    void link(boolean fromDarker, BlockPos source, BlockPos destination) {
        BlockPos darker = fromDarker ? source : destination;
        BlockPos warped = fromDarker ? destination : source;
        if (warped.equals(fromDarkerRealm.get(darker))) {
            return;
        }
        putLink(darker, warped);
        markDirty();
    }

    private void putLink(BlockPos darker, BlockPos warped) {
        BlockPos oldWarped = fromDarkerRealm.put(darker, warped);
        if (oldWarped != null) {
            fromWarpedRuin.remove(oldWarped);
        }
        BlockPos oldDarker = fromWarpedRuin.put(warped, darker);
        if (oldDarker != null && !oldDarker.equals(darker)) {
            fromDarkerRealm.remove(oldDarker);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound data) {
        fromDarkerRealm.clear();
        fromWarpedRuin.clear();
        NBTTagList links = data.getTagList("links", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < links.tagCount(); i++) {
            NBTTagCompound link = links.getCompoundTagAt(i);
            putLink(BlockPos.fromLong(link.getLong("darker")), BlockPos.fromLong(link.getLong("warped")));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound data) {
        NBTTagList links = new NBTTagList();
        for (Map.Entry<BlockPos, BlockPos> entry : fromDarkerRealm.entrySet()) {
            NBTTagCompound link = new NBTTagCompound();
            link.setLong("darker", entry.getKey().toLong());
            link.setLong("warped", entry.getValue().toLong());
            links.appendTag(link);
        }
        data.setTag("links", links);
        return data;
    }
}
