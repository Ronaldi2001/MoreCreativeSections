package me.ronaldi2001.morecreativesections.mixin;

import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import me.ronaldi2001.morecreativesections.config.SectionConfig;
import me.ronaldi2001.morecreativesections.gui.Cursor;
import me.ronaldi2001.morecreativesections.gui.SectionLayout;
import me.ronaldi2001.morecreativesections.gui.SectionRows;
import me.ronaldi2001.morecreativesections.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.OptionalDouble;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class MixinCreativeModeInventoryScreen extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {

    @Shadow
    private static CreativeModeTab selectedTab;

    @Shadow
    private EditBox searchBox;

    @Shadow
    private float scrollOffs;

    // How tall vanilla's window is.
    @Unique
    private static final int VANILLA_HEIGHT = 136;

    // Set while the mouse button which pressed a header is still down.
    @Unique
    private boolean morecreativesections$pressedHeader;

    private MixinCreativeModeInventoryScreen(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {

        super(menu, inventory, title);
    }

    // The container behind the grid has a slot for each of the rows which may be asked for.
    @ModifyConstant(method = "<clinit>", constant = @Constant(intValue = 45))
    private static int morecreativesections$containerSize(int size) {

        return SectionRows.MAX_SLOTS;
    }

    // The window is taller by the rows added, and is centred like that. Everything placed when the screen is set up,
    // the search box and the buttons of other mods such as Fabric's tab arrows, is placed against it.
    @Inject(method = "init", at = @At("HEAD"))
    private void morecreativesections$init(CallbackInfo info) {

        this.imageHeight = VANILLA_HEIGHT + SectionRows.extraHeight();
    }

    // The slots are made once for the rows which fit, as the inventory opens. When the window is resized to a size which
    // fits a different number of rows, the screen is opened again so they are made anew.
    @Inject(method = "resize", at = @At("HEAD"), cancellable = true)
    private void morecreativesections$resized(Minecraft minecraft, int width, int height, CallbackInfo info) {

        if (minecraft.player == null || SectionRows.rowsFor(height) == SectionRows.visible()) {
            return;
        }
        minecraft.setScreen(new CreativeModeInventoryScreen(minecraft.player, minecraft.player.connection.enabledFeatures(),
                minecraft.options.operatorItemsTab().get()));
        info.cancel();
    }

    // Where the loader puts buttons above the tabs, the screen is moved down by half what they take, so that they and the
    // tabs are in the middle together rather than the window. Done once the loader has put its buttons in, and so moves
    // them with the rest.
    @Inject(method = "init", at = @At("TAIL"))
    private void morecreativesections$centre(CallbackInfo info) {

        final int shift = SectionRows.extra() > 0 ? Services.PLATFORM.getCreativeScreenTopMargin() / 2 : 0;
        if (shift == 0) {
            return;
        }
        this.topPos += shift;
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget) {
                widget.setY(widget.getY() + shift);
            }
        }
    }

    // Vanilla's inventory tab is its own layout, so it keeps vanilla's height. The top of the window stays where it is,
    // so the tabs and the buttons of other mods are not left behind.
    @Inject(method = "selectTab", at = @At("TAIL"))
    private void morecreativesections$resize(CreativeModeTab tab, CallbackInfo info) {

        this.imageHeight = VANILLA_HEIGHT + (tab.getType() == CreativeModeTab.Type.INVENTORY ? 0 : SectionRows.extraHeight());
    }

    // The slot of the hotbar which the creative inventory reaches by its place in the menu is after the grid.
    @ModifyConstant(method = "slotClicked", constant = @Constant(intValue = 45))
    private int morecreativesections$hotbarSlot(int slot) {

        return SectionRows.slots();
    }

    // The scrollbar is taller by the rows added.
    @ModifyConstant(method = {"renderBg", "insideScrollbar", "mouseDragged"}, constant = @Constant(intValue = 112))
    private int morecreativesections$scrollbarHeight(int height) {

        return height + SectionRows.extraHeight();
    }

    // The background is one picture of vanilla's size, so the rows added are copies of one row of it, which can be chosen.
    @Redirect(method = "renderBg", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V"))
    private void morecreativesections$background(GuiGraphics graphics, Function<ResourceLocation, RenderType> type,
                                                 ResourceLocation texture, int x, int y, float u, float v, int width,
                                                 int height, int textureWidth, int textureHeight) {

        if (SectionRows.extra() == 0 || selectedTab.getType() == CreativeModeTab.Type.INVENTORY) {
            graphics.blit(type, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            return;
        }
        SectionRows.drawBackground(graphics, texture, x, y, width, SectionRows.extra(), SectionRows.copy());
    }

    // Runs once the grid has been filled for the newly selected tab, just before it is scrolled to the top.
    @Inject(method = "selectTab", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V"))
    private void morecreativesections$selectTab(CreativeModeTab tab, CallbackInfo info) {

        // Folds are written when the player moves to another tab, or leaves.
        SectionConfig.saveIfDirty();
        // A tab with a search bar has already been laid out while its results were filled in.
        if (!this.searchBox.isVisible()) {
            morecreativesections$layOut();
        }
    }

    // Runs after the grid has been refilled, before the scroll position is recalculated from its size.
    @Inject(method = "refreshCurrentTabContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;getScrollForRowIndex(I)F"))
    private void morecreativesections$refreshCurrentTabContents(Collection<ItemStack> items, CallbackInfo info) {

        if (!this.searchBox.isVisible()) {
            morecreativesections$layOut();
        }
    }

    // Runs each time what is typed in the search bar of a tab changes the grid.
    @Inject(method = "refreshSearchResults", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V"))
    private void morecreativesections$refreshSearchResults(CallbackInfo info) {

        morecreativesections$layOut();
    }

    // Search results are shown as they are found. Sections come back once the search bar is empty again.
    @Unique
    private void morecreativesections$layOut() {

        if (this.searchBox.getValue().isEmpty()) {
            SectionLayout.apply(selectedTab, this.menu.items);
        } else {
            SectionLayout.clear();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void morecreativesections$mouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {

        if (button != 0) {
            return;
        }
        final OptionalDouble scroll = SectionLayout.press(this.menu.items, this.leftPos, this.topPos, mouseX, mouseY);
        if (scroll.isPresent()) {
            this.scrollOffs = (float) scroll.getAsDouble();
            this.menu.scrollTo(this.scrollOffs);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            this.morecreativesections$pressedHeader = true;
            info.setReturnValue(true);
        }
    }

    // Kept from vanilla along with the press, so it does nothing with whatever the player is carrying.
    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void morecreativesections$mouseReleased(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> info) {

        if (button == 0 && this.morecreativesections$pressedHeader) {
            this.morecreativesections$pressedHeader = false;
            info.setReturnValue(true);
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void morecreativesections$removed(CallbackInfo info) {

        Cursor.setPointing(false);
        SectionConfig.saveIfDirty();
        SectionLayout.release();
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void morecreativesections$renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo info) {

        SectionLayout.render(graphics, this.font, this.leftPos, this.topPos, mouseX, mouseY);
    }
}
