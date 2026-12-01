package com.shiver.gct_additions.common.network;

import com.shiver.gct_additions.common.entity.EntityZethur.ZethurEntity;
import com.shiver.gct_additions.network.GctAdditionsNetwork;
import io.netty.buffer.ByteBuf;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry.TargetPoint;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class ZethurLightningMessage implements IMessage {
    private int dimension;
    private Vec3d end;
    @Nullable private Vec3d start;
    private long seed;

    public ZethurLightningMessage() {}

    public static ZethurLightningMessage marker(int dimension, Vec3d point) {
        ZethurLightningMessage message = new ZethurLightningMessage();
        message.dimension = dimension;
        message.end = point;
        return message;
    }

    public static ZethurLightningMessage strike(int dimension, Vec3d start, Vec3d end, long seed) {
        ZethurLightningMessage message = marker(dimension, end);
        message.start = start;
        message.seed = seed;
        return message;
    }

    public void sendNearby() {
        // Include viewers within vanilla particle range of either end of the bolt.
        Vec3d center = start == null ? end : start.add(end).scale(0.5D);
        double range = 32.0D + center.distanceTo(end) + ZethurEntity.STRIKE_RADIUS;
        GctAdditionsNetwork.CHANNEL.sendToAllAround(this, new TargetPoint(dimension, center.x, center.y, center.z, range));
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dimension);
        buf.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
        buf.writeBoolean(start != null);
        if (start != null) buf.writeDouble(start.x).writeDouble(start.y).writeDouble(start.z).writeLong(seed);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        dimension = buf.readInt();
        end = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
        start = buf.readBoolean() ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : null;
        if (start != null) seed = buf.readLong();
    }

    public static final class Handler implements IMessageHandler<ZethurLightningMessage, IMessage> {
        @Override
        public IMessage onMessage(ZethurLightningMessage message, MessageContext context) {
            ClientTasks.schedule(() -> {
                World world = ClientTasks.getClientWorld();
                if (world != null && world.provider.getDimension() == message.dimension) message.render(world);
            });
            return null;
        }
    }

    private void render(World world) {
        if (start == null) {
            for (int i = 0; i < 12; i++) {
                double angle = Math.PI * i / 6.0D;
                world.spawnParticle(EnumParticleTypes.SPELL_MOB, end.x + Math.cos(angle) * ZethurEntity.STRIKE_RADIUS,
                        end.y, end.z + Math.sin(angle) * ZethurEntity.STRIKE_RADIUS, 0.48D, 0.67D, 1.0D);
            }
            return;
        }
        Random random = new Random(seed);
        Vec3d difference = end.subtract(start);
        Vec3d previous = start;
        for (int segment = 1; segment <= 6; segment++) {
            Vec3d next = start.add(difference.scale(segment / 6.0D));
            if (segment != 6) next = next.add(random.nextDouble() - 0.5D, 0, random.nextDouble() - 0.5D);
            Vec3d span = next.subtract(previous);
            for (int sample = 0; sample < 7; sample++) {
                Vec3d point = previous.add(span.scale(sample / 7.0D));
                world.spawnParticle(EnumParticleTypes.END_ROD, point.x + random.nextGaussian() * 0.025D,
                        point.y, point.z + random.nextGaussian() * 0.025D, 0, 0, 0);
            }
            previous = next;
        }
        for (int i = 0; i < 16; i++) {
            world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, end.x + random.nextGaussian() * 0.4D,
                    end.y + random.nextGaussian() * 0.25D, end.z + random.nextGaussian() * 0.4D,
                    random.nextGaussian() * 0.04D, random.nextGaussian() * 0.04D, random.nextGaussian() * 0.04D);
        }
    }
}
