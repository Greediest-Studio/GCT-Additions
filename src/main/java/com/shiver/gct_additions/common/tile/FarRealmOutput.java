package com.shiver.gct_additions.common.tile;

import com.shiver.gct_additions.common.blocks.FarRealmEnergyNetwork;
import com.shiver.gct_additions.common.energy.FarRealmEnergy;
import com.shiver.gct_additions.common.energy.IFarRealmEnergyStorage;
import com.shiver.gct_additions.common.network.FarRealmEnergyTransferMessage;
import javax.annotation.Nullable;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

final class FarRealmOutput {
    final IFarRealmEnergyStorage storage;
    final Vec3d end;

    private FarRealmOutput(IFarRealmEnergyStorage storage, Vec3d end) {
        this.storage = storage;
        this.end = end;
    }

    static void bind(NBTTagCompound data, int dimension, BlockPos receiver) {
        data.setInteger("ReceiverDimension", dimension);
        data.setLong("ReceiverPos", receiver.toLong());
    }

    @Nullable static BlockPos receiver(@Nullable NBTTagCompound data) {
        return data != null && data.hasKey("ReceiverDimension", Constants.NBT.TAG_INT)
                && data.hasKey("ReceiverPos", Constants.NBT.TAG_LONG) ? BlockPos.fromLong(data.getLong("ReceiverPos")) : null;
    }

    @Nullable static FarRealmOutput resolve(World world, BlockPos sourceHost, IFarRealmEnergyStorage source,
            int dimension, @Nullable BlockPos target) {
        if (target == null || dimension != world.provider.getDimension() || !world.isBlockLoaded(target)) return null;
        IBlockState state = world.getBlockState(target);
        if (state.getBlock() != FarRealmEnergyNetwork.RECEIVER) return null;
        TileEntity receiver = world.getTileEntity(target);
        if (!(receiver instanceof TileEntityFarRealmEnergyReceiver) || receiver.isInvalid()) return null;
        EnumFacing facing = state.getValue(BlockDirectional.FACING);
        BlockPos host = target.offset(facing.getOpposite());
        if (host.equals(sourceHost) || !world.isBlockLoaded(host)) return null;
        IFarRealmEnergyStorage destination = FarRealmEnergy.find(world.getTileEntity(host), facing);
        if (destination == null || destination == source || !destination.canReceive()) return null;
        return new FarRealmOutput(destination, FarRealmEnergyNetwork.socket(target, facing));
    }

    static final class Pulse {
        private Vec3d start;
        private Vec3d end;
        private long lastTime;

        void update(World world, BlockPos transmitter, int outlet, Vec3d origin, @Nullable FarRealmOutput active) {
            if (active == null) {
                if (end != null) {
                    FarRealmEnergyTransferMessage.publish(world, transmitter, outlet, start, end, false);
                    end = null;
                }
                return;
            }
            long now = world.getTotalWorldTime();
            if (!active.end.equals(end) || !origin.equals(start) || now - lastTime >= 10) {
                start = origin;
                end = active.end;
                lastTime = now;
                FarRealmEnergyTransferMessage.publish(world, transmitter, outlet, start, end, true);
            }
        }
        void stop(World world, BlockPos transmitter, int outlet) {
            if (end != null) update(world, transmitter, outlet, start, null);
        }
    }
}
