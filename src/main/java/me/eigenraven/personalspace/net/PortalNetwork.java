package me.eigenraven.personalspace.net;

import me.eigenraven.personalspace.Tags;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public class PortalNetwork {
    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel(Tags.MODID);

    public static void initPackets() {
        INSTANCE.registerMessage(MessageUpdateWorldList.MessageHandlerUpdateWorldList.class, MessageUpdateWorldList.class, 0, Side.CLIENT);
        INSTANCE.registerMessage(MessageChangeWorldSettings.MessageHandlerChangeWorldSettings.class, MessageChangeWorldSettings.class, 1, Side.SERVER);
    }
}
