# Gearwright

An unofficial port of [Create](https://github.com/Creators-of-Create/Create) to Fabric for Minecraft 26.4.1, for local
testing. The Create team doesn't make or support it, so don't report problems with it to them.

It starts from [Create Fly](https://github.com/ZurrTum/Create-Fly) 26.3 (Create 6.0.9) and adds the fixes made in Create
up to the commit in `create_commit` in `gradle.properties`. Flywheel, Vanillin and Ponder are included. Fabric API isn't
needed.

Create's textures, models, sounds and translations are All Rights Reserved. They aren't in this repository: the build
downloads them from the Create Fly and Create repositories into `create-assets/`, which Git ignores. Don't distribute a
jar built from this project.

## Build

Java 25 is needed.

```sh
./gradlew build
```

## Test

```sh
# Create's game tests
./gradlew runGametest
# only some of them
./gradlew runGametest -Ptests="gearwright-gametest:test_items_*"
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

## Names

The mod ID is `gearwright`. Blocks, items and everything else in a registry keep the namespace `create`.

Don't open worlds made with Create for NeoForge. Block entities are saved in another form here, so their contents can get
lost. Schematics made with it are converted when they're used.

## Missing

- Train maps in FTB Chunks, JourneyMap and Xaero's maps.
- ComputerCraft peripherals: the code is there, but CC: Tweaked has no 26.4 version to test it with.
- Compatibility with Dynamic Trees, Framed Blocks, Farmer's Delight and other mods that Create for NeoForge has.
- With the recipe viewer RRV, looking up an item under the cursor in the stock keeper's screen.

## Licenses

The code is under the licenses in `licenses/`: Create, Flywheel (with Vanillin), Ponder, and small parts of Fabric API
and NeoForge.
