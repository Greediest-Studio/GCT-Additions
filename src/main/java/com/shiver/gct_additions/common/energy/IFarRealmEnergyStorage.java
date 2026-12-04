package com.shiver.gct_additions.common.energy;

/** A distinct planar energy, deliberately independent of Forge/RF energy. */
public interface IFarRealmEnergyStorage {
    int receiveEnergy(int amount, boolean simulate);
    int extractEnergy(int amount, boolean simulate);
    int getEnergyStored();
    int getMaxEnergyStored();
    boolean canReceive();
    boolean canExtract();
}
