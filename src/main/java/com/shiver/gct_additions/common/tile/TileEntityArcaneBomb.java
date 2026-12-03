package com.shiver.gct_additions.common.tile;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class TileEntityArcaneBomb extends TileEntity {
    private long startTime = -1L;
    @Nullable private UUID eventId;

    public void arm(UUID id, long time) {
        eventId = id;
        startTime = time;
        markDirty();
    }

    public long getStartTime() { return startTime; }
    public boolean isArmed() { return eventId != null; }
    @Nullable public UUID getEventId() { return eventId; }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState before, IBlockState after) {
        return before.getBlock() != after.getBlock();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        data.setLong("StartTime", startTime);
        if (eventId != null) data.setUniqueId("Event", eventId);
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        startTime = data.hasKey("StartTime") ? data.getLong("StartTime") : -1L;
        eventId = data.hasUniqueId("Event") ? data.getUniqueId("Event") : null;
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager manager, SPacketUpdateTileEntity packet) { readFromNBT(packet.getNbtCompound()); }
}
