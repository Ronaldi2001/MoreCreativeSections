package me.ronaldi2001.morecreativesections.gui.screens;

import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.config.AnimationMode;
import me.ronaldi2001.morecreativesections.gui.Cursor;
import me.ronaldi2001.morecreativesections.gui.widgets.ButtonList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

// A popup over the config screen where one tab's sections are arranged. A header can be held and dragged with the
// mouse. Holding Shift and pressing Up or Down moves the header pointed at or reached with Tab, and it can also be
// picked up with Enter. The narrator says where it went.
class SectionOrderScreen extends Screen {

    private static final int PADDING = 7;
    private static final int TITLE_HEIGHT = 28;
    private static final int FOOTER_HEIGHT = 26;
    private static final int HEIGHT = 18;
    private static final int ROW_WIDTH = SectionConfigScreen.HEADER_WIDTH;
    private static final int SCROLLBAR_GAP = 4;
    private static final int CONTENT_MARGIN = 3;
    // How far the mouse has to go from where it was pressed before it is dragging rather than clicking.
    private static final int DRAG_DISTANCE = 3;
    // How far the list scrolls each tick while a header is dragged to its edge or beyond.
    private static final int DRAG_SCROLL = 6;
    private static final int OUTLINE = 0xFFFFFFFF;
    private static final int CARRIED_OUTLINE = 0xFFFFFF55;

    private final Screen parent;
    private final List<CreativeSection> order;
    // As chosen on the screen behind, saved or not.
    private final AnimationMode animation;
    // Given the new order when Done is pressed. Closing any other way leaves things as they were.
    private final Consumer<List<ResourceLocation>> onDone;
    private final Map<CreativeSection, HeaderButton> headers = new HashMap<>();

    private OrderList orderList;
    // The header picked up with the keyboard, which plain Up and Down then move.
    private HeaderButton carried;
    // Whether the keyboard was used since the mouse last moved. Decides which of the two marks a header, so there is
    // never more than one marked.
    private boolean byKeyboard;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;

    SectionOrderScreen(Screen parent, Component tabName, List<CreativeSection> sections, AnimationMode animation,
                       Consumer<List<ResourceLocation>> onDone) {

        super(Component.translatable("config.morecreativesections.sort.title", tabName));
        this.parent = parent;
        this.order = new ArrayList<>(sections);
        this.animation = animation;
        this.onDone = onDone;
    }

    @Override
    protected void init() {

        // The screen behind is still drawn, so it has to follow changes to the size of the window.
        parent.resize(Minecraft.getInstance(), width, height);

        // Tall enough for the sections, as far as the window has room.
        panelHeight = Math.min(Math.min(262, height - 8),
                TITLE_HEIGHT + FOOTER_HEIGHT + order.size() * ButtonList.ROW_SPACING + 6);
        top = (height - panelHeight) / 2;
        final int listTop = top + TITLE_HEIGHT;
        final int listHeight = panelHeight - TITLE_HEIGHT - FOOTER_HEIGHT;

        final boolean scrolls = ButtonList.overflows(order.size(), listHeight);
        panelWidth = PADDING * 2 + ROW_WIDTH + (scrolls ? SCROLLBAR_GAP + ButtonList.GROOVE_WIDTH : 0);
        left = (width - panelWidth) / 2;

        final double scroll = orderList == null ? 0 : orderList.getScrollAmount();
        orderList = new OrderList(left + PADDING, listTop, listHeight,
                scrolls ? new ButtonList.Scrollbar(SCROLLBAR_GAP, 4, listHeight - 8) : null);
        headers.clear();
        carried = null;
        for (CreativeSection section : order) {
            final HeaderButton header = new HeaderButton(section);
            headers.put(section, header);
            orderList.add(header, 0);
        }
        addRenderableWidget(orderList);
        orderList.setScrollAmount(scroll);

        final int buttonY = top + panelHeight - FOOTER_HEIGHT + 3;
        addRenderableWidget(Button.builder(SectionConfigScreen.colored(CommonComponents.GUI_CANCEL, ChatFormatting.RED), button -> onClose())
                .bounds(width / 2 - 82, buttonY, 80, 20)
                .build());
        addRenderableWidget(Button.builder(SectionConfigScreen.colored(CommonComponents.GUI_DONE, ChatFormatting.GREEN), button -> {
                    onDone.accept(order.stream().map(CreativeSection::id).toList());
                    onClose();
                })
                .bounds(width / 2 + 2, buttonY, 80, 20)
                .build());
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

        if (orderList.isDraggingHeader()) {
            Cursor.setMoving();
        } else {
            Cursor.setPointing(SectionConfigScreen.isOverClickable(this, mouseX, mouseY));
        }
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {

        byKeyboard = false;
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

        if (hasShiftDown() && (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN)) {
            final HeaderButton target = target();
            if (target != null) {
                // Focus goes with it, so pressing again moves the same one, wherever the mouse is left.
                focus(target);
                step(target.section, keyCode == GLFW.GLFW_KEY_UP ? -1 : 1);
                orderList.reveal(target);
                return true;
            }
        }
        if (keyCode == GLFW.GLFW_KEY_TAB || keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
            byKeyboard = true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // The header Shift and an arrow key would move: the marked one, or failing that whichever has focus.
    private HeaderButton target() {

        final HeaderButton focused = getFocused() == orderList
                ? headers.values().stream().filter(HeaderButton::isFocused).findFirst().orElse(null)
                : null;
        if (byKeyboard && focused != null) {
            return focused;
        }
        return headers.values().stream().filter(HeaderButton::isHovered).findFirst().orElse(focused);
    }

    private void focus(HeaderButton header) {

        headers.values().forEach(other -> other.setFocused(false));
        setFocused(orderList);
        orderList.focus(header);
        byKeyboard = true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

        RenderSystem.enableBlend();
        graphics.fill(0, 0, width, height, 0xA0000000);
        graphics.blitSprite(RenderType::guiTextured, SectionConfigScreen.PANEL, left - 1, top - 1, panelWidth + 2, panelHeight + 2);
        SectionConfigScreen.drawTitle(graphics, font, title, left + PADDING + 1, top + 6);
        // Smaller, under the title.
        graphics.pose().pushPose();
        graphics.pose().translate(left + PADDING + 1, top + 18, 0);
        graphics.pose().scale(0.75F, 0.75F, 1.0F);
        graphics.drawString(font, Component.translatable("config.morecreativesections.sort.hint"), 0, 0,
                SectionConfigScreen.LABEL_COLOR, false);
        graphics.pose().popPose();
        graphics.blitSprite(RenderType::guiTextured, SectionConfigScreen.CONTENT, left + PADDING - CONTENT_MARGIN, top + TITLE_HEIGHT,
                panelWidth - (PADDING - CONTENT_MARGIN) * 2, panelHeight - TITLE_HEIGHT - FOOTER_HEIGHT);
    }

    @Override
    public void tick() {

        orderList.scrollWhileDragging();
    }

    @Override
    public void removed() {

        Cursor.setPointing(false);
    }

    @Override
    public void onClose() {

        Minecraft.getInstance().setScreen(parent);
    }

    private boolean canMove(CreativeSection section, int by) {

        final int target = order.indexOf(section) + by;
        return target >= 0 && target < order.size();
    }

    private void moveTo(CreativeSection section, int target) {

        if (target == order.indexOf(section)) {
            return;
        }
        order.remove(section);
        order.add(target, section);
        orderList.reorder(order.stream().map(headers::get).toList());
    }

    // Moves a section one step and tells the narrator where it ended up.
    private void step(CreativeSection section, int by) {

        if (!canMove(section, by)) {
            return;
        }
        moveTo(section, order.indexOf(section) + by);
        say(Component.translatable("config.morecreativesections.sort.moved",
                section.title(), order.indexOf(section) + 1, order.size()));
    }

    private void say(Component message) {

        Minecraft.getInstance().getNarrator().sayNow(message);
    }

    private class OrderList extends ButtonList {

        // The header held down with the mouse, and where it was pressed.
        private HeaderButton held;
        private double pressX;
        private double pressY;
        private double dragY;
        private boolean dragged;

        private OrderList(int x, int y, int height, Scrollbar scrollbar) {

            super(x, y, ROW_WIDTH, height, scrollbar);
        }

        private boolean isHeld(HeaderButton header) {

            return dragged && held == header;
        }

        // Whether a header is being dragged, as opposed to the vanilla meaning of the mouse being held on the list.
        boolean isDraggingHeader() {

            return dragged;
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {

            if (button != 0 || !(buttonAt(mouseX, mouseY) instanceof HeaderButton header)) {
                return super.mouseClicked(mouseX, mouseY, button);
            }
            carried = null;
            held = header;
            pressX = mouseX;
            pressY = mouseY;
            return true;
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double moveX, double moveY) {

            if (held == null) {
                return super.mouseDragged(mouseX, mouseY, button, moveX, moveY);
            }
            if (!dragged && (Math.abs(mouseX - pressX) > DRAG_DISTANCE || Math.abs(mouseY - pressY) > DRAG_DISTANCE)) {
                dragged = true;
            }
            if (dragged) {
                dragY = mouseY;
                dragTo(mouseY);
            }
            return true;
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {

            if (held == null || button != 0) {
                return super.mouseReleased(mouseX, mouseY, button);
            }
            if (dragged) {
                say(Component.translatable("config.morecreativesections.sort.moved",
                        held.section.title(), order.indexOf(held.section) + 1, order.size()));
            }
            held = null;
            dragged = false;
            return true;
        }

        // Moves the dragged header into the row the mouse is level with, shifting the others along.
        private void dragTo(double mouseY) {

            final int row = Mth.floor((mouseY - getRowTop(0) + 2) / ButtonList.ROW_SPACING);
            moveTo(held.section, Mth.clamp(row, 0, order.size() - 1));
        }

        private void scrollWhileDragging() {

            if (!dragged) {
                return;
            }
            if (dragY < getY() + HEIGHT / 2.0) {
                setScrollAmount(getScrollAmount() - DRAG_SCROLL);
            } else if (dragY > getBottom() - HEIGHT / 2.0) {
                setScrollAmount(getScrollAmount() + DRAG_SCROLL);
            } else {
                return;
            }
            dragTo(Mth.clamp(dragY, getY(), getBottom()));
        }
    }

    // One section's header, with its arrows beside it while it is pointed at or focused.
    private class HeaderButton extends AbstractButton {

        private final CreativeSection section;

        private HeaderButton(CreativeSection section) {

            super(0, 0, ROW_WIDTH, HEIGHT, section.title());
            this.section = section;
        }

        // Pressing Enter or Space picks the header up or puts it down. The mouse is handled by the list.
        @Override
        public void onPress() {

            carried = carried == this ? null : this;
            byKeyboard = true;
            say(Component.translatable(
                    "config.morecreativesections.sort." + (carried == this ? "picked_up" : "put_down"), section.title()));
        }

        // Once picked up, Up and Down move it without Shift.
        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

            if (carried == this && (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN)) {
                step(section, keyCode == GLFW.GLFW_KEY_UP ? -1 : 1);
                orderList.reveal(this);
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public void setFocused(boolean focused) {

            super.setFocused(focused);
            if (!focused && carried == this) {
                carried = null;
            }
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

            // While a header is dragged it alone is marked, wherever the mouse is. A click leaves nothing marked.
            final boolean dragging = orderList.isDraggingHeader();
            final boolean pointed = byKeyboard ? isFocused() : isHovered();
            final boolean marked = dragging ? orderList.isHeld(this) : pointed || carried == this;
            SectionConfigScreen.drawHeader(graphics, SectionOrderScreen.this.font, section, getX(), getY(), animation,
                    marked, this);
            if (marked) {
                RenderSystem.enableBlend();
                graphics.renderOutline(getX(), getY(), width, HEIGHT, carried == this ? CARRIED_OUTLINE : OUTLINE);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {

            output.add(NarratedElementType.TITLE, Component.translatable("config.morecreativesections.sort.position",
                    section.title(), order.indexOf(section) + 1, order.size()));
            output.add(NarratedElementType.USAGE, Component.translatable("config.morecreativesections.sort.usage"));
        }
    }
}
