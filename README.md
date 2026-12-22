Unofficial Tinkers' Construct Port for NeoForge 1.21.1
======================================================

> **UNOFFICIAL COMMUNITY PORT**
>
> This project is not affiliated with, maintained by, supported by, or endorsed by SlimeKnights.
> Report issues with this port only through this repository. Do not send port-related bug reports
> to the original Tinkers' Construct developers.

This repository ports Tinkers' Construct and its required Mantle library to Minecraft 1.21.1 on NeoForge.

Original project: https://github.com/SlimeKnights/TinkersConstruct

The imported upstream resource snapshot is pinned to the Tinkers' Construct `1.20.1` branch at commit
[`49d765179ef1fbc70103be4509b178c1164cb84f`](https://github.com/SlimeKnights/TinkersConstruct/commit/49d765179ef1fbc70103be4509b178c1164cb84f).
Its machine-readable provenance is packaged with the mod.

This port was developed with the help of Codex and Cursor agents. All resulting code and assets remain
subject to review and to the licenses and attribution described below.

Status
------

The port is in active beta. The current work focuses on restoring the core gameplay systems and fixing porting regressions found during in-game testing:

- smeltery, foundry, melter, heater, casting table, casting basin, tanks, drains, faucets, channels, and fuel handling
- melting recipes for vanilla and TConstruct materials, including ore/raw material flows and recipe reload coverage
- alloy creation inside smeltery-style tanks using the loaded TConstruct alloy recipes
- casting recipes, cast/table interactions, partial fluid transfer during casting, and cooling state handling
- tool materials, tool definitions, modifiers, item capabilities, and representative combat/mining interactions
- inventory and container synchronization for smeltery, casting, tables, stations, and tool-related menus
- UI fixes for fuel tanks, molten fluid lists, tank fill indicators, slot alignment, and fluid amount display
- rendering fixes for block entity fluids, casting table contents, cast/item transforms, fuel tanks, and several texture/model edge cases
- JEI and Jade runtime compatibility for development and recipe/block inspection

Installation
------------

Use Java 21 and NeoForge for Minecraft 1.21.1.

Download both files from the same [GitHub release](https://github.com/DmitryKlo/TinkersConstruct-1.21.1-Neoforge-fork/releases)
or use the matching pair in this repository:

- [tconstruct-1.21.1-3.11.2-port.1.jar](dist/mods/tconstruct-1.21.1-3.11.2-port.1.jar?raw=true)
- [mantle-1.21.1-1.12.0-port.1.jar](dist/mods/mantle-1.21.1-1.12.0-port.1.jar?raw=true)

Replace **both** older jars, on the server and on each client. Use NeoForge 21.1.218
or newer for Minecraft 1.21.1. [SHA-256 checksums](dist/SHA256SUMS) are provided for the pair.
**Back up existing worlds before upgrading.** Test a copy first, especially if a
smeltery or foundry has more than 255 slots. In `port.0` slot numbers wrapped at
256. When the original position is ambiguous, `port.1` restores stacks in order
to the earliest matching slots and logs a warning. Records it cannot load safely
are preserved in the inventory's `unresolved` tag, not displayed in normal slots.
Check the logs and contents before continuing. The update cannot recreate items
or enchantments already lost in a previous save. Do not downgrade a migrated world.

The bundled `port.1` beta was compiled offline from source with JDK 21, using
local annotation expansion in place of the Lombok processor. It was tested on
NeoForge 21.1.218 with GameTestServer and an integrated client. It is not a
Gradle release build. The checksums refer to these exact binaries.

[Just Enough Items](https://modrinth.com/mod/jei) and [Jade](https://modrinth.com/mod/jade)
are optional integrations. Download them from their official project pages; their binaries are not
redistributed by this repository.

KubeJS integration
------------------

[KubeJS](https://modrinth.com/mod/kubejs) `2101.7.2` or newer and Rhino are optional. When both are
installed, TConstrict loads a KubeJS plugin with custom block builders for complete heating
multiblocks and their components. Install both dependencies on the server and on each client.

Create the blocks in `kubejs/startup_scripts`. The controller front must face away from the hollow
interior:

```javascript
StartupEvents.registry('block', event => {
  event.create('kubejs:bronze_casing', 'tconstrict:furnace_component')
    .displayName('Bronze Furnace Casing')
    .texture('minecraft:block/copper_block')

  event.create('kubejs:bronze_fuel_tank', 'tconstrict:furnace_component')
    .displayName('Bronze Fuel Tank')
    .texture('minecraft:block/cut_copper')
    .tankCapacity(8000)

  event.create('kubejs:bronze_burner', 'tconstrict:furnace_component')
    .displayName('Bronze Burner')
    .texture('minecraft:block/magma')

  event.create('kubejs:bronze_injector', 'tconstrict:furnace_component')
    .displayName('Bronze Injector')
    .texture('minecraft:block/iron_block')

  event.create('kubejs:bronze_controller', 'tconstrict:furnace_controller')
    .displayName('Bronze Furnace')
    .texture('minecraft:block/blast_furnace_front')
    .mode('smeltery')
    .geometry(true, false, false)
    .floor('kubejs:bronze_casing')
    .wall([
      'kubejs:bronze_casing',
      'kubejs:bronze_fuel_tank',
      'kubejs:bronze_burner',
      'kubejs:bronze_injector',
      'tconstruct:seared_drain',
      'tconstruct:seared_chute'
    ])
    .fuelTank(1, 4, 'kubejs:bronze_fuel_tank')
    .burner(1, 4, 'kubejs:bronze_burner')
    .injector(1, 4, 'kubejs:bronze_injector')
    .drain(1, 8, 'tconstruct:seared_drain')
    .itemInput(0, 8, 'tconstruct:seared_chute')
    .burnerEfficiency(0.25)
    .injectorSpeed(0.20)
})
```

Selectors accept block IDs, arrays of IDs, and block tags such as `#tconstruct:smeltery/wall`.
Every role has a minimum and maximum count; use `-1` for no maximum. The generic
`.role('namespace:name', 'wall', minimum, maximum, blocks)` method supports pack-specific roles.
Valid positions are `any`, `floor`, `wall`, `frame`, and `ceiling`.

Built-in structural roles are `casing`, `floor`, `wall`, `frame`, and `ceiling`. Functional roles are:

- `fuelTank`: provides fuel to the controller; a scripted tank needs `.tankCapacity(amount)`
- `fluidTank`: adds `.capacityPerFluidTank(amount)` to molten-fluid capacity per matched block
- `burner`: reduces fuel consumption according to `.burnerEfficiency(value)` per block
- `injector` and `nozzle`: increase melting speed according to `.injectorSpeed(value)` per block
- `drain`, `duct`, `faucet`, `itemInput`, `itemOutput`, `fluidInput`, `fluidOutput`, and `observer`:
  validate placement/counts and preserve the selected block's native behavior

Use native TConstruct drains, ducts, chutes, and faucets when their capabilities are required. A
scripted controller exposes its melting inventory to native chutes and normal NeoForge automation.
All matched role blocks are counted only when they are part of the detected cuboid.

Controller behavior can also be configured with `mode('smeltery'|'foundry')`,
`geometry(hasFloor, hasFrame, hasCeiling)`, `maxHeight`, `innerLimit`, `capacityPerBlock`,
`capacityPerFluidTank`, `slotsPerBlock`, `blocksPerFuel`, and `alloying`.

Ordinary KubeJS recipe events remain available. TConstruct recipe JSON can be supplied directly:

```javascript
ServerEvents.recipes(event => {
  event.custom({
    type: 'tconstruct:melting',
    ingredient: { item: 'minecraft:iron_ingot' },
    result: { amount: 90, fluid: 'tconstruct:molten_iron' },
    temperature: 800,
    time: 57
  }).id('kubejs:melting/iron_ingot')
})
```

To build the installable TConstruct and Mantle port jars:

```bash
./gradlew installModJars
```

The task writes only the two installable port jars to:

```text
build/install/mods
```

JEI, Jade, KubeJS and Rhino are optional and are not copied to the install directory.

Development
-----------

Run the automated GameTest suite:

```bash
./gradlew runGameTestServer
```

Run the same suite with the packaged Mantle and TConstruct jars alone, without the
development source sets, optional mods or a shared game directory:

```bash
./gradlew -PpackagedTests runGameTestServer
```

Run a development client:

```bash
./gradlew runClient
```

Testing feedback
----------------

Please open GitHub issues for crashes, broken mechanics, incorrect recipes, rendering problems, missing translations, server/client desyncs, and other regressions.

Useful issue details:

- Minecraft, NeoForge, Mantle, and mod versions
- client or dedicated server
- crash report or latest.log
- exact reproduction steps
- screenshots or short videos for rendering/UI bugs

License
-------

The original Tinkers' Construct and Mantle code, textures, and other MIT-covered assets remain credited
to SlimeKnights and their contributors. Port modifications are distributed under the same MIT License;
see [LICENSE](LICENSE).

Additional upstream asset and sound attribution is preserved in:

- `modules/tconstruct/src/upstream/resources/main/assets/tconstruct/Credits.txt`
- `modules/tconstruct/src/upstream/resources/main/assets/tconstruct/sounds/_credits.txt`
