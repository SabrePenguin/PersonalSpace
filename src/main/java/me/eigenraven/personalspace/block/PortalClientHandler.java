package me.eigenraven.personalspace.block;

import me.eigenraven.personalspace.Tags;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Tags.MODID)
public class PortalClientHandler {

    @SubscribeEvent
    @SuppressWarnings("ConstantConditions")
    public static void onModelRegister(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(
            ItemBlock.getItemFromBlock(Portal.personal_space_portal),
            0,
            new ModelResourceLocation(Portal.personal_space_portal.getRegistryName(), "inventory")
        );
    }
}
