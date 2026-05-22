package me.eigenraven.personalspace.block;

import java.util.List;

import mcp.MethodsReturnNonnullByDefault;
import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class PortalItem extends ItemBlock {

    public PortalItem(Block block) {
        super(block);
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip, ITooltipFlag flagIn) {
        if (stack.getTagCompound() != null) {
            int[] target = stack.getTagCompound().getIntArray("target");
            if (target.length >= 4) {
                tooltip.add(String.format("DIM%d: %d, %d, %d", target[0], target[1], target[2], target[3]));
            }
        }
        super.addInformation(stack, worldIn, tooltip, flagIn);
    }

    @Override
    public boolean hasEffect(ItemStack itemStack) {
        return itemStack.getTagCompound() != null && itemStack.getTagCompound().hasKey("target");
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        BlockPos.MutableBlockPos otherPosition = new BlockPos.MutableBlockPos();
        for (int xc = pos.getX() - 2; xc <= pos.getX() + 2; xc++) {
            for (int yc = pos.getY() - 2; yc <= pos.getY() + 2; yc++) {
                for (int zc = pos.getZ() - 2; zc <= pos.getZ() + 2; zc++) {
                    otherPosition.setPos(xc, yc, zc);
                    if (world.isBlockLoaded(otherPosition)) {
                        if (world.getBlockState(otherPosition).getBlock() == Portal.personal_space_portal) {
                            if (!world.isRemote) {
                                player.sendMessage(new TextComponentTranslation("chat.personalWorld.proximity"));
                            }
                            return EnumActionResult.FAIL;
                        }
                    }
                }
            }
        }
        return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }

    /**
     * Prevents despawning of portals on the ground
     */
    @Override
    public int getEntityLifespan(ItemStack itemStack, World world) {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    /**
     * Override the portal item entity to be indestructible by fire, lava, cactus, explosion etc. damage
     */
    @Override
    public Entity createEntity(World world, Entity location, ItemStack itemstack) {
        return new PortalEntityItem(world, location, itemstack);
    }
}
