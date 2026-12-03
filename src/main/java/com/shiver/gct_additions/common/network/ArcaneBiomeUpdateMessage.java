package com.shiver.gct_additions.common.network;

import com.shiver.gct_additions.common.world.arcane.ArcaneBiomeAccess;
import io.netty.buffer.ByteBuf;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Biome changes are not included in vanilla multi-block change packets. */
public final class ArcaneBiomeUpdateMessage implements IMessage {
    private int dimension;
    private int chunkX;
    private int chunkZ;
    private final int[] biomes = new int[256];

    public ArcaneBiomeUpdateMessage() {}
    public ArcaneBiomeUpdateMessage(int dimension, Chunk chunk) {
        this.dimension = dimension;
        chunkX = chunk.x;
        chunkZ = chunk.z;
        System.arraycopy(ArcaneBiomeAccess.getBiomeIds(chunk), 0, biomes, 0, biomes.length);
    }
    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeInt(dimension).writeInt(chunkX).writeInt(chunkZ);
        for (int biome : biomes) buffer.writeInt(biome);
    }
    @Override public void fromBytes(ByteBuf buffer) {
        dimension = buffer.readInt();
        chunkX = buffer.readInt();
        chunkZ = buffer.readInt();
        for (int i = 0; i < biomes.length; i++) biomes[i] = buffer.readInt();
    }
    public static final class Handler implements IMessageHandler<ArcaneBiomeUpdateMessage, IMessage> {
        @Override public IMessage onMessage(ArcaneBiomeUpdateMessage message, MessageContext context) {
            ClientTasks.schedule(() -> {
                World world = ClientTasks.getClientWorld();
                if (world == null || world.provider.getDimension() != message.dimension) return;
                Chunk chunk = world.getChunkProvider().getLoadedChunk(message.chunkX, message.chunkZ);
                if (chunk == null) return;
                ArcaneBiomeAccess.setBiomeIds(chunk, message.biomes);
                world.getBiomeProvider().cleanupCache();
                world.markBlockRangeForRenderUpdate(message.chunkX << 4, 0, message.chunkZ << 4,
                        (message.chunkX << 4) + 15, 255, (message.chunkZ << 4) + 15);
            });
            return null;
        }
    }
}
