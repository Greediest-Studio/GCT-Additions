package com.shiver.gct_additions.common.integration.arcanebomb;

import com.shiver.gct_additions.Tags;
import com.shiver.gct_additions.common.energy.ArcaneBombEnergyStorage;
import com.shiver.gct_additions.common.energy.ArcaneBombEnergyStorage.Energy;
import com.shiver.gct_additions.common.tile.TileEntityArcaneBomb;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Optional;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import teamroots.embers.api.capabilities.EmbersCapabilities;
import teamroots.embers.api.power.IEmberCapability;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ArcaneBombEmber {
    private ArcaneBombEmber() {}

    @SubscribeEvent
    @Optional.Method(modid = "embers")
    public static void attach(AttachCapabilitiesEvent<TileEntity> event) {
        if (event.getObject() instanceof TileEntityArcaneBomb) {
            event.addCapability(new ResourceLocation(Tags.MOD_ID, "arcane_bomb_ember"),
                    new Receiver((TileEntityArcaneBomb) event.getObject()));
        }
    }

    private static final class Receiver implements IEmberCapability, ICapabilityProvider {
        private final TileEntityArcaneBomb tile;

        private Receiver(TileEntityArcaneBomb tile) { this.tile = tile; }

        @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
            return capability != null && capability == EmbersCapabilities.EMBER_CAPABILITY;
        }

        @Nullable @Override public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
            return hasCapability(capability, side) ? EmbersCapabilities.EMBER_CAPABILITY.cast(this) : null;
        }

        @Override public double getEmber() { return tile.getEnergies().getStored(Energy.EMBER); }
        @Override public double getEmberCapacity() { return ArcaneBombEnergyStorage.CAPACITY; }
        @Override public void setEmberCapacity(double capacity) {} // Fixed by the block.
        @Override public double removeAmount(double amount, boolean doRemove) { return 0; }
        @Override public double addAmount(double amount, boolean doAdd) {
            return tile.receiveEnergy(Energy.EMBER, amount, !doAdd);
        }

        @Override public void setEmber(double amount) {
            if (tile.isArmed() || !Double.isFinite(amount) || amount == getEmber()) return;
            tile.getEnergies().setStored(Energy.EMBER, amount);
            onContentsChanged();
        }

        @Override public void onContentsChanged() { tile.energyChanged(); }
        @Override public void writeToNBT(NBTTagCompound tag) {
            tag.setDouble("embers:ember", getEmber());
            tag.setDouble("embers:emberCapacity", getEmberCapacity());
        }
        @Override public void readFromNBT(NBTTagCompound tag) {
            if (tag.hasKey("embers:ember", 99)) setEmber(tag.getDouble("embers:ember"));
        }
    }
}
