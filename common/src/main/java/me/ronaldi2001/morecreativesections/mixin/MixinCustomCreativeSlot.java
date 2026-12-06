package me.ronaldi2001.morecreativesections.mixin;

import me.ronaldi2001.morecreativesections.gui.SectionLayout;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;

// The slots hidden behind a section header are disabled, so they can't be hovered or clicked.
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen$CustomCreativeSlot")
public abstract class MixinCustomCreativeSlot extends Slot {

    private MixinCustomCreativeSlot(Container container, int slot, int x, int y) {

        super(container, slot, x, y);
    }

    @Override
    public boolean isActive() {

        return !SectionLayout.isHeaderSlot(this.getContainerSlot());
    }
}
