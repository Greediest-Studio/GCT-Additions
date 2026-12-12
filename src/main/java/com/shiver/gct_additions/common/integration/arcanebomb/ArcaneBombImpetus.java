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
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import thecodex6824.thaumicaugmentation.ThaumicAugmentation;
import thecodex6824.thaumicaugmentation.api.impetus.CapabilityImpetusStorage;
import thecodex6824.thaumicaugmentation.api.impetus.IImpetusStorage;
import thecodex6824.thaumicaugmentation.api.impetus.node.CapabilityImpetusNode;
import thecodex6824.thaumicaugmentation.api.impetus.node.ConsumeResult;
import thecodex6824.thaumicaugmentation.api.impetus.node.NodeHelper;
import thecodex6824.thaumicaugmentation.api.impetus.node.prefab.BufferedImpetusConsumer;
import thecodex6824.thaumicaugmentation.api.util.DimensionalBlockPos;

final class ArcaneBombImpetus extends BufferedImpetusConsumer implements ICapabilitySerializable<NBTTagCompound> {
    private static final ResourceLocation ID = new ResourceLocation(Tags.MOD_ID, "arcane_bomb_impetus");
    private boolean loaded;

    private ArcaneBombImpetus(TileEntityArcaneBomb tile) {
        super(1, 0, DimensionalBlockPos.INVALID, new Storage(tile));
    }

    static void attach(AttachCapabilitiesEvent<TileEntity> event, TileEntityArcaneBomb tile) {
        event.addCapability(ID, new ArcaneBombImpetus(tile));
    }

    private static ArcaneBombImpetus node(TileEntityArcaneBomb tile) {
        return (ArcaneBombImpetus) tile.getCapability(CapabilityImpetusNode.IMPETUS_NODE, null);
    }

    static void onLoad(TileEntityArcaneBomb tile) {
        ArcaneBombImpetus node = node(tile);
        if (node == null || node.loaded) return;
        node.setLocation(new DimensionalBlockPos(tile.getPos(), tile.getWorld().provider.getDimension()));
        node.init(tile.getWorld());
        ThaumicAugmentation.proxy.registerRenderableImpetusNode(node);
        node.loaded = true;
    }

    static void tick(TileEntityArcaneBomb tile) {
        ArcaneBombImpetus node = node(tile);
        if (node == null || !node.loaded) return;
        NodeHelper.validate(node, tile.getWorld());
        if (!node.getConsumer().canReceive() || node.getNumInputs() == 0) return;

        ConsumeResult result = node.consume(node.getConsumer().getMaxEnergyStored(), false);
        if (result.energyConsumed > 0) {
            NodeHelper.syncAllImpetusTransactions(result.paths.keySet());
            result.paths.forEach(NodeHelper::damageEntitiesFromTransaction);
        }
    }

    static void unload(TileEntityArcaneBomb tile, boolean destroyed) {
        ArcaneBombImpetus node = node(tile);
        if (node == null || !node.loaded) return;
        if (destroyed) {
            if (!tile.getWorld().isRemote) NodeHelper.syncDestroyedImpetusNode(node);
            node.destroy();
        } else {
            node.unload();
        }
        ThaumicAugmentation.proxy.deregisterRenderableImpetusNode(node);
        node.loaded = false;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityImpetusNode.IMPETUS_NODE || capability == CapabilityImpetusStorage.IMPETUS_STORAGE;
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityImpetusNode.IMPETUS_NODE) return CapabilityImpetusNode.IMPETUS_NODE.cast(this);
        if (capability == CapabilityImpetusStorage.IMPETUS_STORAGE) return CapabilityImpetusStorage.IMPETUS_STORAGE.cast(getConsumer());
        return null;
    }

    @Override
    public void deserializeNBT(NBTTagCompound data) {
        // TA's deserializer appends links. A tile update contains a complete snapshot.
        getInputLocations().clear();
        getOutputLocations().clear();
        super.deserializeNBT(data);
    }

    private static final class Storage implements IImpetusStorage {
        private final TileEntityArcaneBomb tile;

        private Storage(TileEntityArcaneBomb tile) { this.tile = tile; }

        @Override
        public long receiveEnergy(long amount, boolean simulate) {
            long remaining = (long) (ArcaneBombEnergyStorage.CAPACITY - tile.getEnergies().getStored(Energy.IMPETUS));
            return (long) tile.receiveEnergy(Energy.IMPETUS, Math.min(amount, remaining), simulate);
        }

        @Override public long getEnergyStored() { return (long) tile.getEnergies().getStored(Energy.IMPETUS); }
        @Override public long getMaxEnergyStored() { return (long) ArcaneBombEnergyStorage.CAPACITY; }
        @Override public boolean canReceive() { return !tile.isArmed() && getEnergyStored() < getMaxEnergyStored(); }
        @Override public long extractEnergy(long amount, boolean simulate) { return 0; }
        @Override public boolean canExtract() { return false; }
    }
}
