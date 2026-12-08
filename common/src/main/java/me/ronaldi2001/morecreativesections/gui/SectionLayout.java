package me.ronaldi2001.morecreativesections.gui;

import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import me.ronaldi2001.morecreativesections.Constants;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.config.SectionConfig;
import me.ronaldi2001.morecreativesections.config.StickyMode;
import me.ronaldi2001.morecreativesections.data.LoadedSections;
import me.ronaldi2001.morecreativesections.data.SectionMatcher;
import me.ronaldi2001.morecreativesections.gui.widgets.FoldArrow;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

// Client side state of the creative item grid. Only the list shown on screen is rearranged, the creative tab itself is
// left untouched so search and other mods still see its normal contents.
public class SectionLayout {

    private static final int COLUMNS = 9;
    private static final int ROW_HEIGHT = 18;
    private static final int ROW_X = 8;
    private static final int ROW_Y = 17;
    private static final int ROW_WIDTH = 162;
    private static final int SLOT_SIZE = 18;
    // The grey vanilla uses for the labels in its inventory screens.
    private static final int MISC_COLOR = 0x404040;
    // The small vanilla button at the right end of a header, which carries its arrow.
    private static final int BUTTON_WIDTH = 12;
    private static final int BUTTON_HEIGHT = 11;
    private static final int BUTTON_INSET = 2;
    // How much smaller the arrow is drawn than vanilla draws it, to fit the smaller button.
    private static final float ARROW_SCALE = 0.75F;
    private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation BUTTON_HIGHLIGHTED = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
    // How soon, and how near, a second press has to follow the first to count as a double click.
    private static final long DOUBLE_CLICK_MILLIS = 300;
    private static final double DOUBLE_CLICK_DISTANCE = 4;

    // The "Misc" section above the items of a tab that belong to no section. Its header is exactly one row in size,
    // like every other, so it is never stretched.
    private static final ResourceLocation MISC = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "misc");
    private static final ResourceLocation MISC_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "textures/gui/creative_sections/empty.png");

    // Maps a row of the item list to the section header covering it.
    private static final Map<Integer, Header> HEADER_ROWS = new HashMap<>();
    // Which rows of the item list each section covers, for keeping a header at the top while it is scrolled through.
    private static final List<Span> SPANS = new ArrayList<>();
    // Maps a row of the item list to the texture drawn behind it, for sections which bring their own.
    private static final Map<Integer, Background> BACKGROUND_ROWS = new HashMap<>();
    // How far over each header's arrow is, which outlasts the grid being laid out again.
    private static final Map<Id, FoldArrow> ARROWS = new HashMap<>();
    private static int firstVisibleRow = 0;
    // The tab which was last laid out, and its items from before anything was moved or folded away.
    private static CreativeModeTab shownTab;
    private static List<ItemStack> unarranged = List.of();
    // The last press on a header, for telling whether the next one makes it a double click.
    private static Press lastPress;
    // Which section each item of the tab shown belongs to. Folding a header only changes what is on screen, so this
    // is kept while the tab is open, and let go of with it.
    private static Kept cache;

    // Forgets the headers, for when the grid shows something which has no sections.
    public static void clear() {

        HEADER_ROWS.clear();
        BACKGROUND_ROWS.clear();
        SPANS.clear();
    }

    // Lets go of what is kept for the tab which was shown, for when the screen is closed.
    public static void release() {

        clear();
        cache = null;
        unarranged = List.of();
        shownTab = null;
        lastPress = null;
    }

    // Which section each item belongs to is kept from the last time while the tab, its items and the sections shown are
    // the same ones. Folding a header does not change any of those.
    public static void apply(CreativeModeTab tab, List<ItemStack> items) {

        clear();
        shownTab = tab;
        unarranged = List.copyOf(items);
        final ResourceLocation tabId = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
        // The list may already have been laid out, so the blanks left around headers are dropped.
        final List<ItemStack> stacks = items.stream().filter(stack -> !stack.isEmpty()).toList();
        final List<ItemStack> result = new ArrayList<>();

        // Items are handed out going by the order the sections have in their files, so an item two sections ask for
        // stays in the same one however the player sorts them.
        final List<CreativeSection> shown = LoadedSections.forTab(tabId).stream().filter(SectionConfig::isShown).toList();
        // The creative inventory is only open in a world, so there is always a level.
        final ClientLevel level = Objects.requireNonNull(Minecraft.getInstance().level);
        final HolderLookup.Provider registries = level.registryAccess();
        final Kept kept = cache;
        final boolean reused = kept != null && kept.tab().equals(tabId) && kept.registries() == registries
                && sameElements(kept.shown(), shown) && sameElements(kept.stacks(), stacks);
        final SectionMatcher.Match match = reused ? kept.match() : SectionMatcher.take(shown, stacks, registries);
        if (!reused) {
            cache = new Kept(tabId, stacks, shown, registries, match);
        }
        final Map<CreativeSection, List<ItemStack>> filled = match.filled();
        final List<ItemStack> leftover = match.leftover();

        for (CreativeSection section : SectionConfig.getOrder(tabId).sort(List.copyOf(filled.keySet()))) {
            final Id id = new Id(tabId, section.id());
            final Header header = new Header(id, section.header(), section.title(), section.textColor(),
                    section.titleBackground(), true, section.animatesOnHover(), section.isFoldable(), section.isSticky());
            final int headerRow = result.size() / COLUMNS;
            addHeader(result, header);
            if (header.isCollapsed()) {
                continue;
            }
            final int firstRow = result.size() / COLUMNS;
            result.addAll(filled.get(section));
            while (result.size() % COLUMNS != 0) {
                result.add(ItemStack.EMPTY);
            }
            for (int row = firstRow; row < result.size() / COLUMNS; row++) {
                final Background background = backgroundOf(section, row - firstRow);
                if (background != null) {
                    BACKGROUND_ROWS.put(row, background);
                }
            }
            SPANS.add(new Span(headerRow, result.size() / COLUMNS, header));
        }

        if (HEADER_ROWS.isEmpty()) {
            return;
        }

        if (!leftover.isEmpty()) {
            final Id id = new Id(tabId, MISC);
            final Header header = new Header(id, MISC_TEXTURE,
                    Component.translatable("section." + Constants.MOD_ID + ".misc"), MISC_COLOR, 0, false, false, true, true);
            final int headerRow = result.size() / COLUMNS;
            addHeader(result, header);
            if (!header.isCollapsed()) {
                result.addAll(leftover);
                SPANS.add(new Span(headerRow, Mth.positiveCeilDiv(result.size(), COLUMNS), header));
            }
        }
        items.clear();
        items.addAll(result);
    }

    // Whether two lists hold the very same objects, which is how stacks and sections are told apart here.
    private static boolean sameElements(List<?> first, List<?> second) {

        if (first.size() != second.size()) {
            return false;
        }
        for (int i = 0; i < first.size(); i++) {
            if (first.get(i) != second.get(i)) {
                return false;
            }
        }
        return true;
    }

    // Deals with the mouse being pressed on the grid. A press on a header folds its items away or brings them back, and
    // a double click does the same to every header of the tab. The items are then laid out again, and the answer is how
    // far down to scroll so the header stays where it was. Empty if the press was not for a header.
    public static OptionalDouble press(List<ItemStack> items, int left, int top, double mouseX, double mouseY) {

        final long now = Util.getMillis();
        // By the second press of a double click the header may have moved, so only the mouse has to have stayed put.
        final boolean second = lastPress != null && !HEADER_ROWS.isEmpty() && lastPress.tab() == shownTab
                && now - lastPress.time() <= DOUBLE_CLICK_MILLIS
                && Math.abs(mouseX - lastPress.x()) <= DOUBLE_CLICK_DISTANCE
                && Math.abs(mouseY - lastPress.y()) <= DOUBLE_CLICK_DISTANCE;

        final Id id;
        final int screenRow;
        if (second) {
            // Every header goes the way the first press sent the one under it.
            id = lastPress.id();
            screenRow = lastPress.screenRow();
            final boolean collapsed = id.isCollapsed();
            HEADER_ROWS.values().stream().filter(Header::foldable).forEach(header -> header.id().setCollapsed(collapsed));
            lastPress = null;
        } else {
            screenRow = headerRowAt(left, top, mouseX, mouseY);
            if (screenRow < 0) {
                lastPress = null;
                return OptionalDouble.empty();
            }
            id = headerAt(screenRow).id();
            id.setCollapsed(!id.isCollapsed());
            lastPress = new Press(shownTab, id, screenRow, mouseX, mouseY, now);
        }
        // Written once the player moves on, not on every press.
        SectionConfig.markDirty();

        items.clear();
        items.addAll(unarranged);
        apply(shownTab, items);

        final int hidden = Math.max(0, Mth.positiveCeilDiv(items.size(), COLUMNS) - SectionRows.visible());
        if (hidden == 0) {
            return OptionalDouble.of(0);
        }
        final int row = HEADER_ROWS.entrySet().stream()
                .filter(entry -> entry.getValue().id().equals(id))
                .mapToInt(Map.Entry::getKey)
                .findFirst()
                .orElse(0);
        return OptionalDouble.of(Mth.clamp(row - screenRow, 0, hidden) / (double) hidden);
    }

    public static void setFirstVisibleRow(int row) {

        firstVisibleRow = row;
    }

    public static boolean isHeaderSlot(int slot) {

        final int row = slot / COLUMNS;
        // The row under a header which is stuck to the top has its slots disabled too.
        return HEADER_ROWS.containsKey(firstVisibleRow + row) || row == 0 && pinned() != null;
    }

    public static void render(GuiGraphics graphics, Font font, int left, int top, int mouseX, int mouseY) {

        // Headers can be pressed.
        final int pointedRow = headerRowAt(left, top, mouseX, mouseY);
        Cursor.setPointing(pointedRow >= 0);

        for (int row = 0; row < SectionRows.visible(); row++) {
            final Background background = BACKGROUND_ROWS.get(firstVisibleRow + row);
            if (background != null) {
                // Drawn after the tab's background and before the items. Where it is see through, the tab's slots show.
                RenderSystem.enableBlend();
                for (int x = 0; x < ROW_WIDTH; x += background.width()) {
                    final int tileX = left + ROW_X + x;
                    final int tileY = top + ROW_Y + row * ROW_HEIGHT;
                    // A slot is pointed at on its own, and a row texture anywhere along the row.
                    SectionTextures.draw(graphics, background.texture(), tileX, tileY, background.width(), ROW_HEIGHT,
                            SectionConfig.getAnimation(), background.animateOnHover(),
                            isInside(mouseX, mouseY, tileX, tileY, background.width()),
                            new Tile(background.section(), background.row(), x));
                }
                RenderSystem.disableBlend();
            }
            final Header header = headerAt(row);
            if (header != null) {
                final int x = left + ROW_X;
                final int y = top + ROW_Y + row * ROW_HEIGHT;
                SectionTextures.draw(graphics, header.texture(), x, y, ROW_WIDTH, ROW_HEIGHT, SectionConfig.getAnimation(),
                        header.animateOnHover(), isInside(mouseX, mouseY, x, y, ROW_WIDTH), header);
                graphics.fill(x + 3, y + 3, x + 7 + font.width(header.title()), y + 15, header.background());
                graphics.drawString(font, header.title(), x + 5, y + 5, header.textColor(), header.shadow());
                if (header.foldable()) {
                    final boolean pointed = row == pointedRow;
                    final int buttonX = x + ROW_WIDTH - BUTTON_WIDTH - BUTTON_INSET;
                    final int buttonY = y + (ROW_HEIGHT - BUTTON_HEIGHT) / 2;
                    RenderSystem.enableBlend();
                    graphics.blitSprite(RenderType::guiTextured, pointed ? BUTTON_HIGHLIGHTED : BUTTON, buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
                    ARROWS.computeIfAbsent(header.id(), unused -> new FoldArrow()).draw(graphics,
                            buttonX + BUTTON_WIDTH / 2.0F, buttonY + BUTTON_HEIGHT / 2.0F, !header.isCollapsed(), pointed,
                            ARROW_SCALE);
                }
            }
        }
    }

    // The header shown in a row on screen. The first row shows the header of the section which is being scrolled through
    // when that is to stay at the top.
    private static Header headerAt(int screenRow) {

        if (screenRow == 0) {
            final Header pinned = pinned();
            if (pinned != null) {
                return pinned;
            }
        }
        return HEADER_ROWS.get(firstVisibleRow + screenRow);
    }

    // The header which is to stay at the top: that of the section which started above the first row on screen and has
    // items in it. Null if the player switched this off, the section did not want it, or no section is in that state.
    private static Header pinned() {

        final StickyMode mode = SectionConfig.getSticky();
        if (firstVisibleRow <= 0 || mode == StickyMode.OFF) {
            return null;
        }
        for (Span span : SPANS) {
            if (span.headerRow() >= firstVisibleRow) {
                break;
            }
            if (firstVisibleRow < span.endRow()) {
                return mode.isSticky(span.header().sticky()) ? span.header() : null;
            }
        }
        return null;
    }

    // Which of the rows on screen has a header under the mouse which can be pressed, or -1 if none does.
    private static int headerRowAt(int left, int top, double mouseX, double mouseY) {

        final double x = mouseX - left - ROW_X;
        final double y = mouseY - top - ROW_Y;
        if (x < 0 || x >= ROW_WIDTH || y < 0 || y >= SectionRows.visible() * ROW_HEIGHT) {
            return -1;
        }
        final int row = (int) (y / ROW_HEIGHT);
        final Header header = headerAt(row);
        return header != null && header.foldable() ? row : -1;
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width) {

        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + ROW_HEIGHT;
    }

    // What goes behind one of the section's rows, or null to leave the tab's own slots.
    private static Background backgroundOf(CreativeSection section, int row) {

        if (section.slotTexture() != null) {
            return new Background(section.slotTexture(), SLOT_SIZE, section.id(), row, section.animatesBackgroundOnHover());
        }
        return section.rowTexture() != null
                ? new Background(section.rowTexture(), ROW_WIDTH, section.id(), row, section.animatesBackgroundOnHover())
                : null;
    }

    // Reserves a row of empty slots and places the section header over it.
    private static void addHeader(List<ItemStack> items, Header header) {

        HEADER_ROWS.put(items.size() / COLUMNS, header);
        for (int column = 0; column < COLUMNS; column++) {
            items.add(ItemStack.EMPTY);
        }
    }

    // A texture repeated along a row, each copy this wide, behind this row of this section.
    private record Background(ResourceLocation texture, int width, ResourceLocation section, int row,
                              boolean animateOnHover) {
    }

    // One copy of a background, which keeps its own place in its animation.
    private record Tile(ResourceLocation section, int row, int x) {
    }

    private record Header(Id id, ResourceLocation texture, Component title, int textColor, int background,
                          boolean shadow, boolean animateOnHover, boolean foldable, boolean sticky) {

        // A header which cannot be folded is never folded, whatever the config says.
        private boolean isCollapsed() {

            return foldable && id.isCollapsed();
        }
    }

    // What was worked out for a tab, and what it was worked out from.
    private record Kept(ResourceLocation tab, List<ItemStack> stacks, List<CreativeSection> shown,
                        HolderLookup.Provider registries, SectionMatcher.Match match) {
    }

    // The rows from a section's header up to, not including, the first row after its items.
    private record Span(int headerRow, int endRow, Header header) {
    }

    // A section of a tab, as far as folding it away goes.
    private record Id(ResourceLocation tab, ResourceLocation section) {

        private boolean isCollapsed() {

            return SectionConfig.isCollapsed(tab, section);
        }

        private void setCollapsed(boolean collapsed) {

            SectionConfig.setCollapsed(tab, section, collapsed);
        }
    }

    private record Press(CreativeModeTab tab, Id id, int screenRow, double x, double y, long time) {
    }
}
