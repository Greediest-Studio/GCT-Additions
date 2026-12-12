package com.shiver.gct_additions.common.energy;

/** Four independent native energy amounts; balance compares amounts rather than percentages of capacity. */
public final class ArcaneBombEnergyStorage {
    public enum Energy { MANA, EMBER, POTENTIAL, IMPETUS }
    public static final double CAPACITY = 1000000.0D;
    public static final double MAX_IMBALANCE = 0.03D;
    private final double[] stored = new double[Energy.values().length];

    public double getStored(Energy energy) { return stored[energy.ordinal()]; }
    public double getCapacity() { return CAPACITY; }

    public void setStored(Energy energy, double amount) {
        stored[energy.ordinal()] = Double.isFinite(amount) ? Math.max(0, Math.min(CAPACITY, amount)) : 0;
    }

    public double receive(Energy energy, double amount, boolean simulate) {
        if (!Double.isFinite(amount) || amount <= 0) return 0;
        double accepted = Math.min(amount, CAPACITY - getStored(energy));
        if (!simulate && accepted > 0) stored[energy.ordinal()] += accepted;
        return accepted;
    }

    public double extract(Energy energy, double amount, boolean simulate) {
        if (!Double.isFinite(amount) || amount <= 0) return 0;
        double extracted = Math.min(amount, getStored(energy));
        if (!simulate && extracted > 0) stored[energy.ordinal()] -= extracted;
        return extracted;
    }

    public void clear() { java.util.Arrays.fill(stored, 0); }

    public double getImbalanceRatio() {
        double min = Double.POSITIVE_INFINITY, max = 0, sum = 0;
        for (double amount : stored) { min = Math.min(min, amount); max = Math.max(max, amount); sum += amount; }
        return sum > 0 ? (max - min) / (sum / stored.length) : Double.POSITIVE_INFINITY;
    }

    public boolean isBalanced() {
        for (double amount : stored) if (amount <= 0 || !Double.isFinite(amount)) return false;
        return getImbalanceRatio() <= MAX_IMBALANCE;
    }
}
