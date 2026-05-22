package me.eigenraven.personalspace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

import me.eigenraven.personalspace.block.PortalTileEntity;
import me.eigenraven.personalspace.block.RenderPortal;
import me.eigenraven.personalspace.gui.GuiEditWorld;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.*;

public class ClientProxy extends CommonProxy {

    // preInit "Run before anything else. Read your config, create blocks, items,
    // etc., and register them with the GameRegistry."
    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
    }

    // load "Do your mod setup. Build whatever data structures you care about. Register recipes."
    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        ClientRegistry.bindTileEntitySpecialRenderer(PortalTileEntity.class, new RenderPortal());
    }

    // postInit "Handle interaction with other mods, complete your setup based on this."
    @Override
    public void postInit(FMLPostInitializationEvent event) {
        super.postInit(event);
    }

    @Override
    public void completeInit(FMLLoadCompleteEvent event) {
        super.completeInit(event);
    }

    @Override
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        super.serverAboutToStart(event);
    }

    // register server commands in this event handler
    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        super.serverStarting(event);
    }

    @Override
    public void serverStarted(FMLServerStartedEvent event) {
        super.serverStarted(event);
    }

    @Override
    public void serverStopping(FMLServerStoppingEvent event) {
        super.serverStopping(event);
    }

    @Override
    public void serverStopped(FMLServerStoppedEvent event) {
        super.serverStopped(event);
    }

    @Override
    public void openPortalGui(World world, int x, int y, int z) {
        TileEntity wte = world.getTileEntity(new BlockPos(x, y, z));
        if (!(wte instanceof PortalTileEntity te)) {
            return;
        }
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (!te.active && player.world.provider.getDimension() != 0) {
            player.sendMessage(new TextComponentTranslation("chat.overworldPersonalDimension"));
            return;
        }
        if (!te.active || player.isSneaking()) {
            Minecraft.getMinecraft().displayGuiScreen(new GuiEditWorld(te));
        }
    }

    @Override
    public void closePortalGui(PortalTileEntity owner) {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (screen instanceof GuiEditWorld gui) {
            if (gui.tile == owner) {
                Minecraft.getMinecraft().displayGuiScreen(null);
            }
        }
    }
}
