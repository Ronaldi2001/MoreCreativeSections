package me.ronaldi2001.morecreativesections.gui.screens;

import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import me.ronaldi2001.morecreativesections.Constants;
import me.ronaldi2001.morecreativesections.api.CreativeGroup;
import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.config.AnimationMode;
import me.ronaldi2001.morecreativesections.config.SectionConfig;
import me.ronaldi2001.morecreativesections.config.SortMode;
import me.ronaldi2001.morecreativesections.config.StickyMode;
import me.ronaldi2001.morecreativesections.config.TabOrder;
import me.ronaldi2001.morecreativesections.data.LoadedSections;
import me.ronaldi2001.morecreativesections.gui.Cursor;
import me.ronaldi2001.morecreativesections.gui.ModeText;
import me.ronaldi2001.morecreativesections.gui.SectionTextures;
import me.ronaldi2001.morecreativesections.gui.widgets.ButtonList;
import me.ronaldi2001.morecreativesections.gui.widgets.FoldArrow;
import me.ronaldi2001.morecreativesections.gui.widgets.ToggleSwitch;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// The config screen shared by every loader, drawn like a vanilla inventory window. Creative tabs are listed on the
// left, vanilla's and those of each group under a button which folds them away and the rest below, and the selected tab's
// sections are on the right, each shown with its own section header.
public class SectionConfigScreen extends Screen {

    private static final int PADDING = 7;
    // Less is left on the right, so the switches sit about as far from the edge as from their headers.
    private static final int RIGHT_PADDING = 6;
    // How far the area behind the sections reaches past them on either side.
    private static final int CONTENT_MARGIN = 3;
    private static final int TITLE_HEIGHT = 18;
    private static final int FOOTER_HEIGHT = 26;
    private static final int ROW_HEIGHT = 18;
    private static final int ROW_SPACING = ButtonList.ROW_SPACING;
    static final int HEADER_WIDTH = 162;
    // The room beside a section's header for its switch.
    private static final int STATE_WIDTH = ToggleSwitch.WIDTH;
    private static final int STATE_X = HEADER_WIDTH + 2;
    private static final int ROW_WIDTH = STATE_X + STATE_WIDTH;
    // The space around the scrollbar, and what it adds to the width of the window.
    private static final int SCROLLBAR_GAP = 4;
    private static final int SCROLLBAR_SPACE = SCROLLBAR_GAP + ButtonList.GROOVE_WIDTH;
    private static final int COLUMN_GAP = 6;
    private static final int SIDEBAR_WIDTH = 124;
    static final int LABEL_COLOR = 0x404040;
    private static final int INDENT = 4;
    // The widest the animation button gets, the sticky headers button beside it, and what Cancel and Save take from the
    // bottom of the window.
    private static final int ANIMATION_WIDTH = 124;
    private static final int STICKY_WIDTH = 92;
    private static final int FOOTER_BUTTON_WIDTH = 50;
    private static final int FOOTER_BUTTONS_WIDTH = FOOTER_BUTTON_WIDTH * 2 + 4;
    // The button for the rows of the creative inventory, in the title row.
    private static final int ROWS_WIDTH = 90;
    private static final int ROWS_HEIGHT = 14;

    // The row above the sections: the sort button, the edit button while there is a custom order, and the tab's own
    // switch at the end.
    private static final int TAB_SWITCH_WIDTH = 26;
    private static final int EDIT_WIDTH = 36;
    private static final int BUTTON_GAP = 4;

    // The list on the left uses vanilla's own button textures.
    private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation BUTTON_HIGHLIGHTED = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
    private static final ResourceLocation BUTTON_PRESSED = ResourceLocation.withDefaultNamespace("widget/button_disabled");

    // The middle of a fold button's arrow, from the left of the button.
    private static final int ARROW_CENTER_X = 9;

    // The artwork of this screen, found in textures/gui/sprites/config so resource packs can replace it.
    static final ResourceLocation PANEL = sprite("panel");
    // The inset area the sections are edited on.
    static final ResourceLocation CONTENT = sprite("content");
    private static final ResourceLocation TITLE_PLATE = sprite("title_plate");
    private static final ResourceLocation TAB_LIST = sprite("tab_list");
    private static final ResourceLocation SECTION_DISABLED = sprite("section_disabled");

    // What vanilla's group goes by, as no file makes it.
    private static final ResourceLocation VANILLA_GROUP = ResourceLocation.withDefaultNamespace("vanilla");

    // The groups whose tabs are folded away in the list on the left. Remembered until the game is closed.
    private static final Set<ResourceLocation> CLOSED_GROUPS = new HashSet<>();

    private final Screen parent;
    // Kept here as the buttons they are on are made again each time one is pressed.
    private final Map<ResourceLocation, FoldArrow> arrows = new HashMap<>();
    private final Map<ResourceLocation, List<CreativeSection>> tabs;

    // Changes are held here until Save is pressed, so moving between tabs keeps them and Cancel can drop them.
    private final Map<ResourceLocation, Boolean> tabStates = new HashMap<>();
    private final Map<CreativeSection, Boolean> sectionStates = new HashMap<>();
    private final Map<ResourceLocation, TabOrder> tabOrders = new HashMap<>();

    private AnimationMode animation;
    private StickyMode sticky;
    private int rows;
    private int rowCopy;
    private ResourceLocation selected;
    private ButtonList tabList;
    private ButtonList sectionList;
    private int sectionTop;
    private int sectionHeight;
    private boolean sectionsScroll;

    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int sidebarWidth;
    private int contentLeft;
    private int listTop;

    public SectionConfigScreen(Screen parent) {

        super(Component.translatable("config." + Constants.MOD_ID + ".title"));
        this.parent = parent;
        this.animation = SectionConfig.getAnimation();
        this.sticky = SectionConfig.getSticky();
        this.rows = SectionConfig.getRows();
        this.rowCopy = SectionConfig.getRowCopy();
        this.tabs = LoadedSections.all().stream()
                .collect(Collectors.groupingBy(CreativeSection::tab, LinkedHashMap::new, Collectors.toList()));
        this.tabs.forEach((tab, sections) -> {
            tabStates.put(tab, SectionConfig.isTabEnabled(tab));
            tabOrders.put(tab, SectionConfig.getOrder(tab));
            sections.forEach(section -> sectionStates.put(section, SectionConfig.isSectionEnabled(section)));
        });
        this.selected = tabs.keySet().stream().findFirst().orElse(null);
    }

    @Override
    protected void init() {

        panelHeight = Math.min(262, height - 8);
        top = (height - panelHeight) / 2;
        listTop = top + TITLE_HEIGHT;
        final int listBottom = top + panelHeight - FOOTER_HEIGHT;
        final int tabHeight = listBottom - listTop - 2;
        final int sectionTop = listTop + ROW_SPACING + 2;
        final int sectionHeight = listBottom - sectionTop;

        // Groups take their tabs first, then vanilla's group takes what is left of vanilla's. The rest stay on their own.
        final List<ResourceLocation> loose = new ArrayList<>(tabs.keySet());
        final List<Fold> folds = new ArrayList<>();
        for (CreativeGroup group : LoadedSections.groups()) {
            final List<ResourceLocation> taken = group.tabs().stream().distinct().filter(loose::contains).toList();
            loose.removeAll(taken);
            // A group with nothing to show, perhaps as its mods are missing, is left out.
            if (!taken.isEmpty()) {
                folds.add(new Fold(group.id(), group.title(), taken));
            }
        }
        final List<ResourceLocation> vanilla = loose.stream()
                .filter(tab -> tab.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE))
                .toList();
        loose.removeAll(vanilla);
        if (!vanilla.isEmpty()) {
            folds.addFirst(new Fold(VANILLA_GROUP, text("group.minecraft"), vanilla));
        }
        final int openRows = folds.stream().mapToInt(fold -> 1 + fold.tabs().size()).sum() + loose.size();

        // The window grows to make room for a scrollbar. Sections count if any tab needs one, and the tabs are counted
        // with every group unfolded, so the window stays put while moving between tabs and folding them away. A
        // scrollbar with nothing to scroll is shown greyed out.
        final boolean tabsScroll = ButtonList.overflows(openRows, tabHeight);
        final boolean sectionsScroll = tabs.values().stream().anyMatch(sections -> ButtonList.overflows(sections.size(), sectionHeight));
        final int tabBar = tabsScroll ? SCROLLBAR_SPACE : 0;
        final int sectionBar = sectionsScroll ? SCROLLBAR_SPACE : 0;
        final int fixedWidth = PADDING + RIGHT_PADDING + tabBar + COLUMN_GAP + ROW_WIDTH + sectionBar;

        sidebarWidth = Mth.clamp(width - 4 - fixedWidth, 80, SIDEBAR_WIDTH);
        panelWidth = fixedWidth + sidebarWidth;
        left = (width - panelWidth) / 2;
        contentLeft = left + PADDING + sidebarWidth + tabBar + COLUMN_GAP;

        // The widgets are rebuilt when anything is opened or the window resized, so the scroll positions carry over.
        final double tabScroll = tabList == null ? 0 : tabList.getScrollAmount();
        final double sectionScroll = sectionList == null ? 0 : sectionList.getScrollAmount();

        // The tab list sits inside its inset, with the scrollbar beside it.
        final int tabWidth = sidebarWidth - 2;
        tabList = new ButtonList(left + PADDING + 1, listTop + 1, tabWidth, tabHeight,
                tabsScroll ? new ButtonList.Scrollbar(SCROLLBAR_GAP + 1, -1, tabHeight + 2) : null);
        for (Fold fold : folds) {
            tabList.add(new FoldButton(fold, tabWidth), 0);
            if (!CLOSED_GROUPS.contains(fold.id())) {
                fold.tabs().forEach(tab -> tabList.add(new TabButton(tab, tabWidth - INDENT), INDENT));
            }
        }
        loose.forEach(tab -> tabList.add(new TabButton(tab, tabWidth), 0));
        addRenderableWidget(tabList);
        tabList.setScrollAmount(tabScroll);

        if (selected != null) {
            addRenderableWidget(new TabSwitch(selected, contentLeft + ROW_WIDTH - TAB_SWITCH_WIDTH, listTop));
            addSortButtons(selected);
            this.sectionTop = sectionTop;
            this.sectionHeight = sectionHeight;
            this.sectionsScroll = sectionsScroll;
            addSectionList(sectionScroll);
        }

        // The rows of the creative inventory are set on a screen of their own, which previews them.
        addRenderableWidget(Button.builder(Component.translatable("config." + Constants.MOD_ID + ".rows", rows), button ->
                        Minecraft.getInstance().setScreen(new SectionRowsScreen(this, rows, rowCopy, (newRows, newCopy) -> {
                            rows = newRows;
                            rowCopy = newCopy;
                        })))
                .bounds(left + panelWidth - RIGHT_PADDING - ROWS_WIDTH, top + 2, ROWS_WIDTH, ROWS_HEIGHT)
                .tooltip(Tooltip.create(text("rows.button")))
                .build());

        final int buttonY = top + panelHeight - FOOTER_HEIGHT + 3;
        final int animationWidth = Math.min(ANIMATION_WIDTH,
                panelWidth - PADDING - RIGHT_PADDING - FOOTER_BUTTONS_WIDTH - STICKY_WIDTH - BUTTON_GAP * 3);
        addRenderableWidget(Button.builder(ModeText.label(animation), button -> {
                    animation = animation.next();
                    button.setMessage(ModeText.label(animation));
                    button.setTooltip(ModeText.tooltip(animation));
                })
                .bounds(left + PADDING, buttonY, animationWidth, 20)
                .tooltip(ModeText.tooltip(animation))
                .build());
        addRenderableWidget(Button.builder(ModeText.label(sticky), button -> {
                    sticky = sticky.next();
                    button.setMessage(ModeText.label(sticky));
                    button.setTooltip(ModeText.tooltip(sticky));
                })
                .bounds(left + PADDING + animationWidth + BUTTON_GAP, buttonY, STICKY_WIDTH, 20)
                .tooltip(ModeText.tooltip(sticky))
                .build());
        addRenderableWidget(Button.builder(colored(CommonComponents.GUI_CANCEL, ChatFormatting.RED), button -> onClose())
                .bounds(left + panelWidth - RIGHT_PADDING - FOOTER_BUTTONS_WIDTH, buttonY, FOOTER_BUTTON_WIDTH, 20)
                .build());
        addRenderableWidget(Button.builder(colored(text("save"), ChatFormatting.GREEN), button -> save())
                .bounds(left + panelWidth - RIGHT_PADDING - FOOTER_BUTTON_WIDTH, buttonY, FOOTER_BUTTON_WIDTH, 20)
                .build());
    }

    // The button which cycles through the ways of sorting a tab, and while it is on a custom order, the one which
    // opens the arranging popup. A custom order starts out the same as the default one.
    private void addSectionList(double scroll) {

        sectionList = new ButtonList(contentLeft, sectionTop, ROW_WIDTH, sectionHeight,
                sectionsScroll ? new ButtonList.Scrollbar(SCROLLBAR_GAP, 4, sectionHeight - 4) : null);
        tabOrders.get(selected).sort(tabs.get(selected)).forEach(section -> sectionList.add(new SectionRow(section), 0));
        addRenderableWidget(sectionList);
        sectionList.setScrollAmount(scroll);
    }

    private void addSortButtons(ResourceLocation tab) {

        final SortMode mode = tabOrders.get(tab).mode();
        final int room = ROW_WIDTH - TAB_SWITCH_WIDTH - BUTTON_GAP;
        // The sort button always leaves room for the edit button, so it does not change size when clicked.
        final int sortWidth = room - EDIT_WIDTH - BUTTON_GAP;
        final Button edit = Button.builder(text("sort.edit"), button -> arrange(tab))
                .bounds(contentLeft + sortWidth + BUTTON_GAP, listTop, EDIT_WIDTH, ROW_HEIGHT)
                .build();
        edit.active = mode == SortMode.CUSTOM;
        // The button is changed where it is and only the list under it is rebuilt, so its tooltip stays up.
        addRenderableWidget(Button.builder(ModeText.label(mode), button -> {
                    final SortMode next = tabOrders.get(tab).mode().next();
                    tabOrders.put(tab, tabOrders.get(tab).withMode(next));
                    button.setMessage(ModeText.label(next));
                    button.setTooltip(ModeText.tooltip(next));
                    edit.active = next == SortMode.CUSTOM;
                    final double scroll = sectionList.getScrollAmount();
                    removeWidget(sectionList);
                    addSectionList(scroll);
                })
                .bounds(contentLeft, listTop, sortWidth, ROW_HEIGHT)
                .tooltip(ModeText.tooltip(mode))
                .build());
        addRenderableWidget(edit);
    }

    private void arrange(ResourceLocation tab) {

        Minecraft.getInstance().setScreen(new SectionOrderScreen(this, tabName(tab), tabOrders.get(tab).sort(tabs.get(tab)), animation,
                custom -> tabOrders.put(tab, new TabOrder(SortMode.CUSTOM, custom))));
    }

    static Component colored(Component message, ChatFormatting color) {

        return message.copy().withStyle(color);
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        graphics.blitSprite(RenderType::guiTextured, PANEL, left - 1, top - 1, panelWidth + 2, panelHeight + 2);
        drawTitle(graphics, font, title, left + PADDING + 1, top + 6);

        final int listBottom = top + panelHeight - FOOTER_HEIGHT;
        graphics.blitSprite(RenderType::guiTextured, TAB_LIST, left + PADDING, listTop, sidebarWidth, listBottom - listTop);

        if (sectionList != null) {
            graphics.blitSprite(RenderType::guiTextured, CONTENT, contentLeft - CONTENT_MARGIN, sectionList.getY(),
                    sectionList.getWidth() + CONTENT_MARGIN * 2, listBottom - sectionList.getY());
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

        super.render(graphics, mouseX, mouseY, partialTick);
        // Also drawn behind the popup, which then looks after the cursor itself.
        if (Minecraft.getInstance().screen == this) {
            Cursor.setPointing(isOverClickable(this, mouseX, mouseY));
        }
    }

    @Override
    public void removed() {

        Cursor.setPointing(false);
    }

    // Whether pressing the mouse here would press something.
    static boolean isOverClickable(Screen screen, double mouseX, double mouseY) {

        return screen.children().stream().anyMatch(child -> child instanceof ButtonList list
                ? list.isOverClickable(mouseX, mouseY)
                : child instanceof AbstractButton button && button.isMouseOver(mouseX, mouseY));
    }

    // Whether to light a button up. Vanilla keeps one lit after it is clicked, which left two lit as the mouse moved on,
    // so focus only counts while the keyboard is in use and the mouse is not on anything else.
    private boolean isMarked(AbstractButton button, int mouseX, int mouseY) {

        return button.isHovered() || button.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()
                && !isOverClickable(this, mouseX, mouseY);
    }

    // Cancel and Escape both come here. Unsaved changes are only dropped once the player agrees.
    @Override
    public void onClose() {

        if (!hasUnsavedChanges()) {
            Minecraft.getInstance().setScreen(parent);
            return;
        }
        Minecraft.getInstance().setScreen(new ConfirmScreen(
                discard -> Minecraft.getInstance().setScreen(discard ? parent : this),
                text("unsaved.title"),
                text("unsaved.message"),
                text("unsaved.discard"),
                text("unsaved.keep")));
    }

    private void save() {

        tabStates.forEach(SectionConfig::setTabEnabled);
        sectionStates.forEach(SectionConfig::setSectionEnabled);
        tabOrders.forEach(SectionConfig::setOrder);
        SectionConfig.setAnimation(animation);
        SectionConfig.setSticky(sticky);
        SectionConfig.setRows(rows);
        SectionConfig.setRowCopy(rowCopy);
        SectionConfig.save();
        Minecraft.getInstance().setScreen(parent);
    }

    private boolean hasUnsavedChanges() {

        return animation != SectionConfig.getAnimation()
                || sticky != SectionConfig.getSticky()
                || rows != SectionConfig.getRows()
                || rowCopy != SectionConfig.getRowCopy()
                || tabStates.entrySet().stream().anyMatch(entry -> entry.getValue() != SectionConfig.isTabEnabled(entry.getKey()))
                || sectionStates.entrySet().stream().anyMatch(entry -> entry.getValue() != SectionConfig.isSectionEnabled(entry.getKey()))
                || tabOrders.entrySet().stream().anyMatch(entry -> !entry.getValue().equals(SectionConfig.getOrder(entry.getKey())));
    }

    private static Component text(String key) {

        return Component.translatable("config." + Constants.MOD_ID + "." + key);
    }

    // The button above a group's tabs. Pressing it folds them away or brings them back.
    private class FoldButton extends AbstractButton {

        private final ResourceLocation group;
        private final Component name;

        private FoldButton(Fold fold, int width) {

            super(0, 0, width, ROW_HEIGHT + 1, CommonComponents.EMPTY);
            this.group = fold.id();
            this.name = fold.title();
            setMessage(CommonComponents.optionStatus(name, !CLOSED_GROUPS.contains(group)));
        }

        @Override
        public void onPress() {

            if (!CLOSED_GROUPS.remove(group)) {
                CLOSED_GROUPS.add(group);
            }
            rebuildWidgets();
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

            drawButton(graphics, isMarked(this, mouseX, mouseY) ? BUTTON_HIGHLIGHTED : BUTTON, this);

            // Down to unfold the tabs, up to fold them away.
            arrows.computeIfAbsent(group, unused -> new FoldArrow()).draw(graphics, getX() + ARROW_CENTER_X,
                    getY() + height / 2.0F, !CLOSED_GROUPS.contains(group), isMarked(this, mouseX, mouseY));
            renderScrollingString(graphics, font, name, getX() + 17, getY(), getX() + width - 4, getY() + height, 0xFFFFFF);
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {

            defaultButtonNarrationText(output);
        }
    }

    private record Fold(ResourceLocation id, Component title, List<ResourceLocation> tabs) {
    }

    // One creative tab in the list on the left. Pressing it shows that tab's sections.
    private class TabButton extends AbstractButton {

        private final ResourceLocation tab;
        private final ItemStack icon;

        private TabButton(ResourceLocation tab, int width) {

            super(0, 0, width, ROW_HEIGHT + 1, tabName(tab));
            this.tab = tab;
            final CreativeModeTab found = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(tab);
            this.icon = found != null ? found.getIconItem() : ItemStack.EMPTY;
        }

        @Override
        public void onPress() {

            if (!tab.equals(selected)) {
                selected = tab;
                // A newly picked tab starts at the top.
                sectionList = null;
                rebuildWidgets();
            }
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

            // The selected tab uses the greyed button, so it looks held down.
            final ResourceLocation texture = tab.equals(selected) ? BUTTON_PRESSED
                    : isMarked(this, mouseX, mouseY) ? BUTTON_HIGHLIGHTED : BUTTON;
            drawButton(graphics, texture, this);
            graphics.renderItem(icon, getX() + 2, getY() + 1);

            final int textLeft = getX() + 21;
            if (font.width(getMessage()) <= width - 23) {
                graphics.drawString(font, getMessage(), textLeft, getY() + 6, 0xFFFFFF);
            } else {
                // Too long for the list, so it slides back and forth.
                renderScrollingString(graphics, font, getMessage(), textLeft, getY(), getX() + width - 2, getY() + height, 0xFFFFFF);
            }
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {

            defaultButtonNarrationText(output);
        }
    }

    // Turns every section of the selected tab on or off at once.
    private class TabSwitch extends AbstractButton {

        private final ResourceLocation tab;
        private final Component label = text("show_tab");
        private final ToggleSwitch toggle = new ToggleSwitch();

        private TabSwitch(ResourceLocation tab, int x, int y) {

            super(x, y, TAB_SWITCH_WIDTH, ROW_HEIGHT, CommonComponents.EMPTY);
            this.tab = tab;
            // There is no room to write what it does beside it.
            setTooltip(Tooltip.create(label));
            updateMessage();
        }

        @Override
        public void onPress() {

            tabStates.put(tab, !tabStates.get(tab));
            updateMessage();
        }

        private void updateMessage() {

            setMessage(CommonComponents.optionStatus(label, tabStates.get(tab)));
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

            drawButton(graphics, isMarked(this, mouseX, mouseY) ? BUTTON_HIGHLIGHTED : BUTTON, this);
            toggle.draw(graphics, getX() + (width - ToggleSwitch.WIDTH) / 2, getY() + (height - ToggleSwitch.HEIGHT) / 2,
                    tabStates.get(tab));
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {

            defaultButtonNarrationText(output);
        }
    }

    // One section, previewed with its header the way it appears in the creative inventory.
    private class SectionRow extends AbstractButton {

        private final CreativeSection section;
        private final ToggleSwitch toggle = new ToggleSwitch();

        private SectionRow(CreativeSection section) {

            super(0, 0, ROW_WIDTH, ROW_HEIGHT, CommonComponents.EMPTY);
            this.section = section;
            updateMessage();
        }

        @Override
        public void onPress() {

            sectionStates.put(section, !sectionStates.get(section));
            updateMessage();
        }

        private void updateMessage() {

            setMessage(CommonComponents.optionStatus(section.title(), sectionStates.get(section)));
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

            final int x = getX();
            final int y = getY();
            final boolean on = sectionStates.get(section);

            final boolean marked = isMarked(this, mouseX, mouseY);
            drawHeader(graphics, font, section, x, y, animation, marked, this);

            // Greyed out when it will not be shown, either by itself or because its whole tab is off.
            if (!on || !tabStates.get(section.tab())) {
                RenderSystem.enableBlend();
                graphics.blitSprite(RenderType::guiTextured, SECTION_DISABLED, x, y, HEADER_WIDTH, height);
                RenderSystem.disableBlend();
            }
            // The whole row is the button, so the header is outlined while it is pointed at.
            if (marked) {
                graphics.renderOutline(x, y, HEADER_WIDTH, height, 0xFFFFFFFF);
            }
            toggle.draw(graphics, x + STATE_X, y + (height - ToggleSwitch.HEIGHT) / 2, on);
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {

            defaultButtonNarrationText(output);
        }
    }

    // A window's title, on a plate which resource packs can fill in where the panel is too dark for the text.
    static void drawTitle(GuiGraphics graphics, Font font, Component title, int x, int y) {

        RenderSystem.enableBlend();
        graphics.blitSprite(RenderType::guiTextured, TITLE_PLATE, x - 4, y - 3, font.width(title) + 8, 14);
        graphics.drawString(font, title, x, y, LABEL_COLOR, false);
    }

    // A section's header, drawn the way it appears in the creative inventory.
    // Pointed is whether the header is marked, by the mouse or the keyboard, for those which only animate then.
    static void drawHeader(GuiGraphics graphics, Font font, CreativeSection section, int x, int y, AnimationMode animation,
                           boolean pointed, Object playback) {

        SectionTextures.draw(graphics, section.header(), x, y, HEADER_WIDTH, ROW_HEIGHT, animation,
                section.animatesOnHover(), pointed, playback);
        if (section.titleBackground() != 0) {
            graphics.fill(x + 3, y + 3, x + 7 + font.width(section.title()), y + 15, section.titleBackground());
        }
        graphics.drawString(font, section.title(), x + 5, y + 5, section.textColor(), true);
    }

    private static ResourceLocation sprite(String name) {

        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "config/" + name);
    }

    private static void drawButton(GuiGraphics graphics, ResourceLocation texture, AbstractButton button) {

        RenderSystem.enableBlend();
        graphics.blitSprite(RenderType::guiTextured, texture, button.getX(), button.getY(), button.getWidth(), button.getHeight());
    }

    private static Component tabName(ResourceLocation id) {

        final CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(id);
        return tab != null ? tab.getDisplayName() : Component.literal(id.toString());
    }
}
