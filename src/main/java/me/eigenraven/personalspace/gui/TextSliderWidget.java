package me.eigenraven.personalspace.gui;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.GuiDraw;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.widget.sizer.Area;
import com.cleanroommc.modularui.widgets.SliderWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

public class TextSliderWidget extends SliderWidget {
    private final String langKey;
    private int color = Color.WHITE.main;

    public TextSliderWidget(String langKey) {
        this.langKey = langKey;
    }

    public TextSliderWidget color(int color) {
        this.color = color;
        return this;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        super.draw(context, widgetTheme);
        int currentValue = (int) Math.round(getSliderValue());
        Area area = getArea();
        String displayText = IKey.lang(langKey).get() + currentValue;
        FontRenderer renderer = Minecraft.getMinecraft().fontRenderer;
        int width = renderer.getStringWidth(displayText);
        int height = renderer.FONT_HEIGHT;
        GuiDraw.drawText(displayText, (float) (area.getWidth() - width) / 2, (float) (area.getHeight() - height) / 2, 1, color, true);
    }
}
