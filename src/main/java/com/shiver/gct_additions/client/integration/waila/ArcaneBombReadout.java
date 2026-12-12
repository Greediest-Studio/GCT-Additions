package com.shiver.gct_additions.client.integration.waila;

import com.shiver.gct_additions.common.energy.ArcaneBombEnergyStorage;
import com.shiver.gct_additions.common.energy.ArcaneBombEnergyStorage.Energy;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

final class ArcaneBombReadout {
    private static final String PREFIX = "tooltip.gct_additions.arcane_bomb.";

    private ArcaneBombReadout() {}

    static NBTTagCompound snapshot(TileEntityArcaneBomb bomb) {
        ArcaneBombEnergyStorage storage = bomb.getEnergies();
        NBTTagCompound data = new NBTTagCompound();
        for (Energy energy : Energy.values()) {
            data.setDouble(energy.name(), storage.getStored(energy));
        }
        data.setDouble("Imbalance", storage.getImbalanceRatio());
        data.setBoolean("Ready", storage.isBalanced());
        data.setBoolean("Armed", bomb.isArmed());
        return data;
    }

    static void addLines(NBTTagCompound data, Consumer<ITextComponent> output) {
        String capacity = format(ArcaneBombEnergyStorage.CAPACITY);
        for (Energy energy : Energy.values()) {
            String key = PREFIX + energy.name().toLowerCase(Locale.ROOT);
            output.accept(new TextComponentTranslation(key, format(data.getDouble(energy.name())), capacity));
        }
        double ratio = data.getDouble("Imbalance");
        String percent = Double.isFinite(ratio) ? format(ratio * 100) + "%" : "—";
        output.accept(new TextComponentTranslation(PREFIX + "imbalance", percent,
                format(ArcaneBombEnergyStorage.MAX_IMBALANCE * 100) + "%"));
        String status;
        if (data.getBoolean("Armed")) status = "armed";
        else if (data.getBoolean("Ready")) status = "ready";
        else if (!Double.isFinite(ratio)) status = "empty";
        else status = "unbalanced";
        output.accept(new TextComponentTranslation(PREFIX + status));
    }

    private static String format(double value) {
        return BigDecimal.valueOf(value).setScale(6, RoundingMode.CEILING).stripTrailingZeros().toPlainString();
    }
}
