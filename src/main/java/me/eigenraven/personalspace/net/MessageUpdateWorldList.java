package me.eigenraven.personalspace.net;

import io.netty.buffer.ByteBuf;
import me.eigenraven.personalspace.CommonProxy;
import me.eigenraven.personalspace.PersonalSpaceMod;
import me.eigenraven.personalspace.world.DimensionConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.IThreadListener;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MessageUpdateWorldList implements IMessage {

    private static final short MAX_STRING_LEN = 500;

    protected List<String> clientAllowedBiomes;
    protected List<String> clientAllowedBlocks;
    protected List<String> clientAllowedBoundaryBlocks;
    protected List<String> clientAllowedGapBlocks;
    protected List<String> clientAllowedCenterBlocks;

    public MessageUpdateWorldList() {
    }

    public MessageUpdateWorldList(Set<String> biomes, Set<String> blocks, Set<String> boundary, Set<String> gap, Set<String> center) {
        this(new ArrayList<>(biomes), new ArrayList<>(blocks), new ArrayList<>(boundary), new ArrayList<>(gap), new ArrayList<>(center));
    }

    public MessageUpdateWorldList(List<String> biomes, List<String> blocks, List<String> boundary, List<String> gap, List<String> center) {
        clientAllowedBiomes = biomes;
        clientAllowedBlocks = blocks;
        clientAllowedBoundaryBlocks = boundary;
        clientAllowedGapBlocks = gap;
        clientAllowedCenterBlocks = center;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        PacketBuffer pkt = new PacketBuffer(buf);
        listToPkt(pkt, clientAllowedBiomes);
        listToPkt(pkt, clientAllowedBlocks);
        listToPkt(pkt, clientAllowedBoundaryBlocks);
        listToPkt(pkt, clientAllowedGapBlocks);
        listToPkt(pkt, clientAllowedCenterBlocks);
        // Send all dimconfigs
        synchronized (CommonProxy.getDimensionConfigObjects(false)) {
            pkt.writeVarInt(CommonProxy.getDimensionConfigObjects(false).size());
            CommonProxy.getDimensionConfigObjects(false).forEachEntry((dimId, dimCfg) -> {
                pkt.writeVarInt(dimId);
                dimCfg.writeToPacket(pkt);
                return true;
            });
        }
    }

    private void listToPkt(PacketBuffer buffer, List<String> list) {
        buffer.writeVarInt(list.size());
        for (String s: list) {
            buffer.writeString(s);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        PacketBuffer pkt = new PacketBuffer(buf);
        clientAllowedBiomes = pktToList(pkt);
        clientAllowedBlocks = pktToList(pkt);
        clientAllowedBoundaryBlocks = pktToList(pkt);
        clientAllowedGapBlocks = pktToList(pkt);
        clientAllowedCenterBlocks = pktToList(pkt);
        int dimConfigs = pkt.readVarInt();
        for (int i = 0; i < dimConfigs; i++) {
            int dimId = pkt.readVarInt();
            DimensionConfig cfg = DimensionConfig.fromPacket(pkt);
            cfg.registerWithDimensionManager(dimId, true);
        }
    }

    private List<String> pktToList(PacketBuffer buffer) {
        int length = buffer.readVarInt();
        List<String> tmp = new ArrayList<>(length);
        for(int i = 0; i < length; i++) {
            tmp.add(buffer.readString(MAX_STRING_LEN));
        }
        return tmp;
    }

    public static class MessageHandlerUpdateWorldList implements IMessageHandler<MessageUpdateWorldList, IMessage> {

        @Override
        public IMessage onMessage(MessageUpdateWorldList message, MessageContext ctx) {
            IThreadListener listener = Minecraft.getMinecraft();
            listener.addScheduledTask(() -> {
                PersonalSpaceMod.clientAllowedBiomes = message.clientAllowedBiomes;
                PersonalSpaceMod.clientAllowedBlocks = message.clientAllowedBlocks;
                PersonalSpaceMod.clientAllowedBoundaryBlocks = message.clientAllowedBoundaryBlocks;
                PersonalSpaceMod.clientAllowedGapBlocks = message.clientAllowedGapBlocks;
                PersonalSpaceMod.clientAllowedCenterBlocks = message.clientAllowedCenterBlocks;
            });
            return null;
        }
    }
}
