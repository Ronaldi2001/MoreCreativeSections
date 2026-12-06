package me.ronaldi2001.morecreativesections.mixin;

import me.ronaldi2001.morecreativesections.gui.SectionLayout;
import me.ronaldi2001.morecreativesections.gui.SectionRows;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla's grid is 5 rows of 9 slots, and every place which says so is changed to the number of rows asked for.
@Mixin(CreativeModeInventoryScreen.ItemPickerMenu.class)
public abstract class MixinItemPickerMenu {

    @Shadow
    protected abstract int getRowIndexForScroll(float scrollOffs);

    // The rows of slots made. This is the first thing the constructor reads of the rows, so they are worked out here, as
    // each loader's Mixin allows different things before a constructor's body, and this is allowed by all of them. It
    // runs on each pass of the loop, which only gives the same answer again.
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = SectionRows.VANILLA))
    private int morecreativesections$rowsMade(int rows) {

        SectionRows.update();
        return SectionRows.visible();
    }

    // The hotbar goes under the last row.
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 112))
    private int morecreativesections$hotbarY(int y) {

        return y + SectionRows.extraHeight();
    }

    // How many rows the items go past.
    @ModifyConstant(method = "calculateRowCount", constant = @Constant(intValue = SectionRows.VANILLA))
    private int morecreativesections$rowsShown(int rows) {

        return SectionRows.visible();
    }

    // The rows filled with items.
    @ModifyConstant(method = "scrollTo", constant = @Constant(intValue = SectionRows.VANILLA))
    private int morecreativesections$rowsFilled(int rows) {

        return SectionRows.visible();
    }

    // More items than fill the grid.
    @ModifyConstant(method = "canScroll", constant = @Constant(intValue = 45))
    private int morecreativesections$gridSize(int size) {

        return SectionRows.slots();
    }

    @Inject(method = "scrollTo", at = @At("HEAD"))
    private void morecreativesections$scrollTo(float pos, CallbackInfo info) {

        SectionLayout.setFirstVisibleRow(this.getRowIndexForScroll(pos));
    }
}
