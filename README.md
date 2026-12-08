# More Creative Sections

**Stop scrolling through a wall of items.** More Creative Sections splits the creative inventory into titled sections, works with Fabric, Forge and
NeoForge on Minecraft 1.20.3-1.20.4.

![Folding sections in the creative inventory](docs/assets/folding.gif)

## Features

- **Vanilla is built in.** Every vanilla creative tab already has its sections, many with animated headers, so it works
  as soon as it is installed.
- **Foldable Sections** Press a header to fold its section, or double click one to fold them all.
- **More rows** Show up to 20 rows of items instead of vanilla's 5, fitted to your window.
- **A config screen** Switch tabs and sections on or off, sort them A-Z, Z-A or in your own
  order by dragging, and control animation and sticky headers.
- **Made to be changed.** Resource packs can replace any artwork, and mods and modpacks can add or remove sections with
  plain JSON files.

![The config screen, with a tab's sections](docs/assets/sections_config.png)
Open the config screen from the mod list on Forge and NeoForge, or through [Mod Menu](https://modrinth.com/mod/modmenu)
on Fabric. Without Mod Menu on Fabric /morecreativesections command is added.

## Adding your own sections

No code is needed. Put a file at `assets/<namespace>/creative_sections/<path>.json` in a mod or resource pack:

```json
{
  "tab": "somemod:machines",
  "title": "Gears",
  "items": ["somemod:iron_gear", "#somemod:gears"]
}
```

Its header is a 162x18 texture at `assets/<namespace>/textures/gui/creative_sections/<path>.png`. Everything else, from
animated art to groups in the config screen, is in [docs/sections.md](docs/sections.md).

- List items by id, by tag, or with NBT, such as a battery that is already charged.
- Give a section its own header art, and its own slot or row background, animated with a `.mcmeta` file like any vanilla
  texture.
- Replace or remove any built-in section, and group your tabs together in the config screen.
- Press F3+T to reload your changes in game.

## For mod developers

The Java API is only needed to build sections in code or in datagen. It is in the package
`me.ronaldi2001.morecreativesections.api`. Sections written as JSON by hand need no dependency.

**One loader's dependency is enough**, in the project which runs your datagen, as the files it writes work on every
loader. In a multiloader project, put your provider in that loader's project rather than in the common one. If only your
datagen uses the API, players do not need this mod to use yours: the sections simply appear when it is installed.

Add [More Creative Sections](https://modrinth.com/mod/more-creative-sections) from the Modrinth Maven or from
CurseForge through [CurseMaven](https://cursemaven.com).

### Gradle

Add the repositories to your `build.gradle`. Each only serves its own group, so you can keep both:

```groovy
repositories {
    // Modrinth
    exclusiveContent {
        forRepository { maven { url 'https://api.modrinth.com/maven' } }
        filter { includeGroup 'maven.modrinth' }
    }
    // CurseForge, through CurseMaven
    exclusiveContent {
        forRepository { maven { url 'https://cursemaven.com' } }
        filter { includeGroup 'curse.maven' }
    }
}
```

Then add the line for the loader which runs your datagen, from Modrinth or from CurseForge, not both:

```groovy
dependencies {
    // Choose only ONE loader, and only ONE source (Modrinth or CurseForge) for it

    // Fabric (Loom). You also need Fabric API in your own dependencies
    // Modrinth
    modImplementation "maven.modrinth:more-creative-sections:<version>+<mc_version>-fabric"
    // CurseForge
    modImplementation "curse.maven:more-creative-sections-1857079:<file-id>"

    // Forge (ForgeGradle)
    // Modrinth
    implementation "maven.modrinth:more-creative-sections:<version>+<mc_version>-forge"
    // CurseForge
    implementation "curse.maven:more-creative-sections-1857079:<file-id>"

    // NeoForge (ModDevGradle or NeoGradle)
    // Modrinth
    implementation "maven.modrinth:more-creative-sections:<version>+<mc_version>-neoforge"
    // CurseForge
    implementation "curse.maven:more-creative-sections-1857079:<file-id>"
}
```

| Fill in | Where to find it |
|---|---|
| Modrinth `<version>` and `<mc_version>` | The mod version and Minecraft version of the file on Modrinth, for example `1.0.0` and `1.20.3` |
| CurseForge `<file-id>` | The number at the end of the address of the file's page, for your loader and Minecraft version |

### Datagen example

```java
public class MySections extends CreativeSectionProvider {

    public MySections(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void addSections(HolderLookup.Provider registries, Consumer<CreativeSection> output) {
        output.accept(CreativeSection.builder(
                        ResourceLocation.fromNamespaceAndPath("mymod", "machines"),
                        ResourceLocation.fromNamespaceAndPath("mymod", "gears"))
                .textColor(0xF2C47E)
                .items(MyItems.IRON_GEAR, MyItems.GOLD_GEAR)
                .build());
    }
}
```

Add it to your loader's data generator.

### Without datagen

To build sections from your own registries when the game loads, register a source at startup:

```java
public void onInitialize() {
    CreativeSections.register(output -> output.accept(
            CreativeSection.builder(tab, id).items(MyItems.IRON_GEAR).build()));
}
```

Files with the same id, from a mod or a modpack, replace or remove sections made this way, so packs always have the last
word. Groups work the same through `CreativeSections.registerGroups`.

## Building

You need JDK 17.

```
./gradlew build
```

The jars are in `fabric/build/libs`, `forge/build/libs` and `neoforge/build/libs`. The tasks for datagen and for running
the game are listed in [docs/sections.md](docs/sections.md#working-on-this-mod).

## License

[MIT](LICENSE).

## Credits

- Inspired by Fancy Tab Sections
- The project is set up with jaredlll08's MultiLoader Template
