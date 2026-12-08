package me.ronaldi2001.morecreativesections.gui.widgets;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

// A scrolling column of buttons, one to a row, using the vanilla list with the creative inventory's scrollbar. The list's own
// background and separators are left out, as it sits inside a panel.
public class ButtonList extends ContainerObjectSelectionList<ButtonList.Row> {

    public static final int ROW_SPACING = 20;
    private static final int END_PADDING = 2;
    // The scrollbar of the creative inventory: a groove cut from its background texture, holding its scroller.
    // Not named SCROLLBAR_WIDTH, as the vanilla list has an inherited constant of that name which would take its place.
    public static final int GROOVE_WIDTH = 14;
    private static final int SCROLLER_WIDTH = 12;
    private static final int SCROLLER_HEIGHT = 15;
    private static final int GROOVE_U = 174;
    private static final int GROOVE_V = 17;
    private static final int GROOVE_HEIGHT = 112;
    private static final int GROOVE_END = 8;
    private static final ResourceLocation GROOVE_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/creative_inventory/tab_items.png");
    private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller");
    private static final ResourceLocation SCROLLER_DISABLED =
            ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller_disabled");

    private final Scrollbar scrollbar;
    private boolean draggingScroller;

    // The scrollbar is null when there is no room made for one.
    public ButtonList(int x, int y, int rowsWidth, int height, Scrollbar scrollbar) {

        super(Minecraft.getInstance(), scrollbar == null ? rowsWidth : rowsWidth + scrollbar.gap() + GROOVE_WIDTH,
                height, y, ROW_SPACING);
        this.scrollbar = scrollbar;
        setX(x);
    }

    // Whether a list of this height needs to scroll to show this many rows.
    public static boolean overflows(int rows, int height) {

        return rows * ROW_SPACING + END_PADDING > height - 4;
    }

    // The rows start 4 down and are 2 shorter than their spacing, so the end of the list needs 2 more to match.
    @Override
    protected int getMaxPosition() {

        return super.getMaxPosition() + END_PADDING;
    }

    public void add(AbstractButton button, int indent) {

        addEntry(new Row(button, indent));
    }

    private int grooveLeft() {

        return getRight() - GROOVE_WIDTH;
    }

    private int grooveTop() {

        return getY() + scrollbar.top();
    }

    // Whether the mouse is over one of the buttons in view, or a scrollbar which has something to scroll.
    public boolean isOverClickable(double mouseX, double mouseY) {

        return isMouseOver(mouseX, mouseY) && isOverScroller(mouseX, mouseY) || buttonAt(mouseX, mouseY) != null;
    }

    private boolean isOverScroller(double mouseX, double mouseY) {

        return scrollbar != null && getMaxScroll() > 0
                && mouseX >= grooveLeft() && mouseX < grooveLeft() + GROOVE_WIDTH
                && mouseY >= grooveTop() && mouseY < grooveTop() + scrollbar.height();
    }

    // The button in view under the mouse, or null.
    public AbstractButton buttonAt(double mouseX, double mouseY) {

        if (!isMouseOver(mouseX, mouseY)) {
            return null;
        }
        final Row row = getEntryAtPosition(mouseX, mouseY);
        return row != null && row.button.isMouseOver(mouseX, mouseY) ? row.button : null;
    }

    // Puts the rows in the order of these buttons. The rows themselves are kept, so focus stays with them.
    public void reorder(List<? extends AbstractButton> order) {

        final double scroll = getScrollAmount();
        final List<Row> rows = new ArrayList<>(children());
        clearEntries();
        order.forEach(button -> rows.stream()
                .filter(row -> row.button == button)
                .findFirst()
                .ifPresent(this::addEntry));
        setScrollAmount(scroll);
    }

    // Gives this button the focus within the list.
    public void focus(AbstractButton button) {

        children().stream()
                .filter(row -> row.button == button)
                .findFirst()
                .ifPresent(row -> {
                    setFocused(row);
                    row.setFocused(button);
                });
    }

    // Scrolls far enough for this button to be seen.
    public void reveal(AbstractButton button) {

        children().stream()
                .filter(row -> row.button == button)
                .findFirst()
                .ifPresent(this::ensureVisible);
    }

    // The list's own scrollbar is replaced by the one drawn in renderDecorations.
    @Override
    protected boolean scrollbarVisible() {

        return false;
    }

    @Override
    protected void renderDecorations(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {

        if (scrollbar == null) {
            return;
        }
        final int x = grooveLeft();
        final int y = grooveTop();
        final int length = scrollbar.height();
        final int end = Math.min(GROOVE_END, length / 2);

        // Both ends are copied as they are, and the middle is repeated to reach the length needed.
        graphics.blit(RenderType::guiTextured, GROOVE_TEXTURE, x, y, GROOVE_U, GROOVE_V, GROOVE_WIDTH, end, 256, 256);
        for (int done = end; done < length - end; ) {
            final int piece = Math.min(GROOVE_HEIGHT - GROOVE_END * 2, length - end - done);
            graphics.blit(RenderType::guiTextured, GROOVE_TEXTURE, x, y + done, GROOVE_U, GROOVE_V + GROOVE_END, GROOVE_WIDTH, piece, 256, 256);
            done += piece;
        }
        graphics.blit(RenderType::guiTextured, GROOVE_TEXTURE, x, y + length - end, GROOVE_U, GROOVE_V + GROOVE_HEIGHT - end, GROOVE_WIDTH, end, 256, 256);

        final boolean scrolls = getMaxScroll() > 0;
        final int offset = scrolls ? (int) (scrollerTravel() * getScrollAmount() / getMaxScroll()) : 0;
        graphics.blitSprite(RenderType::guiTextured, scrolls ? SCROLLER : SCROLLER_DISABLED, x + 1, y + 1 + offset, SCROLLER_WIDTH, SCROLLER_HEIGHT);
    }

    private int scrollerTravel() {

        return Math.max(1, scrollbar.height() - 2 - SCROLLER_HEIGHT);
    }

    // Moves the scroller's middle to the mouse, as in the creative inventory.
    private void dragScroller(double mouseY) {

        final double position = (mouseY - grooveTop() - 1 - SCROLLER_HEIGHT / 2.0) / scrollerTravel();
        setScrollAmount(position * getMaxScroll());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {

        draggingScroller = button == 0 && isOverScroller(mouseX, mouseY);
        if (draggingScroller) {
            dragScroller(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {

        if (draggingScroller) {
            dragScroller(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public int getRowWidth() {

        return width;
    }

    @Override
    public int getRowLeft() {

        return getX();
    }

    @Override
    protected int getScrollbarPosition() {

        return scrollbar == null ? getRight() : grooveLeft();
    }

    @Override
    protected void renderListBackground(@NotNull GuiGraphics graphics) {
    }

    @Override
    protected void renderListSeparators(@NotNull GuiGraphics graphics) {
    }

    // Where a list's scrollbar goes: how far right of the rows, how far below the list's top, and how tall.
    public record Scrollbar(int gap, int top, int height) {
    }

    public static class Row extends ContainerObjectSelectionList.Entry<Row> {

        private final AbstractButton button;
        private final int indent;

        private Row(AbstractButton button, int indent) {

            this.button = button;
            this.indent = indent;
        }

        @Override
        public void render(@NotNull GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX,
													 int mouseY, boolean hovering, float partialTick) {

            button.setPosition(left + indent, top);
            button.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public @NotNull List<? extends GuiEventListener> children() {

            return List.of(button);
        }

        @Override
        public @NotNull List<? extends NarratableEntry> narratables() {

            return List.of(button);
        }
    }
}
