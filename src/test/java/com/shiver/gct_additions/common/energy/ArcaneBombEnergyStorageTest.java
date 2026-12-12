package com.shiver.gct_additions.common.energy;

import com.shiver.gct_additions.common.energy.ArcaneBombEnergyStorage.Energy;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArcaneBombEnergyStorageTest {
    @Test
    void requiresEveryEnergyEvenWhenEmptyStoresAreEqual() {
        ArcaneBombEnergyStorage storage = new ArcaneBombEnergyStorage();
        assertFalse(storage.isBalanced());
        for (Energy missing : Energy.values()) {
            for (Energy energy : Energy.values()) storage.setStored(energy, energy == missing ? 0 : 2000);
            assertFalse(storage.isBalanced(), "Missing " + missing);
        }
    }

    @Test
    void includesExactThreePercentButRejectsLargerRange() {
        ArcaneBombEnergyStorage storage = amounts(1970, 2000, 2000, 2030);
        assertEquals(0.03, storage.getImbalanceRatio(), 1e-15);
        assertTrue(storage.isBalanced());
        storage.setStored(Energy.IMPETUS, 2030.0001);
        assertFalse(storage.isBalanced());
    }

    @Test
    void comparesRangeToMeanOfNativeAmounts() {
        assertTrue(amounts(1, 1, 1, 1).isBalanced());
        assertTrue(amounts(100, 101, 100, 100).isBalanced());
        assertFalse(amounts(100, 104, 100, 100).isBalanced());
        assertTrue(amounts(500000, 500001, 499999, 500000).isBalanced());
        assertTrue(amounts(1000000, 1000000, 1000000, 1000000).isBalanced());
    }

    @Test
    void malformedPersistedAmountsCannotBypassActivationRule() {
        for (double amount : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1}) {
            ArcaneBombEnergyStorage storage = amounts(2000, 2000, 2000, amount);
            assertFalse(storage.isBalanced());
        }
    }

    private static ArcaneBombEnergyStorage amounts(double mana, double ember, double potential, double impetus) {
        ArcaneBombEnergyStorage storage = new ArcaneBombEnergyStorage();
        double[] amounts = {mana, ember, potential, impetus};
        for (Energy energy : Energy.values()) storage.setStored(energy, amounts[energy.ordinal()]);
        return storage;
    }
}
