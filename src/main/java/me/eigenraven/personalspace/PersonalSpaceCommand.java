package me.eigenraven.personalspace;

import java.util.List;

import mcp.MethodsReturnNonnullByDefault;
import me.eigenraven.personalspace.block.Portal;
import me.eigenraven.personalspace.net.MessageUpdateWorldList;
import me.eigenraven.personalspace.net.PortalNetwork;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import me.eigenraven.personalspace.config.Config;
import me.eigenraven.personalspace.net.Packets;
import me.eigenraven.personalspace.world.DimensionConfig;
import me.eigenraven.personalspace.world.PersonalTeleporter;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PersonalSpaceCommand extends CommandBase {

    @Override
    public String getName() {
        return "pspace";
    }

    /**
     * Return the required permission level for this command.
     */
    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.pspace.usage";
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 1) {
            throw new WrongUsageException("commands.pspace.usage");
        }
        if (args[0].equalsIgnoreCase("ls")) {
            CommonProxy.getDimensionConfigObjects(false).forEachEntry((dimId, dimCfg) -> {
                if (dimCfg == null) {
                    return true;
                }
                sender.sendMessage(new TextComponentString(String.format("%d: %s", dimId, dimCfg.getSaveDir(dimId))));
                return true;
            });
            return;
        }
        if (args[0].equalsIgnoreCase("where")) {
            if (args.length < 2) {
                throw new WrongUsageException("commands.pspace.usage");
            }
            EntityPlayerMP player = getPlayer(server, sender, args[1]);
            sender.sendMessage(
                new TextComponentTranslation(
                    "commands.pspace.where",
                    sender.getName(),
                    player.world.provider.getDimension()
                ));
            return;
        }
        if (args[0].equalsIgnoreCase("tpx")) {
            if (args.length < 3) {
                throw new WrongUsageException("commands.pspace.usage");
            }
            EntityPlayerMP player = getPlayer(server, sender, args[1]);
            int dim = sender.getEntityWorld().provider.getDimension();
            if (!DimensionManager.isDimensionRegistered(dim)) {
                throw new CommandException("commands.pspace.badDimension");
            }
            WorldServer dimWorld = DimensionManager.getWorld(dim);
            if (dimWorld == null) {
                DimensionManager.initDimension(dim);
                dimWorld = DimensionManager.getWorld(dim);
                if (dimWorld == null) {
                    throw new CommandException("commands.pspace.badDimension");
                }
            }
            BlockPos target = dimWorld.getSpawnPoint();
            target = dimWorld.getTopSolidOrLiquidBlock(target).offset(EnumFacing.UP);
            double x = target.getX(), y = target.getY(), z = target.getZ();
            if (args.length >= 6) {
                BlockPos coords = sender.getPosition();
                BlockPos p = parseBlockPos(sender, args, 3, false);
                x = p.getX();
                y = p.getY();
                z = p.getZ();
            }
            PersonalTeleporter tp = new PersonalTeleporter(dimWorld, new BlockPos((int) x, (int) y, (int) z));
            player.server.getPlayerList().transferPlayerToDimension(player, dim, tp);
            sender.sendMessage(
                new TextComponentTranslation("commands.pspace.tpx", sender.getName(), dim, x, y, z));
            return;
        }
        if (args[0].equalsIgnoreCase("give-portal")) {
            if (args.length < 3) {
                throw new WrongUsageException("commands.pspace.usage");
            }
            EntityPlayerMP player = getPlayer(server, sender, args[1]);
            int dim = parseInt(args[2]);
            if (!DimensionManager.isDimensionRegistered(dim)) {
                throw new CommandException("commands.pspace.badDimension");
            }
            WorldServer dimWorld = DimensionManager.getWorld(dim);
            if (dimWorld == null) {
                DimensionManager.initDimension(dim);
                dimWorld = DimensionManager.getWorld(dim);
                if (dimWorld == null) {
                    throw new CommandException("commands.pspace.badDimension");
                }
            }
            BlockPos target = dimWorld.getSpawnPoint();
            target = dimWorld.getTopSolidOrLiquidBlock(target.offset(EnumFacing.UP));
            double x = target.getX(), y = target.getY(), z = target.getZ();
            if (args.length >= 6) {
                BlockPos coords = sender.getPosition();
                BlockPos p = parseBlockPos(sender, args, 3, false);
                x = p.getX();
                y = p.getY();
                z = p.getZ();
            }
            ItemStack itemstack = new ItemStack(Portal.personal_space_portal, 1, 0);
            NBTTagCompound tag = new NBTTagCompound();
            tag.setBoolean("active", true);
            tag.setIntArray("target", new int[] { dim, (int) x, (int) y, (int) z });
            itemstack.setTagCompound(tag);
            EntityItem entityitem = player.dropItem(itemstack, false);
            entityitem.setNoPickupDelay();
            entityitem.setOwner(player.getName());
            return;
        }
        if (args[0].equalsIgnoreCase("allow-worldgen-change")) {
            if (args.length < 2) {
                throw new WrongUsageException("commands.pspace.usage");
            }
            int dim = parseInt(args[1]);
            DimensionConfig cfg = DimensionConfig.getForDimension(dim, false);
            if (cfg == null) {
                throw new CommandException("commands.pspace.badDimension");
            }
            cfg.setAllowGenerationChanges(true);
            PortalNetwork.INSTANCE.sendToAll(new MessageUpdateWorldList());
            sender.sendMessage(
                new TextComponentTranslation(
                    "commands.pspace.allow-worldgen-change",
                    sender.getName(),
                    dim));
            return;
        }
        if (args[0].equalsIgnoreCase("reload-config")) {
            java.io.File configFile = Config.getSavedConfigFile();
            if (configFile == null) {
                throw new CommandException("commands.pspace.reload-config.fail");
            }
            Config.synchronizeConfiguration(configFile);
            PortalNetwork.INSTANCE.sendToAll(new MessageUpdateWorldList());
            sender.sendMessage(new TextComponentTranslation("commands.pspace.reload-config.success"));
            return;
        }

        throw new WrongUsageException("commands.pspace.usage");
    }

    /**
     * Adds the strings available in this command to the given list of tab completion options.
     */
    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        return switch (args.length) {
            case 0, 1 -> getListOfStringsMatchingLastWord(
                    args,
                    "ls",
                    "where",
                    "tpx",
                    "give-portal",
                    "allow-worldgen-change",
                    "reload-config");
            case 2 -> getListOfStringsMatchingLastWord(args, sender.getServer().getOnlinePlayerNames());
            default -> null;
        };
    }

    /**
     * Return whether the specified command parameter index is a username parameter.
     */
    public boolean isUsernameIndex(String[] args, int idx) {
        return idx == 1;
    }
}
