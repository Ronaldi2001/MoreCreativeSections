package me.ronaldi2001.morecreativesections.api;

import java.util.function.Consumer;

/**
 * Hands sections made in code to the game, for mods which build them from their own registries instead of shipping files.
 * Register one with {@link CreativeSections#register(SectionSource)}.
 */
@FunctionalInterface
public interface SectionSource {

    /**
     * Called each time resources are loaded, on start and on F3+T, so build the sections afresh each time. A section
     * file with the same id as one given here replaces it, or switches it off with {@code "enabled": false}, just as
     * a file replaces another file.
     */
    void addSections(Consumer<CreativeSection> output);
}
