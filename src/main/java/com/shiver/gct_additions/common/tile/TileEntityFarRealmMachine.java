package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.energy.FarRealmEnergy;
import com.shiver.gct_additions.common.energy.IFarRealmEnergyStorage;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;

/** Persisted planar storage with deliberately separate simulation and mutation paths. */
public abstract class TileEntityFarRealmMachine extends TileEntity implements IFarRealmEnergyStorage {
    private final int capacity;
    private int energy;

    protected TileEntityFarRealmMachine(int capacity) { this.capacity = capacity; }
    @Override public int getEnergyStored() { return energy; }
    @Override public int getMaxEnergyStored() { return capacity; }
    @Override public boolean canReceive() { return true; }
    @Override public boolean canExtract() { return false; }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        if (!canReceive() || world != null && world.isRemote) return 0;
        int accepted = Math.min(Math.max(0, amount), capacity - energy);
        if (!simulate && accepted > 0) { energy += accepted; markDirty(); }
        return accepted;
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        if (!canExtract() || world != null && world.isRemote) return 0;
        int extracted = Math.min(Math.max(0, amount), energy);
        if (!simulate && extracted > 0) { energy -= extracted; markDirty(); }
        return extracted;
    }

    protected final int addEnergy(int amount) {
        int accepted = Math.min(Math.max(0, amount), capacity - energy);
        if (accepted > 0) { energy += accepted; markDirty(); }
        return accepted;
    }

    protected final boolean consumeEnergy(int amount) {
        if (amount < 0 || energy < amount) return false;
        if (amount > 0) { energy -= amount; markDirty(); }
        return true;
    }

    protected final void sync() {
        if (world != null && !world.isRemote && world.isBlockLoaded(pos)) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 2);
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return FarRealmEnergy.CAPABILITY != null && capability == FarRealmEnergy.CAPABILITY
                || super.hasCapability(capability, facing);
    }

    @Override
    @Nullable
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (FarRealmEnergy.CAPABILITY != null && capability == FarRealmEnergy.CAPABILITY) return FarRealmEnergy.CAPABILITY.cast(this);
        return super.getCapability(capability, facing);
    }

    @Override public boolean shouldRefresh(World world, BlockPos pos, IBlockState before, IBlockState after) {
        return before.getBlock() != after.getBlock();
    }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        data.setInteger("FarRealmEnergy", energy);
        return data;
    }
    @Override public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        energy = Math.max(0, Math.min(capacity, data.getInteger("FarRealmEnergy")));
    }
    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 0, getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager manager, SPacketUpdateTileEntity packet) { readFromNBT(packet.getNbtCompound()); }
}
