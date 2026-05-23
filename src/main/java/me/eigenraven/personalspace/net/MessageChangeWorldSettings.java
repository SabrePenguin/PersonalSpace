package me.eigenraven.personalspace.net;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class MessageChangeWorldSettings implements IMessage {

    public MessageChangeWorldSettings() {}

    @Override
    public void toBytes(ByteBuf buf) {

    }

    @Override
    public void fromBytes(ByteBuf buf) {

    }

    public static class MessageHandlerChangeWorldSettings implements IMessageHandler<MessageChangeWorldSettings, IMessage> {

        @Override
        public IMessage onMessage(MessageChangeWorldSettings message, MessageContext ctx) {
            return null;
        }
    }
}
