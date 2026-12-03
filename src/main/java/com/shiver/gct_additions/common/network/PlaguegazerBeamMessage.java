package com.shiver.gct_additions.common.network;

import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** The server supplies the same locked, obstruction-clipped segment used for damage. */
public final class PlaguegazerBeamMessage implements IMessage {
    public static final int CHARGE = 0;
    public static final int FIRE = 1;
    public static final int CANCEL = 2;
    public static final double MAX_LENGTH = 24.0D;
    private static Consumer<PlaguegazerBeamMessage> clientReceiver = message -> {};
    private int dimension;
    private int entityId;
    private Vec3d start = Vec3d.ZERO;
    private Vec3d end = Vec3d.ZERO;
    private int phase = CANCEL;
    private int lifetime;
    private boolean valid;

    public PlaguegazerBeamMessage() {}

    public PlaguegazerBeamMessage(int dimension, int entityId, Vec3d start, Vec3d end, int phase, int lifetime) {
        this.dimension = dimension;
        this.entityId = entityId;
        configure(start, end, phase, lifetime);
    }

    private void configure(Vec3d start, Vec3d end, int phase, int lifetime) {
        valid = phase >= CHARGE && phase <= CANCEL && finite(start) && finite(end);
        if (!valid) {
            this.start = this.end = Vec3d.ZERO;
            this.phase = CANCEL;
            this.lifetime = 0;
            return;
        }
        this.start = start;
        Vec3d delta = end.subtract(start);
        double length = Math.sqrt(delta.lengthSquared());
        this.end = length > MAX_LENGTH ? start.add(delta.scale(MAX_LENGTH / length)) : end;
        this.phase = phase;
        this.lifetime = phase == CANCEL ? 0 : MathHelper.clamp(lifetime, 1, 40);
    }

    private static boolean finite(Vec3d v) {
        return v != null && Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z)
                && Math.abs(v.x) <= 30000000.0D && Math.abs(v.z) <= 30000000.0D
                && Math.abs(v.y) <= 4096.0D;
    }

    public static void installClientReceiver(Consumer<PlaguegazerBeamMessage> receiver) {
        clientReceiver = receiver;
    }

    public int getDimension() { return dimension; }
    public int getEntityId() { return entityId; }
    public Vec3d getStart() { return start; }
    public Vec3d getEnd() { return end; }
    public int getPhase() { return phase; }
    public int getLifetime() { return lifetime; }
    public boolean isValid() { return valid; }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension).writeInt(entityId);
        buffer.writeDouble(start.x).writeDouble(start.y).writeDouble(start.z);
        buffer.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
        buffer.writeByte(phase).writeByte(lifetime);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        entityId = buffer.readInt();
        Vec3d from = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        Vec3d to = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        configure(from, to, buffer.readUnsignedByte(), buffer.readUnsignedByte());
    }

    public static final class Handler implements IMessageHandler<PlaguegazerBeamMessage, IMessage> {
        @Override
        public IMessage onMessage(PlaguegazerBeamMessage message, MessageContext context) {
            ClientTasks.schedule(() -> {
                if (message.isValid()) clientReceiver.accept(message);
            });
            return null;
        }
    }
}
