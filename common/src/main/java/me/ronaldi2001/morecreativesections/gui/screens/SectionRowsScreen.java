package me.ronaldi2001.morecreativesections.gui.screens;

import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import me.ronaldi2001.morecreativesections.config.SectionConfig;
import me.ronaldi2001.morecreativesections.gui.Cursor;
import me.ronaldi2001.morecreativesections.gui.SectionRows;
import net.minecraft.util.Mth;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

// A popup over the config screen for how many rows the creative inventory has. The rows added are copies of one row of
// pixels of the window's picture, and which one can be moved a pixel at a time, so a resource pack with a different
// picture can have the added rows line up. Two views of the picture are stacked, both as wide as the window and as tall
// as each other. The first shows the picture as it is, following the row which is copied, which is marked. The second is
// zoomed, and shows the first and last rows of slots of the grid with the copied row between them, which is where a
// mismatch would show. The controls are beside them, and what is said about it is under them, as a tooltip would open
// over the views.
class SectionRowsScreen extends Screen {

    private static final int PADDING = 7;
    // What is said under the views, as one piece of text across the window, with each line centred.
    private static final String HINT = "config.morecreativesections.rows.hint";
    private static final int TITLE_HEIGHT = 18;
    private static final int FOOTER_HEIGHT = 26;
    // How wide both views are, in pixels of the screen. Whole numbers of picture pixels at every zoom.
    private static final int VIEW_WIDTH = 192;
    // The line above each view, saying what it is: its text and the space it takes.
    private static final int TITLE_LINE = 11;
    private static final int DISABLED_COLOR = 0xB0C6C6C6;
    private static final int DISABLED_TEXT_COLOR = 0xFF808080;
    private static final int GAP = 8;
    // The room the views have around them for the inset they sit on.
    private static final int INSET = 3;
    private static final int CONTROLS_WIDTH = 96;
    private static final int LABEL_HEIGHT = 12;
    // Holding Shift moves the copied row this many pixels at a time.
    private static final int BIG_STEP = 5;
    // The views show this picture, as the creative inventory does for most of its tabs. Resource packs replace it.
    private static final ResourceLocation PICTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/creative_inventory/tab_items.png");
    private static final int COPIED_ROW_COLOR = 0x60FF3030;
    // The zoomed view is three rows tall: the first row of slots of the grid, the row which is copied, and the last row
    // of slots. Where those rows are in the picture, so it can be seen how the copied row sits between them.
    private static final int GRID_TOP = 17;
    private static final int GRID_BOTTOM = GRID_TOP + SectionRows.ROW_HEIGHT * SectionRows.VANILLA;
    private static final int VIEW_ROWS = 3;
    private static final int VIEW_PIXELS = SectionRows.ROW_HEIGHT * VIEW_ROWS;

    private final Screen parent;
    private final BiConsumer<Integer, Integer> onDone;
    private int rows;
    private int copy;

    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    // How much the zoomed view is magnified, which is also how many times taller than its picture pixels both views are.
    private int zoom;
    private int viewHeight;
    private int buttonHeight;
    private boolean showHint;
    private int viewX;
    private int firstViewY;
    private int secondViewY;
    private Button reset;
    private int hintY;
    private final List<FormattedCharSequence> hintLines = new ArrayList<>();
    private int copyLabelX;
    private int copyLabelY;
    private Button back;
    private Button forward;

    // Given the rows and the copied row when Done is pressed. Closing any other way leaves things as they were.
    SectionRowsScreen(Screen parent, int rows, int copy, BiConsumer<Integer, Integer> onDone) {

        super(Component.translatable("config.morecreativesections.rows.title"));
        this.parent = parent;
        this.rows = rows;
        this.copy = copy;
        this.onDone = onDone;
    }

    @Override
    protected void init() {

        // The screen behind is still drawn, so it has to follow changes to the size of the window.
        parent.resize(Minecraft.getInstance(), width, height);

        // What is tried in turn: the zoom, the height of the buttons, and whether the text is under the views. The last
        // is the smallest, and is used if nothing fits.
        panelWidth = PADDING * 2 + VIEW_WIDTH + GAP + CONTROLS_WIDTH;
        hintLines.clear();
        hintLines.addAll(font.split(Component.translatable(HINT), panelWidth - PADDING * 2));
        final int hintHeight = hintLines.size() * font.lineHeight;
        final int[][] options = {{2, 16, 1}, {2, 14, 1}, {1, 16, 1}, {1, 14, 1}, {1, 14, 0}};
        int[] chosen = options[options.length - 1];
        for (int[] option : options) {
            if (panelHeightOf(option, hintHeight) <= height - 8) {
                chosen = option;
                break;
            }
        }
        zoom = chosen[0];
        buttonHeight = chosen[1];
        showHint = chosen[2] == 1;
        viewHeight = VIEW_PIXELS * zoom;
        panelHeight = panelHeightOf(chosen, hintHeight);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;

        viewX = left + PADDING;
        firstViewY = top + TITLE_HEIGHT + TITLE_LINE + INSET;
        secondViewY = firstViewY + viewHeight + INSET * 2 + 2 + TITLE_LINE;
        hintY = secondViewY + viewHeight + INSET + 4;

        // The controls beside the two views, from the top.
        final int controlsX = viewX + VIEW_WIDTH + GAP;
        int y = firstViewY;
        addRenderableWidget(new RowsSlider(controlsX, y, CONTROLS_WIDTH));
        y += buttonHeight + 6;

        // The copied row's number, and the two buttons which move it, side by side under it.
        copyLabelX = controlsX + CONTROLS_WIDTH / 2;
        copyLabelY = y + (LABEL_HEIGHT - font.lineHeight) / 2;
        y += LABEL_HEIGHT;
        final int stepWidth = (CONTROLS_WIDTH - 4) / 2;
        back = addRenderableWidget(Button.builder(Component.literal("-"), button -> moveCopy(-1))
                .bounds(controlsX, y, stepWidth, buttonHeight)
                .build());
        forward = addRenderableWidget(Button.builder(Component.literal("+"), button -> moveCopy(1))
                .bounds(controlsX + CONTROLS_WIDTH - stepWidth, y, stepWidth, buttonHeight)
                .build());
        y += buttonHeight + 4;
        reset = addRenderableWidget(Button.builder(Component.translatable("config.morecreativesections.rows.reset"), button -> {
                    copy = SectionConfig.DEFAULT_ROW_COPY;
                    updateButtons();
                })
                .bounds(controlsX, y, CONTROLS_WIDTH, buttonHeight)
                .build());
        updateButtons();

        final int buttonY = top + panelHeight - FOOTER_HEIGHT + 3;
        addRenderableWidget(Button.builder(SectionConfigScreen.colored(CommonComponents.GUI_CANCEL, ChatFormatting.RED), button -> onClose())
                .bounds(width / 2 - 82, buttonY, 80, 20)
                .build());
        addRenderableWidget(Button.builder(SectionConfigScreen.colored(CommonComponents.GUI_DONE, ChatFormatting.GREEN), button -> {
                    onDone.accept(rows, copy);
                    onClose();
                })
                .bounds(width / 2 + 2, buttonY, 80, 20)
                .build());
    }

    // How tall the window comes to with the zoom, button height and hint (1 for shown) of an option.
    private static int panelHeightOf(int[] option, int hintHeight) {

        final int views = VIEW_PIXELS * option[0] * 2 + TITLE_LINE * 2 + INSET * 4 + 2;
        final int controls = option[1] * 3 + LABEL_HEIGHT + 10;
        return TITLE_HEIGHT + FOOTER_HEIGHT + Math.max(views, controls) + (option[2] == 1 ? hintHeight + 8 : 4);
    }

    private void moveCopy(int direction) {

        final int step = hasShiftDown() ? BIG_STEP : 1;
        copy = Mth.clamp(copy + direction * step, SectionConfig.MIN_ROW_COPY, SectionConfig.MAX_ROW_COPY);
        updateButtons();
    }

    // The copied row only matters while there are rows added, so everything about it is off at vanilla's 5.
    private boolean isEnabled() {

        return rows > SectionConfig.MIN_ROWS;
    }

    private void updateButtons() {

        back.active = isEnabled() && copy > SectionConfig.MIN_ROW_COPY;
        forward.active = isEnabled() && copy < SectionConfig.MAX_ROW_COPY;
        reset.active = isEnabled();
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

        // The screen behind is given no mouse, so nothing on it lights up.
        parent.render(graphics, -1, -1, partialTick);
        graphics.flush();

        // Raised above the item icons of the screen behind, while staying below the height tooltips are drawn at.
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 250);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();

        Cursor.setPointing(SectionConfigScreen.isOverClickable(this, mouseX, mouseY));
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

        RenderSystem.enableBlend();
        graphics.fill(0, 0, width, height, 0xA0000000);
        graphics.blitSprite(RenderType::guiTextured, SectionConfigScreen.PANEL, left - 1, top - 1, panelWidth + 2, panelHeight + 2);
        SectionConfigScreen.drawTitle(graphics, font, title, left + PADDING + 1, top + 6);

        final int textColor = isEnabled() ? SectionConfigScreen.LABEL_COLOR : DISABLED_TEXT_COLOR;
        graphics.drawString(font, Component.translatable("config.morecreativesections.rows.to_copy"), viewX,
                firstViewY - INSET - TITLE_LINE + 2, textColor, false);
        graphics.drawString(font, Component.translatable("config.morecreativesections.rows.extended"), viewX,
                secondViewY - INSET - TITLE_LINE + 2, textColor, false);

        // The picture as it is, as much of it is tall enough, kept around the row which is copied, and that row marked.
        graphics.blitSprite(RenderType::guiTextured, SectionConfigScreen.CONTENT, viewX - INSET, firstViewY - INSET, VIEW_WIDTH + INSET * 2,
                viewHeight + INSET * 2);
        final int start = Mth.clamp(copy + SectionRows.ROW_HEIGHT / 2 - viewHeight / 2, 0,
                Math.max(0, SectionRows.PICTURE_HEIGHT - viewHeight));
        graphics.blit(RenderType::guiTextured, PICTURE, viewX, firstViewY, 0, start, VIEW_WIDTH, Math.min(viewHeight, SectionRows.PICTURE_HEIGHT), 256, 256);
        graphics.fill(viewX, firstViewY + copy - start, viewX + VIEW_WIDTH, firstViewY + copy - start + SectionRows.ROW_HEIGHT,
                COPIED_ROW_COLOR);

        // The top of the grid and its bottom stay as they are, with the row which is copied between them, so how well it
        // would fit there shows as the row is moved.
        graphics.blitSprite(RenderType::guiTextured, SectionConfigScreen.CONTENT, viewX - INSET, secondViewY - INSET, VIEW_WIDTH + INSET * 2,
                viewHeight + INSET * 2);
        final int rowHeight = SectionRows.ROW_HEIGHT;
        drawPart(graphics, 0, GRID_TOP);
        drawPart(graphics, rowHeight, copy);
        drawPart(graphics, rowHeight * 2, GRID_BOTTOM - rowHeight);
        graphics.fill(viewX, secondViewY + rowHeight * zoom, viewX + VIEW_WIDTH, secondViewY + rowHeight * zoom * 2,
                COPIED_ROW_COLOR);

        // Washed out while there is nothing to copy.
        if (!isEnabled()) {
            graphics.fill(viewX, firstViewY, viewX + VIEW_WIDTH, firstViewY + viewHeight, DISABLED_COLOR);
            graphics.fill(viewX, secondViewY, viewX + VIEW_WIDTH, secondViewY + viewHeight, DISABLED_COLOR);
        }

        if (showHint) {
            for (int line = 0; line < hintLines.size(); line++) {
                final FormattedCharSequence text = hintLines.get(line);
                graphics.drawString(font, text, left + (panelWidth - font.width(text)) / 2, hintY + line * font.lineHeight,
                        SectionConfigScreen.LABEL_COLOR, false);
            }
        }
        graphics.drawCenteredString(font, Component.translatable("config.morecreativesections.rows.copy", copy),
                copyLabelX, copyLabelY, isEnabled() ? 0xFFFFFF : DISABLED_TEXT_COLOR);
    }

    // Draws a row of the zoomed view, this far down it, from this row of pixels of the picture. Each is cut off at a
    // whole pixel of the screen, so none of it spills over onto the next.
    private void drawPart(GuiGraphics graphics, int y, int from) {

        final int partTop = secondViewY + y * zoom;
        graphics.enableScissor(viewX, partTop, viewX + VIEW_WIDTH, partTop + SectionRows.ROW_HEIGHT * zoom);
        graphics.pose().pushPose();
        graphics.pose().translate(viewX, partTop, 0);
        graphics.pose().scale(zoom, zoom, 1.0F);
        graphics.blit(RenderType::guiTextured, PICTURE, 0, 0, 0, from, VIEW_WIDTH / zoom, SectionRows.ROW_HEIGHT, 256, 256);
        graphics.pose().popPose();
        graphics.disableScissor();
    }

    @Override
    public void onClose() {

        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void removed() {

        Cursor.setPointing(false);
    }

    // How many rows the creative inventory shows, from vanilla's 5 up.
    private class RowsSlider extends AbstractSliderButton {

        private RowsSlider(int x, int y, int width) {

            super(x, y, width, buttonHeight, CommonComponents.EMPTY,
                    (rows - SectionConfig.MIN_ROWS) / (double) (SectionConfig.MAX_ROWS - SectionConfig.MIN_ROWS));
            updateMessage();
        }

        @Override
        protected void updateMessage() {

            setMessage(Component.translatable("config.morecreativesections.rows", rows));
        }

        @Override
        protected void applyValue() {

            rows = SectionConfig.MIN_ROWS + (int) Math.round(value * (SectionConfig.MAX_ROWS - SectionConfig.MIN_ROWS));
            updateButtons();
        }
    }
}
