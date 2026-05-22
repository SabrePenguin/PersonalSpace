package me.eigenraven.personalspace.block;

import java.util.ArrayList;

import me.eigenraven.personalspace.Tags;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import me.eigenraven.personalspace.PersonalSpaceMod;

public class PortalBlock extends Block implements ITileEntityProvider {

    public PortalBlock(boolean isMigration) {
        super(Material.ROCK);
        this.setRegistryName(Tags.MODID, "personalSpacePortal");
        this.setHardness(25.0F);
        this.setResistance(6000000.0F);
        this.setLightOpacity(0);
        this.setCreativeTab(CreativeTabs.TRANSPORTATION);
    }

    @Override //TODO: Tesr?
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }


    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new PortalTileEntity();
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (worldIn.isRemote) {
            PersonalSpaceMod.proxy.openPortalGui(worldIn, pos.getX(), pos.getY(), pos.getZ());
            return true;
        } else {
            TileEntity wte = worldIn.getTileEntity(pos);
            if (!(wte instanceof PortalTileEntity te)) {
                return false;
            }
            if (te.active && !playerIn.isSneaking() && playerIn instanceof EntityPlayerMP mp) {
                te.transport(mp);
                return true;
            }
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack fromItem) {
        TileEntity wte = world.getTileEntity(pos);
        if (!(wte instanceof PortalTileEntity te)) {
            return;
        }
        double dx = placer.posX - (double) pos.getX();
        double dz = placer.posZ - (double) pos.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            te.facing = (dx > 0) ? EnumFacing.EAST : EnumFacing.WEST;
        } else {
            te.facing = (dz > 0) ? EnumFacing.SOUTH : EnumFacing.NORTH;
        }
        if (world.isRemote) {
            return;
        }
        if (fromItem.hasTagCompound()) {
            te.readFromNBT(fromItem.getTagCompound());
            EntityPlayerMP player = null;
            if (placer instanceof EntityPlayerMP) {
                player = (EntityPlayerMP) placer;
            }
            te.linkOtherPortal(false, player);
        }
        te.markDirty();
    }

    ItemStack getItemStack(IBlockAccess w, BlockPos pos) {
        ItemStack drop = new ItemStack(PersonalSpaceMod.BLOCK_PORTAL);
        TileEntity wte = w.getTileEntity(pos);
        if (wte instanceof PortalTileEntity te) {
            NBTTagCompound tag = new NBTTagCompound();
            te.writeToNBT(tag);
            tag.removeTag("x");
            tag.removeTag("y");
            tag.removeTag("z");
            tag.removeTag("facing");
            drop.setTagCompound(tag);
        }
        return drop;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        drops.add(getItemStack(world, pos));
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return getItemStack(world, pos);
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        if (willHarvest) {
            dropBlockAsItem(world, pos, state, 0);
        }
        super.removedByPlayer(state, world, pos, player, willHarvest);
        return false;
    }
}
