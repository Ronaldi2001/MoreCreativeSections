package me.ronaldi2001.morecreativesections.config;

// A setting which is one of a few states the player cycles through with a button. The texts of the button and of its
// tooltip are found by these keys:
//
//   <setting>                   the button, with the name of the state where the %s is
//   <setting>.<state>           the name of a state
//   <setting>.tooltip           what the tooltip starts with
//   <setting>.<state>.description   the line of the tooltip for a state
public interface SettingMode {

    /**
     * @return The key of the setting, such as {@code config.morecreativesections.animation}.
     */
    String settingKey();

    /**
     * @return What this state is called within the setting, such as {@code on_hover}.
     */
    String stateName();

    default String stateKey() {

        return settingKey() + "." + stateName();
    }

    default String descriptionKey() {

        return stateKey() + ".description";
    }
}
