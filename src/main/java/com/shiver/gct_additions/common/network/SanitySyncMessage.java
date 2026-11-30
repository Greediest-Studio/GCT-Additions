package com.shiver.gct_additions.common.network;

import com.shiver.gct_additions.common.events.SanityEvents;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class SanitySyncMessage implements IMessage {
    private float sanity;

    public SanitySyncMessage() {
    }

    public SanitySyncMessage(float sanity) {
        this.sanity = sanity;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeFloat(sanity);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        sanity = buf.readFloat();
    }

    public static class Handler implements IMessageHandler<SanitySyncMessage, IMessage> {
        @Override
        public IMessage onMessage(SanitySyncMessage message, MessageContext context) {
            ClientTasks.schedule(() -> {
                EntityPlayer player = ClientTasks.getClientPlayer();
                if (player != null) {
                    player.getEntityData().setFloat(SanityEvents.SANITY_KEY, message.sanity);
                }
            });
            return null;
        }
    }
}
