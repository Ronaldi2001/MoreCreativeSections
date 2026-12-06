package me.ronaldi2001.morecreativesections.gui;

import me.ronaldi2001.morecreativesections.config.SettingMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

// The texts of the buttons which cycle through the states of a setting.
public final class ModeText {

    // The state which is picked stands out in the tooltip from the others.
    private static final ChatFormatting ACTIVE = ChatFormatting.YELLOW;
    private static final ChatFormatting OTHER = ChatFormatting.GRAY;

    private ModeText() {
    }

    // The button's text, such as "Animation: On", from the setting's text with the state's name put in it.
    public static Component label(SettingMode mode) {

        return Component.translatable(mode.settingKey(), Component.translatable(mode.stateKey()));
    }

    // What the setting is, then a line for each state, with the one which is picked in another color.
    public static <T extends Enum<T> & SettingMode> Tooltip tooltip(T active) {

        final MutableComponent text = Component.translatable(active.settingKey() + ".tooltip");
        for (T mode : active.getDeclaringClass().getEnumConstants()) {
            final MutableComponent line = Component.empty()
                    .append(Component.translatable(mode.stateKey()))
                    .append(": ")
                    .append(Component.translatable(mode.descriptionKey()));
            text.append("\n").append(line.withStyle(mode == active ? ACTIVE : OTHER));
        }
        return Tooltip.create(text);
    }
}
