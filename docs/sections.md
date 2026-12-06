# Creative sections

Sections are resource files: `assets/<namespace>/creative_sections/<path>.json`. A mod can ship them, and a modpack can
add its own in a resource pack. The file's namespace and path are the section's id. Press F3+T to reload them in game.

```json
{
  "tab": "somemod:machines",
  "title": "Gears",
  "header": "mypack:textures/gui/creative_sections/gears.png",
  "text_color": "#F2C47E",
  "order": 100,
  "items": [
    "somemod:iron_gear",
    "#somemod:gears",
    { "id": "somemod:battery", "components": { "somemod:energy": 100000 } }
  ]
}
```

| Field                         | Needed | Meaning                                                                                                                      |
|-------------------------------|--------|------------------------------------------------------------------------------------------------------------------------------|
| `tab`                         | yes    | The creative tab the section is in.                                                                                          |
| `items`                       | yes    | Item ids, `#` item tags, and items with components.                                                                          |
| `title`                       | no     | A translation key (shown as written if nothing translates it) or a text component. Defaults to `section.<namespace>.<path>`. |
| `header`                      | no     | A 162x18 texture. Defaults to `<namespace>:textures/gui/creative_sections/<path>.png`.                                       |
| `slot_texture`                | no     | An 18x18 texture drawn on every slot of the section. Use this or `row_texture`, not both.                                                                        |
| `row_texture`                 | no     | A 162x18 texture drawn across every row. Use this or `slot_texture`, not both.                                               |
| `text_color`                  | no     | `"#RRGGBB"`. Defaults to white.                                                                                              |
| `title_background`            | no     | `"#AARRGGBB"`, or `"tinted"` for a dark shade of the text color. Defaults to `"#A0000000"`, translucent black.                                                             |
| `animate_on_hover`            | no     | `true` plays an animated header only while it is pointed at. Defaults to `false`, so it always plays. Players can override this for every section in the config screen.                                      |
| `animate_background_on_hover` | no     | The same for an animated `slot_texture` or `row_texture`. Defaults to `false`, so it always plays. Players can override this in the config screen too.                                                                     |
| `foldable`                    | no     | `false` stops the header from folding the section away. It then has no arrow, and is left as it is when every header of the tab is folded at once. Defaults to `true`. |
| `sticky`                      | no     | `false` stops the header from staying at the top of the list while the section is scrolled through. Defaults to `true`. Players can override this for every section in the config screen. |
| `order`                       | no     | Lower comes first. Defaults to 1000. Vanilla's sections are 100 apart or more.                                               |
| `enabled`                     | no     | `false` switches the section off. Defaults to `true`.                                                                                            |

## Animated textures

Headers, slot textures and row textures can be animated with a `.mcmeta` file beside them, as vanilla textures are:
put the frames under one another in the PNG.

```json
{ "animation": { "frametime": 2, "interpolate": false, "still_frame": 4 } }
```

`frametime`, `interpolate`, `frames`, `width` and `height` work as in vanilla, except that a frame is taken to have the
shape of what it draws (162x18, or 18x18 for slots) unless a size is given. `animate_on_hover` is for the header, and
`animate_background_on_hover` for the slot texture (each slot on its own) or row texture (each row on its own). An
animation which waits to be pointed at pauses where it is and carries on from there. Header settings also apply in the
config screens, where keyboard focus counts as pointing.

`still_frame` is this mod's own: the frame to show while there is no animation, counting the frames in the PNG from 0.
It is shown when the player has turned animation off, and by an animation which waits to be pointed at until it first is,
which then plays on from there. Without it, or if there is no such frame, the first frame of the animation is used.

## Changing existing sections

Put a file with the same namespace and path in a resource pack to replace a section, or give it only
`{ "enabled": false }` to remove it.

## Groups in the config screen

The config screen lists creative tabs on the left, with vanilla's folded under one button. A mod or modpack can make more
groups like that with `assets/<namespace>/creative_groups/<path>.json`. This only arranges that list; the creative
inventory is not changed.

```json
{
  "title": "Tech",
  "order": 100,
  "tabs": ["somemod:machines", "othermod:wires"]
}
```

| Field     | Needed | Meaning                                                       |
|-----------|--------|---------------------------------------------------------------|
| `tabs`    | yes    | The creative tabs in the group, in the order they are listed. |
| `title`   | no     | As for sections. Defaults to `group.<namespace>.<path>`.      |
| `order`   | no     | Lower comes first. Defaults to 1000.                          |
| `enabled` | no     | `false` switches the group off.                               |

Only tabs which have sections are listed, and a group with none of those is left out. If two groups ask for a tab, the one
with the lower `order` gets it. Vanilla's group comes first and holds the vanilla tabs no other group took. To change or
remove a group, put a file with the same namespace and path in a resource pack.

In datagen, extend `CreativeGroupProvider` and build groups with `CreativeGroup.builder`.

## Datagen

Extend `CreativeSectionProvider`, build sections with `CreativeSection.builder`, and add the provider to your data
generator. `build()` throws a clear error for a section with no items, and `textColor` for a value which is not RGB.

## Sections made in code

A mod which builds its sections from its own registries can register a source instead of shipping files:

```java
public void onInitialize() {
    CreativeSections.register(output -> output.accept(
            CreativeSection.builder(tab, ResourceLocation.fromNamespaceAndPath("mymod", "gears"))
                    .items(MyItems.GEARS)
                    .build()));
}
```

The source is called each time resources load, on start and on F3+T. Sections from code are the bottom layer, and files
are read on top of them just as a resource pack's files cover those under it: a file with the same namespace and path
replaces the section from code, and `{ "enabled": false }` removes it. That goes for a mod's generated files and a
modpack's alike, so a modpack can always change what a mod made in code. Groups work the same way, through
`CreativeSections.registerGroups`. Players can still switch the section off and sort
it in the config screen. Two datagen providers writing the same section is an error.

## The API

Everything in `me.ronaldi2001.morecreativesections.api` is stable and will not change in a way that breaks your mod
except in a new major version. Anything there marked `@ApiStatus.Internal` is for this mod's own use and may change at
any time. Every other package (`gui`, `data`, `config`, `mixin`, `platform`) is internal and should not be used.

## Working on this mod

| Task                                                           | What it does                                                                                   |
|----------------------------------------------------------------|------------------------------------------------------------------------------------------------|
| `allDatagen`                                                   | Runs both datagen tasks below. They run through Fabric, and every loader uses what they write. |
| `sectionDatagen`                                               | Writes vanilla's sections from `BuiltInSectionProvider` into `common/src/generated/resources`. |
| `testmodDatagen`                                               | Writes the test mod's sections into `common/src/testmod/generated`.                            |
| `:fabric:runClient`, `:neoforge:runClient`, `:forge:runClient` | Start the game with the test mod in it.                                                        |

The test mod is shared in `common/src/testmod`, with one class per example tab, and each loader has a small class which
registers it in its own `src/testmod`. It is never part of a built jar.
