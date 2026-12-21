# Emerging Technology — Minecraft 26.2

An unofficial port of **Emerging Technology by MoonManModding** from Minecraft 1.12.2 to Minecraft 26.2.

- Original mod: [MoonManModding/EmergingTechnology](https://github.com/MoonManModding/EmergingTechnology) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/emerging-technology-hydroponics)
- Original author: MoonManModding. The MIT License and `Copyright (c) 2019 MoonManModding` are preserved unchanged — see [LICENSE](LICENSE).
- Port author: Phreeman.

## Features

- 26 machines and 18 machine GUIs covering generators, energy storage, processors, reactors and hydroponics.
- Hydroponic Grow Beds, Grow Lights, CO₂ processing, fish-driven Aquaponic multiblocks and automated Harvesters.
- Biomass and synthetic-food production, polymers, tissue processing and machine automation.
- Crafting, smelting and coded machine recipes, with vanilla recipe-book unlocks.
- Polluted dirt, sand and gravel generation in new chunks.
- Machine animations and nine locale files.
- Separate production JARs for Forge, NeoForge and Fabric.
- Optional Just Enough Items and Roughly Enough Items integrations with 15 machine recipe categories on NeoForge and Fabric.

This repository tracks the Minecraft 26.2 release line.

## Requirements

- Minecraft 26.2
- Java 25
- One of:
  - Forge 26.2-65.1.6
  - NeoForge 26.2.0.93
  - Fabric Loader 0.20.1
- For Fabric only: Fabric API 0.161.0+26.2 and TeamReborn Energy 5.0.0
- Optional client integrations on NeoForge or Fabric:
  - JEI 30.48.0.244 with the MezzConfig build required by JEI.
  - REI 26.2.821 with its Architectury API and Cloth Config dependencies. For NeoForge 26.2.0.93, use Architectury API 21.2.14 or newer.

Architectury API is not required by Emerging Technology itself or by JEI-only setups.

## Installation

1. Install Java 25, Minecraft 26.2 and the loader matching your JAR.
2. Download or build the JAR for that loader. The filename includes `forge`, `neoforge` or `fabric`.
3. Place only that JAR in the Minecraft `mods` directory.
4. For Fabric, also install compatible Fabric API and TeamReborn Energy builds.
5. For optional recipe viewers on NeoForge or Fabric, install JEI with MezzConfig and/or REI with Architectury API and Cloth Config. Neither viewer is required to run Emerging Technology. For NeoForge REI, select Architectury API 21.2.14 or newer.
6. Start the game and check the mod list before loading a world.

JARs are written to `forge/build/libs/`, `neoforge/build/libs/` and `fabric/build/libs/` when building from source. Do not install `-sources` or `-javadoc` artifacts.

## Configuration

Forge and NeoForge use `config/emergingtechnology-adapter.toml`. Fabric uses `config/emergingtechnology-adapter.json` and supports hot reload.

The configuration includes:

- generator, battery and machine energy parameters;
- processing time, resource use and fluid transfer rates;
- Grow Bed media, bulbs, nozzles and crop-specific growth boosts;
- Aquaponic, Harvester, Scrubber and Injector parameters;
- synthetic-food hunger and saturation values;
- polluted-block world-generation switches, biomes, vein sizes, attempts and height ranges.

Where supported by the original recipe system, a machine's `disabled` option disables its machine recipes. It does not remove the crafting recipe of the machine block itself.

`harvesterDisableAnimations` and `speakerDisabled` were intentionally removed because they had no runtime effect in the original port. `speakerListenRadius` is reserved while the Speaker's future functionality is under review. Retrogen is not included: polluted blocks generate in new chunks only.

OpenComputers and CraftTweaker integrations are unavailable for this target platform. Just Enough Items and Roughly Enough Items are available as optional client integrations on NeoForge and Fabric; both provide machine recipes, crafting stations and links from the machine GUIs and can be installed independently or together.

## Building and testing

The repository builds from the `common/`, `jei/`, `rei/`, `forge/`, `neoforge/` and `fabric/` modules with Architectury Loom. The version is set only in `gradle/production.gradle`. The shared `jei/` and `rei/` modules are embedded only in the NeoForge and Fabric JARs.

From the project root:

```bash
./gradlew build
./gradlew :forge:runGameTestServer
./gradlew :neoforge:runGameTestServer
./gradlew :fabric:runGameTestServer
```

Run a development client with `:forge:runClient`, `:neoforge:runClient` or `:fabric:runClient`.

Every build runs `validateJarMetadata`, which verifies the packaged mod manifests against the sources and checks that `fabric.mod.json` parses with the expected version. `LICENSE` and `logo.png` are packaged into each loader JAR.

Additional source and resource checks:

```bash
./gradlew spotlessApply
./gradlew pmdMain
node tools/fix-fully-qualified-names.js --check
node tools/check-locales.js check
node tools/check-recipes.js
```

## Credits

- **MoonManModding** — creator of the original Emerging Technology mod (Minecraft 1.12.2).
- Item images by **MotorGorilla1** and **Bieke**.
- Russian and Ukrainian translations by **Smollet777** and **TigrKill**.
- Suggestions by **DevTimur** and the Discord community.
- Chinese translations and support by **hei_hun**.
- Minecraft 26.2 port by **Phreeman**.

## License

This port is distributed under the same MIT License as the original mod. The full license text with the original copyright and the port attribution is in [LICENSE](LICENSE).
