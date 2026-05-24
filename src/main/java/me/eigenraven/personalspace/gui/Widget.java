package me.eigenraven.personalspace.gui;

import java.awt.Rectangle;
import java.util.ArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.SoundEvents;

import net.minecraftforge.fml.client.config.GuiUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.google.common.collect.Lists;

public class Widget {

    public Rectangle position = new Rectangle(0, 0, 1, 1);
    public boolean visible = true, enabled = true;
    public ArrayList<Widget> children = Lists.newArrayList();
    protected boolean dragged = false;

    public final void addChild(Widget w) {
        if (w != null) {
            children.add(w);
        }
    }

    public final void update() {
        this.updateImpl();
        for (Widget w : children) {
            w.update();
        }
    }

    protected void updateImpl() {}

    public final boolean testPoint(int x, int y) {
        return visible && x >= position.x && y >= position.y && x < position.getMaxX() && y < position.getMaxY();
    }

    public final void draw(int mouseX, int mouseY, float partialTicks) {
        GL11.glTranslatef(position.x, position.y, 0);
        if (visible) {
            drawImpl(mouseX, mouseY, partialTicks);
            for (Widget w : children) {
                w.draw(mouseX - position.x, mouseY - position.y, partialTicks);
            }
        }
        GL11.glTranslatef(-position.x, -position.y, 0);
    }

    protected void drawImpl(int mouseX, int mouseY, float partialTicks) {}

    public final void drawForeground(int mouseX, int mouseY, float partialTicks) {
        GL11.glTranslatef(position.x, position.y, 0);
        if (visible) {
            drawForegroundImpl(mouseX, mouseY, partialTicks);
            for (Widget w : children) {
                w.drawForeground(mouseX - position.x, mouseY - position.y, partialTicks);
            }
        }
        GL11.glTranslatef(-position.x, -position.y, 0);
    }

    protected void drawForegroundImpl(int mouseX, int mouseY, float partialTicks) {}

    public final boolean keyTyped(char character, int key) {
        if (!visible) return false;
        if (this.keyTypedImpl(character, key)) {
            return true;
        }
        for (Widget w : children) {
            if (w.keyTyped(character, key)) {
                return true;
            }
        }
        return false;
    }

    protected boolean keyTypedImpl(char character, int key) {
        return false;
    }

    public final boolean mouseClicked(int x, int y, int button) {
        if (!visible) return false;
        if (enabled && this.testPoint(x, y) && this.mouseClickedImpl(x, y, button)) {
            dragged = true;
            return true;
        } else if (enabled && !this.testPoint(x, y)) {
            mouseClickedOutsideImpl(x, y, button);
        }
        for (Widget w : children) {
            if (w.mouseClicked(x - position.x, y - position.y, button)) {
                return true;
            }
        }
        return false;
    }

    protected boolean mouseClickedImpl(int x, int y, int button) {
        return false;
    }

    protected void mouseClickedOutsideImpl(int x, int y, int button) {}

    public final boolean mouseMovedOrUp(int x, int y, int button) {
        if (!visible) return false;
        dragged = false;
        if (enabled && this.testPoint(x, y) && this.mouseMovedOrUpImpl(x, y, button)) {
            return true;
        }
        for (Widget w : children) {
            if (w.mouseMovedOrUp(x - position.x, y - position.y, button)) {
                return true;
            }
        }
        return false;
    }

    protected boolean mouseMovedOrUpImpl(int x, int y, int button) {
        return false;
    }

    public final boolean mouseClickMove(int x, int y, int lastBtn, long timeDragged) {
        if (!visible) return false;
        if (((enabled && this.testPoint(x, y)) || dragged) && this.mouseClickMoveImpl(x, y, lastBtn, timeDragged)) {
            return true;
        }
        for (Widget w : children) {
            if (w.mouseClickMove(x - position.x, y - position.y, lastBtn, timeDragged)) {
                return true;
            }
        }
        return false;
    }

    protected boolean mouseClickMoveImpl(int x, int y, int lastBtn, long timeDragged) {
        return false;
    }

    public final void clickSound() {
        Minecraft.getMinecraft().getSoundHandler()
                .playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    public final void drawTooltip(int x, int y, String message) {
        FontRenderer fontRendererObj = Minecraft.getMinecraft().fontRenderer;
        GlStateManager.pushMatrix();
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();

        final String[] msgLines = message.split("\n");
        int zLevel = 300;

        if (msgLines.length > 0) {
            int width = 0;
            int drawX;
            int drawY;

            for (drawX = 0; drawX < msgLines.length; ++drawX) {
                drawY = fontRendererObj.getStringWidth(msgLines[drawX]);

                if (drawY > width) {
                    width = drawY;
                }
            }

            drawX = x + 12;
            drawY = y - 12;
            int height = 8;

            if (msgLines.length > 1) {
                height += 2 + (msgLines.length - 1) * 10;
            }

            final int color1 = 0xf0100010;
            GuiUtils.drawGradientRect(zLevel, drawX - 3, drawY - 3, drawX + width + 3, drawY - 3, color1, color1);
            GuiUtils.drawGradientRect(zLevel, drawX - 3, drawY + height + 3,drawX + width + 3, drawY + height + 3, color1, color1);
            GuiUtils.drawGradientRect(zLevel, drawX - 3, drawY - 3, drawX + width + 3, drawY + height + 3, color1, color1);
            GuiUtils.drawGradientRect(zLevel, drawX - 4, drawY - 3, drawX - 3, drawY + height + 3, color1, color1);
            GuiUtils.drawGradientRect(
                zLevel,
                    drawX + width + 3,
                    drawY - 3,
                    drawX + width + 4,
                    drawY + height + 3,
                    color1,
                    color1);
            final int color2 = 0x505000ff;
            final int color3 = (color2 & 0xfefefe) >> 1 | color2 & 0xff000000;
            GuiUtils.drawGradientRect(zLevel, drawX - 3, drawY - 3 + 1, drawX - 3 + 1, drawY + height + 3 - 1, color2, color3);
            GuiUtils.drawGradientRect(
                    drawX + width + 2,
                    drawY - 3 + 1,
                    drawX + width + 3,
                    drawY + height + 3 - 1,
                    color2,
                    color3,
                    zLevel);
            GuiUtils.drawGradientRect(zLevel, drawX - 3, drawY - 3, drawX + width + 3, drawY - 3 + 1, color2, color2);
            GuiUtils.drawGradientRect(
                    zLevel,
                    drawX - 3,
                    drawY + height + 2,
                    drawX + width + 3,
                    drawY + height + 3,
                    color3,
                    color3);

            for (int i = 0; i < msgLines.length; ++i) {
                String var14 = msgLines[i];

                if (i == 0) {
                    var14 = '\u00a7' + Integer.toHexString(15) + var14;
                } else {
                    var14 = "\u00a77" + var14;
                }

                fontRendererObj.drawStringWithShadow(var14, drawX, drawY, -1);

                if (i == 0) {
                    drawY += 2;
                }

                drawY += 10;
            }
        }
        GL11.glPopAttrib();
    }
}
