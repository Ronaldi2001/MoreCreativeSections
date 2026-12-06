package me.ronaldi2001.morecreativesections.config;

// How much of the animation of every section's textures the player wants, over what the sections themselves ask for.
public enum AnimationMode implements SettingMode {

    // As each section says. Those which say nothing, vanilla's among them, always move.
    DEFAULT("default"),
    // Everything always moves, even what a section has wait to be pointed at.
    ON("on"),
    // Everything waits to be pointed at.
    ON_HOVER("on_hover"),
    // Nothing moves.
    OFF("off");

    private final String name;

    AnimationMode(String name) {

        this.name = name;
    }

    @Override
    public String settingKey() {

        return "config.morecreativesections.animation";
    }

    @Override
    public String stateName() {

        return name;
    }

    public AnimationMode next() {

        return values()[(ordinal() + 1) % values().length];
    }
}
