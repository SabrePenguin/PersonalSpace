package me.eigenraven.personalspace.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public enum Icons {

    // 9-patch rectangles
    GUI_BG(0, 0, 24, 24),
    BUTTON_NORMAL(24, 0, 15, 15),
    BUTTON_HIGHLIGHT(40, 0, 15, 15),
    BUTTON_OFF(56, 0, 15, 15),
    BUTTON_PRESSED_NORMAL(72, 0, 15, 15),
    BUTTON_PRESSED_HIGHLIGHT(88, 0, 15, 15),
    // large icons (16x16)
    SLOT(0, 24, 17, 17),
    CHECKMARK(32, 16, 16, 16),
    CROSS(48, 16, 16, 16),
    LOCK(64, 16, 16, 16),
    PLUS(80, 16, 16, 16),
    MINUS(96, 16, 16, 16),
    // small icons (8x8)
    SMALL_CROSS(112, 16, 8, 8),
    SMALL_UP(120, 16, 8, 8),
    SMALL_DOWN(128, 16, 8, 8),
    SMALL_X(136, 16, 8, 8),
    // more large icons (16x16)
    STAR(32, 32, 16, 16),
    STAR_BG(48, 32, 16, 16),
    PENCIL(64, 32, 16, 16),
    MOON(80, 32, 16, 16),
    SUN(96, 32, 16, 16),
    SUN_MOON(112, 32, 16, 16),
    ALL(0, 0, 256, 256);

    public static final double TEXTURE_DIM = 256;
    public static final float TEXTURE_DIM_F = 256;
    public static final String TEXTURE_PATH = "personalspace:textures/widgets.png";
    public static final ResourceLocation TEXTURE_LOC = new ResourceLocation(TEXTURE_PATH);

    public final int x, y, w, h;
    public final double u0, v0, u1, v1;

    Icons(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        u0 = x / TEXTURE_DIM;
        v0 = y / TEXTURE_DIM;
        u1 = (x + w) / TEXTURE_DIM;
        v1 = (y + h) / TEXTURE_DIM;
    }

    public static void bindTexture() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(Icons.TEXTURE_LOC);
    }

    public void drawAt(int xOff, int yOff) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
            GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE,
            GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1, 1, 1, 1);
        Gui.drawModalRectWithCustomSizedTexture(xOff, yOff, x, y, w, h, TEXTURE_DIM_F, TEXTURE_DIM_F);
    }

    private static double B(double a, double b, double x) {
        return x * (b - a) + a;
    }

    public void draw9Patch(int xOff, int yOff, int w9, int h9) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
            GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE,
            GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1, 1, 1, 1);
        double w = w9, h = h9;
        double w3 = this.w / 3D;
        int iw3 = this.w / 3;
        double h3 = this.h / 3D;
        int ih3 = this.h / 3;

        int middleWidth = w9 - (2 * iw3);
        int middleHeight = h9 - (2 * ih3);
        // top
        Gui.drawModalRectWithCustomSizedTexture(xOff, yOff, x, y, iw3, ih3, TEXTURE_DIM_F, TEXTURE_DIM_F);
        Gui.drawModalRectWithCustomSizedTexture(xOff + iw3, yOff, x + iw3, y, middleWidth, ih3, TEXTURE_DIM_F, TEXTURE_DIM_F);
        Gui.drawModalRectWithCustomSizedTexture(xOff + w9 - iw3, yOff, x + w9 - iw3, y, iw3, ih3, TEXTURE_DIM_F, TEXTURE_DIM_F);
        // middle
        Gui.drawModalRectWithCustomSizedTexture(xOff, yOff + ih3, x, y, iw3, middleHeight, TEXTURE_DIM_F, TEXTURE_DIM_F);
        Gui.drawModalRectWithCustomSizedTexture(xOff + iw3, yOff + ih3, x + iw3, y + ih3, middleWidth, middleHeight, TEXTURE_DIM_F, TEXTURE_DIM_F);
        Gui.drawModalRectWithCustomSizedTexture(xOff + w9 - iw3, yOff + ih3, x + w9 - iw3, y + h9 - ih3, iw3, middleHeight, TEXTURE_DIM_F, TEXTURE_DIM_F);
        // bottom
        Gui.drawModalRectWithCustomSizedTexture(xOff, yOff + h9 - ih3, x, y + h9 - ih3, iw3, middleHeight, TEXTURE_DIM_F, TEXTURE_DIM_F);
        Gui.drawModalRectWithCustomSizedTexture(xOff + iw3, yOff + h9 - ih3, x + iw3, y + h9 - ih3, middleWidth, middleHeight, TEXTURE_DIM_F, TEXTURE_DIM_F);
        Gui.drawModalRectWithCustomSizedTexture(xOff + w9 - iw3, yOff + h9 - ih3, x + w9 - iw3, y + h9 - ih3, iw3, middleHeight, TEXTURE_DIM_F, TEXTURE_DIM_F);
    }

    private static final ItemStack dummyStack = new ItemStack(Blocks.FIRE);

    public static void drawItem(int xOff, int yOff, ItemStack is, String text, RenderItem itemRender) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        TextureManager tm = Minecraft.getMinecraft().getTextureManager();
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        RenderHelper.enableGUIStandardItemLighting();

        GL11.glTranslatef(1.0f, 1.0f, 0.0f);

        if (is != null && is.getItem() != null && is.getCount() > 0) {
            itemRender.renderItemAndEffectIntoGUI(is, xOff, yOff);
            itemRender.renderItemOverlayIntoGUI(fr, is, xOff, yOff, text);
        } else {
            itemRender.renderItemOverlayIntoGUI(fr, dummyStack, xOff, yOff, text);
        }

        RenderHelper.disableStandardItemLighting();

        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }
}
