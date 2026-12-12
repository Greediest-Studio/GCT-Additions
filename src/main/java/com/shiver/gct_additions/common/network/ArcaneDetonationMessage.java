package com.shiver.gct_additions.common.network;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Compact event snapshot; animation is interpolated on the receiving client. */
public final class ArcaneDetonationMessage implements IMessage {
    private static Consumer<ArcaneDetonationMessage> clientReceiver = message -> {};
    private UUID eventId;
    private int dimension;
    private BlockPos center;
    private long startTime;
    private long detonateTime;
    private int radius;
    private boolean plague;
    private float waveRadius;
    private int duration = 3600;
    private boolean cancelled;
    private boolean waveOnly;

    public ArcaneDetonationMessage() {}

    public ArcaneDetonationMessage(UUID id, int dimension, BlockPos center, long startTime,
            long detonateTime, int radius, boolean plague) {
        this(id, dimension, center, startTime, detonateTime, radius, plague, -1.0F);
    }

    public ArcaneDetonationMessage(UUID id, int dimension, BlockPos center, long startTime,
            long detonateTime, int radius, boolean plague, float waveRadius) {
        this.eventId = id;
        this.dimension = dimension;
        this.center = center.toImmutable();
        this.startTime = startTime;
        this.detonateTime = detonateTime;
        this.radius = radius;
        this.plague = plague;
        this.waveRadius = waveRadius;
    }

    public static void installClientReceiver(Consumer<ArcaneDetonationMessage> receiver) {
        clientReceiver = receiver;
    }

    public UUID getEventId() { return eventId; }
    public int getDimension() { return dimension; }
    public BlockPos getCenter() { return center; }
    public long getStartTime() { return startTime; }
    public long getDetonateTime() { return detonateTime; }
    public int getRadius() { return radius; }
    public boolean hasPlague() { return plague; }
    public float getWaveRadius() { return waveRadius; }
    public int getDuration() { return duration; }
    public boolean isCancelled() { return cancelled; }
    public boolean isWaveOnly() { return waveOnly; }
    public ArcaneDetonationMessage withWaveOnly(boolean waveOnly) { this.waveOnly = waveOnly; return this; }
    public ArcaneDetonationMessage withDuration(int duration) { this.duration = Math.max(waveOnly ? 1 : 400, duration); return this; }
    public ArcaneDetonationMessage withCancelled(boolean cancelled) { this.cancelled = cancelled; return this; }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeLong(eventId.getMostSignificantBits()).writeLong(eventId.getLeastSignificantBits());
        buffer.writeInt(dimension).writeLong(center.toLong());
        buffer.writeLong(startTime).writeLong(detonateTime).writeInt(radius);
        buffer.writeBoolean(plague).writeFloat(waveRadius).writeInt(duration).writeBoolean(cancelled).writeBoolean(waveOnly);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        eventId = new UUID(buffer.readLong(), buffer.readLong());
        dimension = buffer.readInt();
        center = BlockPos.fromLong(buffer.readLong());
        startTime = buffer.readLong();
        detonateTime = buffer.readLong();
        radius = MathHelper.clamp(buffer.readInt(), 1, 2048);
        plague = buffer.readBoolean();
        float progress = buffer.readFloat();
        waveRadius = Float.isFinite(progress) ? MathHelper.clamp(progress, -1.0F, radius) : -1.0F;
        int receivedDuration = buffer.readInt();
        cancelled = buffer.readBoolean();
        waveOnly = buffer.isReadable() && buffer.readBoolean();
        duration = MathHelper.clamp(receivedDuration, waveOnly ? 1 : 400, 24000);
    }

    public static final class Handler implements IMessageHandler<ArcaneDetonationMessage, IMessage> {
        @Override
        public IMessage onMessage(ArcaneDetonationMessage message, MessageContext context) {
            ClientTasks.schedule(() -> clientReceiver.accept(message));
            return null;
        }
    }
}
