package me.ronaldi2001.morecreativesections.gui;

import net.minecraft.client.renderer.RenderType;
import me.ronaldi2001.morecreativesections.Constants;
import me.ronaldi2001.morecreativesections.config.SectionConfig;
import me.ronaldi2001.morecreativesections.platform.Services;
import net.minecraft.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

// How many rows of items the creative inventory shows, which is more than vanilla's 5 when asked for. It is worked out
// once each time the inventory is opened, as the slots are made then, and is fewer than asked for if the window has no
// room for them.
public final class SectionRows {

    public static final int VANILLA = 5;
    public static final int COLUMNS = 9;
    public static final int ROW_HEIGHT = 18;
    // The height of vanilla's window, and what the two rows of tabs above and below it take, with a little to spare.
    private static final int WINDOW_HEIGHT = 136;
    private static final int TABS_AND_MARGIN = 2 * 28 + 4;

    // The slots the container behind the grid is made with.
    public static final int MAX_SLOTS = SectionConfig.MAX_ROWS * COLUMNS;

    // The height of vanilla's background picture.
    public static final int PICTURE_HEIGHT = WINDOW_HEIGHT;

    private static int rows = VANILLA;
    private static int copy = SectionConfig.DEFAULT_ROW_COPY;

    private SectionRows() {
    }

    // Called as the creative inventory is opened.
    public static void update() {

        rows = rowsFor(Minecraft.getInstance().getWindow().getGuiScaledHeight());
        copy = SectionConfig.getRowCopy();
    }

    // How many rows are shown in a screen of this height, in what the screen is scaled to.
    public static int rowsFor(int screenHeight) {

        // What the loader wants above the tabs is room the window does not get back, as the screen is moved down by half
        // of it to keep the tabs and buttons together in the middle.
        final int margin = Services.PLATFORM.getCreativeScreenTopMargin();
        final int room = screenHeight - WINDOW_HEIGHT - TABS_AND_MARGIN - margin;
        final int fits = VANILLA + Math.max(0, room / ROW_HEIGHT);
        final int shown = Mth.clamp(Math.min(SectionConfig.getRows(), fits), VANILLA, SectionConfig.MAX_ROWS);
        Constants.LOG.debug("Creative rows: asked for {}, {} fit in a screen {} tall with {} above the tabs, showing {}",
                SectionConfig.getRows(), fits, screenHeight, margin, shown);
        return shown;
    }

    // The row of pixels of the background picture which the rows added are copies of.
    public static int copy() {

        return copy;
    }

    // Draws a creative inventory background with rows added. The picture is cut along this row of pixels and what is
    // under the cut moves down, with copies of the row between. With no rows added it is the picture as it is.
    public static void drawBackground(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width,
                                      int extraRows, int copyRow) {

        if (extraRows <= 0) {
            graphics.blit(RenderType::guiTextured, texture, x, y, 0, 0, width, PICTURE_HEIGHT, 256, 256);
            return;
        }
        graphics.blit(RenderType::guiTextured, texture, x, y, 0, 0, width, copyRow, 256, 256);
        for (int row = 0; row < extraRows; row++) {
            graphics.blit(RenderType::guiTextured, texture, x, y + copyRow + row * ROW_HEIGHT, 0, copyRow, width, ROW_HEIGHT, 256, 256);
        }
        graphics.blit(RenderType::guiTextured, texture, x, y + copyRow + extraRows * ROW_HEIGHT, 0, copyRow, width, PICTURE_HEIGHT - copyRow, 256, 256);
    }

    // The rows of items shown at once.
    public static int visible() {

        return rows;
    }

    // The rows added to vanilla's 5, which is what the window and everything under the grid moves down by.
    public static int extra() {

        return rows - VANILLA;
    }

    // How much taller the window is.
    public static int extraHeight() {

        return extra() * ROW_HEIGHT;
    }

    // The slots of the item grid.
    public static int slots() {

        return rows * COLUMNS;
    }
}
