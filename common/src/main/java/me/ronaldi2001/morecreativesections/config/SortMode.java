package me.ronaldi2001.morecreativesections.config;

// The ways the sections of a creative tab can be ordered.
public enum SortMode implements SettingMode {

    // The order the sections were registered in.
    DEFAULT("default"),
    A_TO_Z("a_to_z"),
    Z_TO_A("z_to_a"),
    // The order the player arranged them in.
    CUSTOM("custom");

    private final String name;

    SortMode(String name) {

        this.name = name;
    }

    @Override
    public String settingKey() {

        return "config.morecreativesections.sort";
    }

    @Override
    public String stateName() {

        return name;
    }

    public SortMode next() {

        return values()[(ordinal() + 1) % values().length];
    }
}
