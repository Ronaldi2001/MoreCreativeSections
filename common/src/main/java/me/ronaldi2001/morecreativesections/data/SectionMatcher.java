package me.ronaldi2001.morecreativesections.data;

import me.ronaldi2001.morecreativesections.api.CreativeSection;
import me.ronaldi2001.morecreativesections.api.SectionEntry;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

// Decides which section each stack of a tab belongs to.
public final class SectionMatcher {

    private SectionMatcher() {
    }

    /**
     * What came of handing out the stacks of a tab.
     *
     * @param filled   The stacks of each section which got any, in the order the section's entries were written.
     * @param leftover The stacks which no section asked for.
     */
    public record Match(Map<CreativeSection, List<ItemStack>> filled, List<ItemStack> leftover) {
    }

    // One entry asking for stacks, and where it puts the ones it gets.
    private record Claim(Predicate<ItemStack> test, List<ItemStack> members) {
    }

    // Hands out the stacks. Entries naming components are served first, then plain items, then tags, and sections of
    // equal claim in the order given. Sections which get nothing are left out. The stacks given are left as they are.
    //
    // Each pass goes over the stacks once. A stack is looked up by its item, so what a pass costs grows with the number
    // of stacks and not with the number of entries as well.
    public static Match take(List<CreativeSection> sections, List<ItemStack> stacks, HolderLookup.Provider registries) {

        // What each entry of each section has been given, so they can be shown in the order they were written.
        final Map<CreativeSection, List<List<ItemStack>>> claimed = new LinkedHashMap<>();
        // The entries of each kind, in the order they are served in. A stack goes to the first one which takes it.
        final Map<Item, List<Claim>> withComponents = new HashMap<>();
        final Map<Item, List<ItemStack>> plain = new HashMap<>();
        final List<Claim> tags = new ArrayList<>();

        for (CreativeSection section : sections) {
            final List<List<ItemStack>> byEntry = new ArrayList<>();
            claimed.put(section, byEntry);
            for (SectionEntry entry : section.entries()) {
                final List<ItemStack> members = new ArrayList<>();
                byEntry.add(members);
                switch (entry.priority()) {
                    case 0 -> {
                        final Item item = entry.item();
                        final Predicate<ItemStack> matcher = entry.matcher(registries);
                        if (item != null && matcher != null) {
                            withComponents.computeIfAbsent(item, unused -> new ArrayList<>()).add(new Claim(matcher, members));
                        }
                    }
                    case 1 -> {
                        final Item item = entry.item();
                        if (item != null) {
                            plain.putIfAbsent(item, members);
                        }
                    }
                    default -> {
                        final Predicate<ItemStack> matcher = entry.matcher(registries);
                        if (matcher != null) {
                            tags.add(new Claim(matcher, members));
                        }
                    }
                }
            }
        }

        List<ItemStack> remaining = stacks;
        if (!withComponents.isEmpty()) {
            remaining = pass(remaining, stack -> {
                final List<Claim> claims = withComponents.get(stack.getItem());
                if (claims != null) {
                    for (Claim claim : claims) {
                        if (claim.test().test(stack)) {
                            claim.members().add(stack);
                            return true;
                        }
                    }
                }
                return false;
            });
        }
        if (!plain.isEmpty()) {
            remaining = pass(remaining, stack -> {
                final List<ItemStack> members = plain.get(stack.getItem());
							if (members == null) return false;
	            members.add(stack);
	            return true;
            });
        }
        if (!tags.isEmpty()) {
            remaining = pass(remaining, stack -> {
                for (Claim claim : tags) {
                    if (claim.test().test(stack)) {
                        claim.members().add(stack);
                        return true;
                    }
                }
                return false;
            });
        }

        final Map<CreativeSection, List<ItemStack>> filled = new LinkedHashMap<>();
        claimed.forEach((section, byEntry) -> {
            final List<ItemStack> members = byEntry.stream().flatMap(List::stream).toList();
            if (!members.isEmpty()) {
                filled.put(section, members);
            }
        });
        return new Match(filled, List.copyOf(remaining));
    }

    // The stacks which the claimer did not take.
    private static List<ItemStack> pass(List<ItemStack> stacks, Predicate<ItemStack> claimer) {

        final List<ItemStack> left = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            if (!claimer.test(stack)) {
                left.add(stack);
            }
        }
        return left;
    }
}
