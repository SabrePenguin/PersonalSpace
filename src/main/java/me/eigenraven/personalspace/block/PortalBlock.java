package me.eigenraven.personalspace.block;

import mcp.MethodsReturnNonnullByDefault;
import me.eigenraven.personalspace.Tags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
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
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PortalBlock extends Block {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    protected static final AxisAlignedBB AABB = new AxisAlignedBB(0, 0, 0, 1, 0.75, 1);

    public PortalBlock() {
        super(Material.ROCK);
        this.setRegistryName(Tags.MODID, "personal_space_portal");
        this.setHardness(25.0F);
        this.setResistance(6000000.0F);
        this.setLightOpacity(0);
        this.setCreativeTab(CreativeTabs.TRANSPORTATION);
        this.setDefaultState(this.getDefaultState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return AABB;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public @Nullable TileEntity createTileEntity(World world, IBlockState state) {
        return new PortalTileEntity();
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
        EnumFacing opposite = placer.getHorizontalFacing().getOpposite();
        world.setBlockState(pos, state.withProperty(FACING, opposite));
        TileEntity wte = world.getTileEntity(pos);
        if (!(wte instanceof PortalTileEntity te)) {
            return;
        }
        te.facing = opposite;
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
        ItemStack drop = new ItemStack(Portal.personal_space_portal);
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
