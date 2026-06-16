package me.eigenraven.personalspace.block;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import mcp.MethodsReturnNonnullByDefault;
import me.eigenraven.personalspace.gui.TextSliderWidget;
import me.eigenraven.personalspace.net.MessageUpdateWorldList;
import me.eigenraven.personalspace.net.PortalNetwork;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import me.eigenraven.personalspace.PersonalSpaceMod;
import me.eigenraven.personalspace.config.Config;
import me.eigenraven.personalspace.world.DimensionConfig;
import me.eigenraven.personalspace.world.PersonalTeleporter;
import me.eigenraven.personalspace.world.PersonalWorldProvider;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PortalTileEntity extends TileEntity implements IGuiHolder<PosGuiData> {

    public static final EnumFacing DEFAULT_FACING = EnumFacing.NORTH;

    public boolean active = false;
    protected BlockPos target = null;
    public int targetDimId = 0;
    public EnumFacing targetFacing = DEFAULT_FACING;
    public EnumFacing facing = DEFAULT_FACING;

    public PortalTileEntity() {}

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        if (tag.hasKey("x") || tag.hasKey("y") || tag.hasKey("z")) {
            super.readFromNBT(tag);
        }

        if (tag.hasKey("active")) {
            this.active = tag.getBoolean("active");
        }
        if (tag.hasKey("target")) {
            this.targetDimId = tag.getInteger("target");
            this.target = BlockPos.fromLong(tag.getLong("targetPos"));
        }
        if (tag.hasKey("facing")) {
            facing = EnumFacing.byIndex(tag.getInteger("facing"));
        }
        if (tag.hasKey("targetFacing")) {
            targetFacing = EnumFacing.byIndex(tag.getInteger("targetFacing"));
        }
    }

    @Override
    public void markDirty() {
        super.markDirty();
        if (world != null) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("active", this.active);
        tag.setInteger("target", this.targetDimId);
        if (this.target != null) {
            tag.setLong("targetPos", this.target.toLong());
        }
        tag.setInteger("facing", this.facing.ordinal());
        tag.setInteger("targetFacing", this.targetFacing.ordinal());
        return tag;
    }

    @Override
    public @Nullable SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new SPacketUpdateTileEntity(pos, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        if (world.isRemote) {
            readFromNBT(pkt.getNbtCompound());
            PersonalSpaceMod.proxy.closePortalGui(this);
        }
    }

    public void transport(EntityPlayerMP player) {
        if (world.isRemote || !this.active) {
            return;
        }
        if (!DimensionManager.isDimensionRegistered(this.targetDimId)) {
            PersonalSpaceMod.LOG.warn(
                    "Player {} attempted to teleport to dimension {} which is not registered yet",
                    player.getGameProfile(),
                    this.targetDimId);
            return;
        }

        PersonalTeleporter tp = new PersonalTeleporter(this, (WorldServer) world);
        player.server.getPlayerList().transferPlayerToDimension(player, this.targetDimId, tp);
    }

    public BlockPos getTarget() {
        return target;
    }

    public BlockPos getTargetTeleport() {
        return new BlockPos(
            target.getX() + targetFacing.getXOffset(),
            target.getY() + targetFacing.getYOffset(),
            target.getZ() + targetFacing.getZOffset());
    }

    public void linkOtherPortal(boolean spawnNewPortal, EntityPlayerMP player) {
        if (!this.active) {
            return;
        }
        if (world.isRemote) {
            return;
        }
        WorldServer otherWorld = DimensionManager.getWorld(this.targetDimId);
        if (otherWorld == null) {
            DimensionManager.initDimension(this.targetDimId);
            otherWorld = DimensionManager.getWorld(this.targetDimId);
        }
        if (otherWorld == null) {
            PersonalSpaceMod.LOG.fatal("Couldn't initialize world {}", this.targetDimId);
            return;
        }
        BlockPos.MutableBlockPos otherPos = new BlockPos.MutableBlockPos();
        searchloop: for (int otherX = target.getX() - 1; otherX <= target.getX() + 1; otherX++) {
            for (int otherY = target.getY() - 1; otherY <= target.getY() + 1; otherY++) {
                if (otherY < 0 || otherY > otherWorld.getHeight()) continue;
                for (int otherZ = target.getZ() - 1; otherZ <= target.getZ() + 1; otherZ++) {
                    otherPos.setPos(otherX, otherY, otherZ);
                    if (!otherWorld.isBlockLoaded(otherPos)) {
                        otherWorld.getChunkProvider().loadChunk(otherX >> 4, otherZ >> 4);
                    }
                    if (otherWorld.getBlockState(otherPos).getBlock() == Portal.personal_space_portal) {
                        break searchloop;
                    }
                }
            }
        }
        PortalTileEntity otherPortal = null;

        if (otherWorld.getBlockState(otherPos).getBlock() == Portal.personal_space_portal) {
            TileEntity wte = otherWorld.getTileEntity(otherPos);
            if (wte instanceof PortalTileEntity portal) {
                otherPortal = portal;
            }
        } else if (spawnNewPortal) {
            otherPos.setPos(target);
            otherWorld.setBlockState(otherPos, Portal.personal_space_portal.getDefaultState().withProperty(PortalBlock.FACING, facing));
            otherPortal = (PortalTileEntity) otherWorld.getTileEntity(otherPos);
        }
        if (otherPortal != null) {
            otherPortal.active = true;
            DimensionConfig otherPortalDimCfg = DimensionConfig.getForDimension(otherPortal.targetDimId, false);
            if (otherPortal.targetDimId != world.provider.getDimension() && otherPortalDimCfg != null) {
                player.sendMessage(new TextComponentTranslation("chat.personalWorld.relinked.error"));
                return;
            }
            otherPortal.targetDimId = world.provider.getDimension();
            otherPortal.target = new BlockPos(pos);
            otherPortal.targetFacing = facing;
            otherPortal.markDirty();
            player.sendMessage(new TextComponentTranslation("chat.personalWorld.relinked", targetDimId));
            PersonalSpaceMod.LOG.info(
                    "Linked portal at {}:{},{},{} to {}:{},{},{}",
                    targetDimId,
                    otherPos.getX(),
                    otherPos.getY(),
                    otherPos.getZ(),
                    world.provider.getDimension(),
                    pos.getX(),
                    pos.getY(),
                    pos.getZ());
        }
    }

    public void updateSettings(EntityPlayerMP player, DimensionConfig unsafeConfig) {
        if (world.isRemote) {
            return;
        }
        if (!world.canMineBlockBody(player, pos)) {
            // permissions check
            player.sendMessage(new TextComponentTranslation("chat.personalWorld.denied"));
            PersonalSpaceMod.LOG.warn(
                    "Player {} tried to modify settings for portal block @{},{},{} (dim {}, target dim {}), denied - spawn protection.",
                    player,
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    world.provider.getDimension(),
                    targetDimId);
            return;
        }
        // Send a fake block break event to test permissions further
        if (Config.useBlockEventChecks) {
            BlockEvent.BreakEvent fakeBreakEvent = new BlockEvent.BreakEvent(
                world,
                    pos,
                    Portal.personal_space_portal.getDefaultState(),
                    player);
            if (MinecraftForge.EVENT_BUS.post(fakeBreakEvent)) {
                player.sendMessage(new TextComponentTranslation("chat.personalWorld.denied"));
                PersonalSpaceMod.LOG.warn(
                        "Player {} tried to modify settings for portal block @{},{},{} (dim {}, target dim {}), denied - block permission.",
                        player,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        world.provider.getDimension(),
                        targetDimId);
                return;
            }
        }
        if (!DimensionConfig.canUseLayers(unsafeConfig.getLayersAsString(), false)) {
            player.sendMessage(new TextComponentTranslation("chat.personalWorld.badLayers"));
            PersonalSpaceMod.LOG.warn(
                    "Player {} tried to modify settings for portal block @{},{},{} (dim {}, target dim {}), denied - using forbidden layers.",
                    player,
                    pos.getX(),
                    pos.getY(),
                    pos.getZ(),
                    world.provider.getDimension(),
                    targetDimId);
            return;
        }
        if (!DimensionConfig.canUseBiome(unsafeConfig.getBiomeId(), false)) {
            unsafeConfig.setBiomeId("Plains");
        }
        DimensionConfig sanitized = new DimensionConfig();
        sanitized.copyFrom(unsafeConfig, false, true, true);
        boolean createdNewDim = false;
        int targetDimId = 0;
        if (this.world.provider instanceof PersonalWorldProvider) {
            targetDimId = this.world.provider.getDimension();
        } else if (this.active) {
            targetDimId = this.targetDimId;
        }
        boolean changed = true;
        if (targetDimId > 0) {
            DimensionConfig realConfig = DimensionConfig.getForDimension(targetDimId, false);
            if (realConfig == null) {
                return;
            }
            changed = realConfig.copyFrom(sanitized, false, true, realConfig.getAllowGenerationChanges());
            realConfig.setAllowGenerationChanges(false);
            PersonalSpaceMod.INSTANCE.onDimSettingsChangeServer(targetDimId);
        } else {
            if (this.world.provider.getDimension() != 0) {
                return;
            }
            // create new dimension
            targetDimId = DimensionConfig.nextFreeDimId();
            sanitized.setAllowGenerationChanges(false);
            sanitized.registerWithDimensionManager(targetDimId, false);
            PersonalSpaceMod.INSTANCE.onDimSettingsChangeServer(targetDimId);
            this.active = true;
            this.targetDimId = targetDimId;
            this.target = new BlockPos(target.getX(), sanitized.getGroundLevel()+1, target.getZ());
            markDirty();
            createdNewDim = true;

            linkOtherPortal(true, player);
        }
        PortalNetwork.INSTANCE.sendToAll(new MessageUpdateWorldList());
        if (createdNewDim) {
            player.sendMessage(new TextComponentTranslation("chat.personalWorld.created"));
        } else if (changed) {
            player.sendMessage(new TextComponentTranslation("chat.personalWorld.updated"));
        }
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        DimensionConfig newDimension = new DimensionConfig();
        ModularPanel panel = ModularPanel.defaultPanel("portal", 320-16, 244-16);
        panel.child(new TextSliderWidget("gui.personalWorld.skyColor.red")
                .size(128, 12)
                .pos(0, 12)
                .bounds(0, 255)
            .value(new IntSyncValue(
                () -> (newDimension.getSkyColor() >> 16) & 0xFF,
                val -> newDimension.setSkyColor((newDimension.getSkyColor() & ((1 << 8)-1)) | (val << 16))
            )));
        return panel;
    }
}
