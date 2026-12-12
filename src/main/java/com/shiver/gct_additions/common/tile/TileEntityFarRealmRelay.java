package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.blocks.FarRealmEnergyNetwork;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;

public final class TileEntityFarRealmRelay extends TileEntityFarRealmMachine implements ITickable {
    public static final int CAPACITY = 500000;
    private static final int RATE = TileEntityFarRealmEnergyExtractor.OUTPUT_PER_TICK;
    private final FarRealmOutput.Pulse[] pulses = new FarRealmOutput.Pulse[6];
    private final ItemStackHandler modules = new ItemStackHandler(6) {
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return !stack.isEmpty() && stack.getItem() == Item.getItemFromBlock(FarRealmEnergyNetwork.TRANSMITTER);
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) return stack;
            return super.insertItem(slot, stack.copy(), simulate);
        }
        @Override protected void onContentsChanged(int slot) {
            pulses[slot].stop(world, pos, slot);
            markDirty();
            sync();
        }
    };
    private int nextOutlet;
    private long lastTick = Long.MIN_VALUE;

    public TileEntityFarRealmRelay() {
        super(CAPACITY);
        for (int i = 0; i < pulses.length; i++) pulses[i] = new FarRealmOutput.Pulse();
    }
    @Override public boolean canExtract() { return true; }

    public ItemStack getTransmitter(EnumFacing face) { return modules.getStackInSlot(face.getIndex()).copy(); }
    public ItemStack insertTransmitter(EnumFacing face, ItemStack stack, boolean simulate) {
        return modules.insertItem(face.getIndex(), stack, simulate);
    }
    public ItemStack removeTransmitter(EnumFacing face, boolean simulate) {
        return modules.extractItem(face.getIndex(), 1, simulate);
    }
    public boolean bindTransmitter(EnumFacing face, int dimension, BlockPos receiver) {
        ItemStack module = getTransmitter(face);
        if (module.isEmpty()) return false;
        FarRealmOutput.bind(module.getOrCreateSubCompound("BlockEntityTag"), dimension, receiver);
        modules.setStackInSlot(face.getIndex(), module);
        return true;
    }
    @Override public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing side) {
        return cap != null && cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(cap, side);
    }
    @Override public <T> T getCapability(Capability<T> cap, @Nullable EnumFacing side) {
        if (cap != null && cap == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(modules);
        return super.getCapability(cap, side);
    }

    @Override public void update() {
        if (world == null || world.isRemote || isInvalid() || lastTick == world.getTotalWorldTime()) return;
        lastTick = world.getTotalWorldTime();
        List<Outlet> routes = new ArrayList<>(12);
        for (int offset = 0; offset < 12; offset++) {
            int index = (nextOutlet + offset) % 12;
            EnumFacing face = EnumFacing.byIndex(index % 6);
            Outlet route = index < 6 ? internal(face) : external(face);
            if (route != null) routes.add(route);
        }
        int budget = Math.min(getEnergyStored(), RATE);
        List<Outlet> available = new ArrayList<>(routes);
        int next = -1;
        while (budget > 0 && !available.isEmpty()) {
            int share = budget / available.size();
            int extras = budget % available.size();
            int progress = 0;
            java.util.Iterator<Outlet> it = available.iterator();
            while (it.hasNext()) {
                Outlet route = it.next();
                boolean extra = extras-- > 0;
                int offer = share + (extra ? 1 : 0);
                if (offer == 0) break;
                int accepted = route.send(offer);
                if (accepted > 0 && (extra || next < 0)) next = (route.index + 1) % 12;
                if (accepted < offer) it.remove();
                route.delivered += accepted;
                progress += accepted;
            }
            budget -= progress;
        }
        if (next >= 0) nextOutlet = next;
        for (Outlet route : routes) route.updatePulse();
    }

    @Nullable private Outlet internal(EnumFacing face) {
        int index = face.getIndex();
        ItemStack module = modules.getStackInSlot(index);
        NBTTagCompound data = module.getSubCompound("BlockEntityTag");
        if (data != null) {
            FarRealmOutput out = FarRealmOutput.resolve(world, pos, this, data.getInteger("ReceiverDimension"), FarRealmOutput.receiver(data));
            if (out != null && out.storage.receiveEnergy(RATE, true) > 0) return new Outlet(index, face, out, null);
        }
        pulses[index].stop(world, pos, index);
        return null;
    }

    @Nullable private Outlet external(EnumFacing face) {
        BlockPos portPos = pos.offset(face);
        if (!world.isBlockLoaded(portPos)) return null;
        TileEntity tile = world.getTileEntity(portPos);
        if (!(tile instanceof TileEntityFarRealmEnergyTransmitter) || tile.isInvalid()) return null;
        IBlockState state = world.getBlockState(portPos);
        if (state.getBlock() != FarRealmEnergyNetwork.TRANSMITTER || state.getValue(BlockDirectional.FACING) != face) return null;
        TileEntityFarRealmEnergyTransmitter port = (TileEntityFarRealmEnergyTransmitter) tile;
        FarRealmOutput out = port.resolve(pos, this);
        if (out != null && out.storage.receiveEnergy(RATE, true) > 0) return new Outlet(6 + face.getIndex(), face, out, port);
        port.pulse.stop(world, portPos, -1);
        return null;
    }

    private final class Outlet {
        final int index;
        final EnumFacing face;
        final FarRealmOutput output;
        @Nullable final TileEntityFarRealmEnergyTransmitter external;
        int delivered;

        Outlet(int index, EnumFacing face, FarRealmOutput output, @Nullable TileEntityFarRealmEnergyTransmitter external) {
            this.index = index;
            this.face = face;
            this.output = output;
            this.external = external;
        }
        int send(int offer) {
            if (external != null) return external.deliver(TileEntityFarRealmRelay.this, output.storage, offer);
            int requested = Math.min(offer, output.storage.receiveEnergy(offer, true));
            if (requested <= 0) return 0;
            int reserved = extractEnergy(requested, false);
            int accepted = output.storage.receiveEnergy(reserved, false);
            addEnergy(reserved - accepted);
            return accepted;
        }
        void updatePulse() {
            FarRealmOutput active = delivered > 0 ? output : null;
            if (external != null) {
                BlockPos port = external.getPos();
                external.pulse.update(world, port, -1, FarRealmEnergyNetwork.socket(port, face), active);
            } else {
                Vec3d origin = new Vec3d(pos).add(.5, .5, .5).add(new Vec3d(face.getDirectionVec()).scale(.5));
                pulses[index].update(world, pos, index, origin, active);
            }
        }
    }

    private void stopPulses() {
        for (int i = 0; i < pulses.length; i++) pulses[i].stop(world, pos, i);
    }
    @Override public void invalidate() { stopPulses(); super.invalidate(); }
    @Override public void onChunkUnload() { stopPulses(); super.onChunkUnload(); }
    @Override public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        data.setTag("Transmitters", modules.serializeNBT());
        data.setInteger("NextOutlet", nextOutlet);
        return data;
    }
    @Override public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        NBTTagCompound inventory = data.getCompoundTag("Transmitters").copy();
        inventory.setInteger("Size", 6);
        modules.deserializeNBT(inventory);
        nextOutlet = Math.floorMod(data.getInteger("NextOutlet"), 12);
    }
}
