package com.shiver.gct_additions.common.network;

import com.shiver.gct_additions.network.GctAdditionsNetwork;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Transient transfer effects carry no receiver-side binding or persistent network catalogue. */
public final class FarRealmEnergyTransferMessage implements IMessage {
    private static Consumer<FarRealmEnergyTransferMessage> clientReceiver = message -> {};
    private int dimension;
    private BlockPos transmitter = BlockPos.ORIGIN;
    private Vec3d start = Vec3d.ZERO, end = Vec3d.ZERO;
    private long time;
    private boolean active;
    private int outlet = -1;

    public FarRealmEnergyTransferMessage() {}

    public FarRealmEnergyTransferMessage(int dimension, BlockPos transmitter, Vec3d start, Vec3d end,
            long time, boolean active) {
        this(dimension, transmitter, -1, start, end, time, active);
    }

    public FarRealmEnergyTransferMessage(int dimension, BlockPos transmitter, int outlet, Vec3d start, Vec3d end,
            long time, boolean active) {
        this.dimension = dimension;
        this.transmitter = transmitter.toImmutable();
        this.start = start;
        this.end = end;
        this.time = time;
        this.outlet = outlet;
        this.active = active && outlet >= -1 && outlet < 6 && finite(start) && finite(end) && start.squareDistanceTo(end) > 0.0001D;
    }

    /** Do not depend on the sender's tile being present in the receiving client's chunk view. */
    public static void publish(World world, BlockPos transmitter, Vec3d start, @Nullable Vec3d end, boolean active) {
        publish(world, transmitter, -1, start, end, active);
    }

    public static void publish(World world, BlockPos transmitter, int outlet, Vec3d start, @Nullable Vec3d end, boolean active) {
        if (!(world instanceof WorldServer) || world.playerEntities.isEmpty()) return;
        Vec3d target = end == null ? start : end;
        FarRealmEnergyTransferMessage message = new FarRealmEnergyTransferMessage(world.provider.getDimension(),
                transmitter, outlet, start, target, world.getTotalWorldTime(), active);
        for (EntityPlayer player : world.playerEntities) {
            if (!(player instanceof EntityPlayerMP)) continue;
            if (!message.active || distanceSquaredToSegment(player.getPositionVector(), start, target) <= 96.0D * 96.0D) {
                GctAdditionsNetwork.CHANNEL.sendTo(message, (EntityPlayerMP) player);
            }
        }
    }

    public static double distanceSquaredToSegment(Vec3d point, Vec3d start, Vec3d end) {
        if (!finite(point) || !finite(start) || !finite(end)) return Double.POSITIVE_INFINITY;
        Vec3d delta = end.subtract(start);
        double lengthSquared = delta.lengthSquared();
        if (lengthSquared < 0.0001D) return point.squareDistanceTo(start);
        double along = Math.max(0, Math.min(1, point.subtract(start).dotProduct(delta) / lengthSquared));
        return point.squareDistanceTo(start.add(delta.scale(along)));
    }

    private static boolean finite(Vec3d point) {
        return Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }

    public int getDimension() { return dimension; }
    public BlockPos getTransmitter() { return transmitter; }
    public int getOutlet() { return outlet; }
    public String getSourceKey() { return transmitter.toLong() + ":" + outlet; }
    public Vec3d getStart() { return start; }
    public Vec3d getEnd() { return end; }
    public long getTime() { return time; }
    public boolean isActive() { return active; }
    public static void installClientReceiver(Consumer<FarRealmEnergyTransferMessage> receiver) { clientReceiver = receiver; }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension).writeLong(transmitter.toLong()).writeLong(time).writeBoolean(active);
        buffer.writeDouble(start.x).writeDouble(start.y).writeDouble(start.z);
        buffer.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
        buffer.writeByte(outlet);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        transmitter = BlockPos.fromLong(buffer.readLong());
        time = buffer.readLong();
        active = buffer.readBoolean();
        start = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        end = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        outlet = buffer.isReadable() ? buffer.readByte() : -1;
        active &= outlet >= -1 && outlet < 6 && finite(start) && finite(end) && start.squareDistanceTo(end) > 0.0001D;
    }

    public static final class Handler implements IMessageHandler<FarRealmEnergyTransferMessage, IMessage> {
        @Override public IMessage onMessage(FarRealmEnergyTransferMessage message, MessageContext context) {
            ClientTasks.schedule(() -> clientReceiver.accept(message));
            return null;
        }
    }
}
