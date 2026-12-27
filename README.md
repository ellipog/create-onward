# Create Onward

![A windmill drives a workshop of Create's machines beside a wheat field](https://calcite-media.aaen.studio/media/70dfa80a87df44a3e9833bcb54f2bf1f4d279e80ec9aa2c530a25479be7f9feb.png)

An unofficial port of [Create](https://github.com/Creators-of-Create/Create) 6.0.9 to Fabric for Minecraft 26.4.1, with
the fixes made in Create up to the commit in `create_commit` in `gradle.properties`. The Create team doesn't make or
support it, so don't report problems with it to them.

It starts from [Create Fly](https://github.com/ZurrTum/Create-Fly) 26.3. Flywheel, Vanillin and Ponder are included.
Fabric API isn't needed.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.4.1.
2. Download `create-onward-26.4.1-6.0.9-3.jar` from the [latest release](https://github.com/ellipog/create-onward/releases/latest)
   and put it into the `mods` folder. Take out Create or Create Fly if one of them is there.
3. Start the game. The first start needs the internet and takes a little longer.

Create's textures, models, sounds and translations are All Rights Reserved, so they aren't in this repository or in the
jar. The first start downloads them from the Create Fly and Create repositories on GitHub, about 35 MB, and keeps them in
`create-onward/assets.zip` in the game folder. Don't share that file.

On a Fabric server, `create-onward-26.4.1-6.0.9-3-server.jar` from the same release is enough. It downloads nothing.

A [Calcite](https://calcitemc.com) server doesn't take the jar. Install the plugin
[Create Onward](https://calcitemc.com/plugins/create) there with `/plugin install create`.

## Build

You need [Git](https://git-scm.com/downloads) and a [JDK 25](https://adoptium.net/temurin/releases/?version=25).

```sh
git clone https://github.com/ellipog/create-onward.git
cd create-onward
./gradlew build
```

On Windows the last line is `.\gradlew.bat build`. The jars are in `build/libs`. `./gradlew runJar` starts the game with
the built jar.

## Worlds and schematics

Don't open worlds made with Create for NeoForge. Block entities are saved in another form here, so their contents can get
lost. Schematics made with it are converted when they're used.

The mod ID is `create-onward`. Blocks, items and everything else in a registry keep the namespace `create`.

## Missing

- Train maps in FTB Chunks, JourneyMap and Xaero's maps.
- ComputerCraft peripherals: the code is there, but CC: Tweaked has no 26.4 version to test it with.
- Compatibility with Dynamic Trees, Framed Blocks, Farmer's Delight and other mods that Create for NeoForge has.
- With the recipe viewer RRV, looking up an item under the cursor in the stock keeper's screen.

## Test

```sh
# Create's game tests
./gradlew runGametest
# only some of them
./gradlew runGametest -Ptests="create-onward-gametest:test_items_*"
# client tests: models, screens, entities, ponder scenes and more, with screenshots
./gradlew runClientGametest -PgraphicsBackend=opengl
# only some of them, by class name
./gradlew runClientGametest -PgraphicsBackend=opengl -PclientTests=TestScreens,TestPonder
```

`-PdumpFailures` writes the blocks and items of a failed test to `build/gametest/dumps/`. Screenshots of the client tests
go to `build/clientGametest/screenshots/`. `-PgraphicsBackend` can also be `vulkan`, but only `opengl` tests Flywheel's
instancing and indirect backends. The client tests need a window that keeps the size it asks for, so don't run them on a
tiling compositor.

The structures of the game tests are converted from Create's with
`./gradlew convertStructures -Pfrom=<Create>/src/main/resources/data/create/structure/gametest`.

## Licenses

The code is under Create's license, MIT, in `LICENSE`. What Create Fly changed is CC0. Flywheel (with Vanillin) and Ponder
are MIT, and small parts come from Fabric API (Apache 2.0) and NeoForge (LGPL 2.1). Their licenses are in `licenses/`.

Create's assets, which the build puts into `create-assets/` and the game into `create-onward/assets.zip`, aren't covered by
any of these.
