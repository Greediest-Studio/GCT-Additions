package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.blocks.FarRealmEnergyNetwork;
import com.shiver.gct_additions.common.energy.FarRealmEnergy;
import com.shiver.gct_additions.common.energy.IFarRealmEnergyStorage;
import javax.annotation.Nullable;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;

public final class TileEntityFarRealmEnergyTransmitter extends TileEntity implements ITickable {
    private static final int RATE = TileEntityFarRealmEnergyExtractor.OUTPUT_PER_TICK;
    private int targetDimension;
    @Nullable private BlockPos target;
    private int pending;
    final FarRealmOutput.Pulse pulse = new FarRealmOutput.Pulse();

    @Override public void onLoad() {
        super.onLoad();
        FarRealmEnergyNetwork.scheduleSupportCheck(this, FarRealmEnergyNetwork.TRANSMITTER);
    }

    public void bind(int dimension, BlockPos receiver) {
        if (dimension == targetDimension && receiver.equals(target)) return;
        stopPulse();
        targetDimension = dimension;
        target = receiver.toImmutable();
        markDirty();
    }

    @Override public void update() {
        if (world == null || world.isRemote) return;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != FarRealmEnergyNetwork.TRANSMITTER) { stopPulse(); return; }
        EnumFacing facing = state.getValue(BlockDirectional.FACING);
        BlockPos host = pos.offset(facing.getOpposite());
        TileEntity tile = world.isBlockLoaded(host) ? world.getTileEntity(host) : null;
        if (tile instanceof TileEntityFarRealmRelay && !tile.isInvalid()) {
            ((TileEntityFarRealmRelay) tile).update();
            return;
        }
        IFarRealmEnergyStorage source = FarRealmEnergy.find(tile, facing);
        FarRealmOutput output = source != null && source.canExtract() ? resolve(host, source) : null;
        if (output != null && deliver(source, output.storage, RATE) > 0) {
            pulse.update(world, pos, -1, FarRealmEnergyNetwork.socket(pos, facing), output);
        } else stopPulse();
    }

    @Nullable FarRealmOutput resolve(BlockPos host, IFarRealmEnergyStorage source) {
        return FarRealmOutput.resolve(world, host, source, targetDimension, target);
    }

    int deliver(IFarRealmEnergyStorage source, IFarRealmEnergyStorage destination, int limit) {
        int capacity = Math.min(limit, destination.receiveEnergy(limit, true));
        if (capacity <= 0) return 0;
        if (pending > 0) {
            int accepted = destination.receiveEnergy(Math.min(pending, capacity), false);
            if (accepted > 0) {
                pending -= accepted;
                markDirty();
            }
            return accepted;
        }
        int available = Math.min(capacity, source.extractEnergy(capacity, true));
        if (available <= 0) return 0;
        int extracted = source.extractEnergy(available, false);
        if (extracted <= 0) return 0;
        int accepted = destination.receiveEnergy(extracted, false);
        int remainder = extracted - accepted;
        if (remainder > 0) {
            // Native extractors only expose an output. Refund internally when another mod's
            // destination accepts less than simulated. Keep any non-refundable energy in transit.
            int refunded = source instanceof TileEntityFarRealmMachine
                    ? ((TileEntityFarRealmMachine) source).addEnergy(remainder)
                    : source.canReceive() ? source.receiveEnergy(remainder, false) : 0;
            pending = remainder - refunded;
            if (pending > 0) markDirty();
        }
        return accepted;
    }

    private void stopPulse() {
        pulse.stop(world, pos, -1);
    }

    @Override public void invalidate() {
        stopPulse();
        super.invalidate();
    }
    @Override public void onChunkUnload() {
        stopPulse();
        super.onChunkUnload();
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        if (target != null) FarRealmOutput.bind(data, targetDimension, target);
        if (pending > 0) data.setInteger("EnergyInTransit", pending);
        return data;
    }
    @Override public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        targetDimension = data.getInteger("ReceiverDimension");
        target = FarRealmOutput.receiver(data);
        pending = Math.max(0, Math.min(RATE, data.getInteger("EnergyInTransit")));
    }
}
