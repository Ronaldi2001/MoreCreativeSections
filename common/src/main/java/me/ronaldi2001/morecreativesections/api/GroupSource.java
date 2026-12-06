package me.ronaldi2001.morecreativesections.api;

import java.util.function.Consumer;

/**
 * Hands groups made in code to the game. Register one with {@link CreativeSections#registerGroups(GroupSource)}.
 */
@FunctionalInterface
public interface GroupSource {

    /**
     * Called each time resources are loaded, so build the groups afresh each time. A group file with the same id
     * replaces one given here, or switches it off with {@code "enabled": false}.
     */
    void addGroups(Consumer<CreativeGroup> output);
}
