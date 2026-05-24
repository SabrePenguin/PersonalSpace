package me.eigenraven.personalspace.net;

import io.netty.buffer.ByteBuf;
import me.eigenraven.personalspace.block.PortalTileEntity;
import me.eigenraven.personalspace.world.DimensionConfig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IThreadListener;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class MessageChangeWorldSettings implements IMessage {

    private int dim;
    private BlockPos pos;
    private DimensionConfig config;

    public MessageChangeWorldSettings() {}

    public MessageChangeWorldSettings(TileEntity entity, DimensionConfig config) {
        this.dim = entity.getWorld().provider.getDimension();
        this.pos = entity.getPos();
        this.config = config;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        PacketBuffer buffer = new PacketBuffer(buf);
        buffer.writeVarInt(dim);
        buffer.writeLong(pos.toLong());
        config.writeToPacket(buffer);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        PacketBuffer buffer = new PacketBuffer(buf);
        dim = buffer.readVarInt();
        pos = BlockPos.fromLong(buffer.readLong());
        config.readFromPacket(buffer);
    }

    public static class MessageHandlerChangeWorldSettings implements IMessageHandler<MessageChangeWorldSettings, IMessage> {

        @Override
        public IMessage onMessage(MessageChangeWorldSettings message, MessageContext ctx) {
            EntityPlayerMP sender = ctx.getServerHandler().player;
            if (sender == null) return null;
            IThreadListener listener = sender.getServer();
            listener.addScheduledTask(() -> {
                if (sender.world != null && sender.world.provider.getDimension() == message.dim) {
                    TileEntity te = sender.world.getTileEntity(message.pos);
                    if (te instanceof PortalTileEntity portalTile) {
                        portalTile.updateSettings(sender, message.config);
                    }
                }
            });
            return null;
        }
    }
}
