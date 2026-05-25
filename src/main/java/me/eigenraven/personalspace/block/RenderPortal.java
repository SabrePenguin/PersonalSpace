package me.eigenraven.personalspace.block;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;

import net.minecraft.util.math.MathHelper;

public class RenderPortal extends TileEntitySpecialRenderer<PortalTileEntity> {

    private static final ResourceLocation TEXTURE_BOOK = new ResourceLocation(
            "textures/entity/enchanting_table_book.png");
    private final ModelBook bookModel = new ModelBook();

    @Override
    public void render(PortalTileEntity portal, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x + 0.5f, (float) y + 0.75f, (float) z + 0.5f);
        float time = ((float) portal.getWorld().getWorldInfo().getWorldTotalTime() + partialTicks) / 100.0F;
        GlStateManager.translate(0.0F, 0.1F + MathHelper.sin(time * 0.1F) * 0.01F, 0.0F);

        if (portal.hasWorld()) {
            IBlockState state = portal.getWorld().getBlockState(portal.getPos());
            if (state.getBlock() == Portal.personal_space_portal) {
                EnumFacing facing = state.getValue(BlockHorizontal.FACING);
                float angle = switch (facing) {
                    case NORTH -> 0;
                    case SOUTH -> 180;
                    case EAST -> 90;
                    case WEST -> 270;
                    default -> 0;
                };
                GlStateManager.rotate(-angle + 90, 0, 1, 0);
            }
        }
        GlStateManager.rotate(80.0F, 0.0F, 0.0F, 1.0F);
        this.bindTexture(TEXTURE_BOOK);
        float pageRightAngle = 0.3F;
        float pageLeftAngle = 0.9F;
        pageRightAngle = (pageRightAngle - (float) MathHelper.fastFloor(pageRightAngle)) * 1.6F - 0.3F;
        pageLeftAngle = (pageLeftAngle - (float) MathHelper.fastFloor(pageLeftAngle)) * 1.6F - 0.3F;
        pageRightAngle = MathHelper.clamp(pageRightAngle, 0.0F, 1.0F);
        pageLeftAngle = MathHelper.clamp(pageLeftAngle, 0.0F, 1.0F);

        float f6 = 0.75F + 0.1F * (float) Math.sin(time);
        GlStateManager.enableCull();
        this.bookModel.render(null, time, pageRightAngle, pageLeftAngle, f6, 0.0F, 0.0625F);
        GlStateManager.popMatrix();
    }
}
