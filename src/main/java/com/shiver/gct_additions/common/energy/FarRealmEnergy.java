package com.shiver.gct_additions.common.energy;

import javax.annotation.Nullable;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;

/** Capability entry point for future machines that consume far-realm energy. */
public final class FarRealmEnergy {
    @CapabilityInject(IFarRealmEnergyStorage.class)
    public static Capability<IFarRealmEnergyStorage> CAPABILITY;
    private static boolean registered;

    private FarRealmEnergy() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CapabilityManager.INSTANCE.register(IFarRealmEnergyStorage.class,
                new Capability.IStorage<IFarRealmEnergyStorage>() {
                    @Override public NBTBase writeNBT(Capability<IFarRealmEnergyStorage> capability,
                            IFarRealmEnergyStorage instance, EnumFacing side) {
                        return new NBTTagInt(instance.getEnergyStored());
                    }
                    @Override public void readNBT(Capability<IFarRealmEnergyStorage> capability,
                            IFarRealmEnergyStorage instance, EnumFacing side, NBTBase tag) {
                        if (tag instanceof NBTTagInt) instance.receiveEnergy(Math.max(0, ((NBTTagInt) tag).getInt()), false);
                    }
                }, () -> new Buffer(10000));
    }

    @Nullable
    public static IFarRealmEnergyStorage find(TileEntity tile, EnumFacing side) {
        if (tile == null || tile.isInvalid()) return null;
        if (CAPABILITY != null && tile.hasCapability(CAPABILITY, side)) {
            IFarRealmEnergyStorage storage = tile.getCapability(CAPABILITY, side);
            if (storage != null) return storage;
        }
        return tile instanceof IFarRealmEnergyStorage ? (IFarRealmEnergyStorage) tile : null;
    }

    private static final class Buffer implements IFarRealmEnergyStorage {
        private final int capacity;
        private int stored;
        Buffer(int capacity) { this.capacity = capacity; }
        @Override public int receiveEnergy(int amount, boolean simulate) {
            int accepted = Math.min(Math.max(0, amount), capacity - stored);
            if (!simulate) stored += accepted;
            return accepted;
        }
        @Override public int extractEnergy(int amount, boolean simulate) {
            int extracted = Math.min(Math.max(0, amount), stored);
            if (!simulate) stored -= extracted;
            return extracted;
        }
        @Override public int getEnergyStored() { return stored; }
        @Override public int getMaxEnergyStored() { return capacity; }
        @Override public boolean canReceive() { return true; }
        @Override public boolean canExtract() { return true; }
    }
}
