package me.ronaldi2001.morecreativesections.config;

// Whether the header of the section being scrolled through stays at the top of the list, over what the sections
// themselves ask for.
public enum StickyMode implements SettingMode {

    // As each section says. Those which say nothing, vanilla's among them, stay.
    DEFAULT("default"),
    // Every header stays, even those of sections which asked not to.
    ON("on"),
    // No header stays.
    OFF("off");

    private final String name;

    StickyMode(String name) {

        this.name = name;
    }

    @Override
    public String settingKey() {

        return "config.morecreativesections.sticky";
    }

    @Override
    public String stateName() {

        return name;
    }

    public StickyMode next() {

        return values()[(ordinal() + 1) % values().length];
    }

    /**
     * @param sectionAsks Whether the section wants its header to stay.
     * @return Whether it does, with this setting over what the section asks.
     */
    public boolean isSticky(boolean sectionAsks) {

        return switch (this) {
            case DEFAULT -> sectionAsks;
            case ON -> true;
            case OFF -> false;
        };
    }
}
