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

The `port.1` jars were built together with the Gradle wrapper and JDK 21.
The development and packaged GameTest runs each passed 135 required tests on
NeoForge 21.1.218. The release assets and this revision's `dist/mods` directory
contain the same two jars.

[Just Enough Items](https://modrinth.com/mod/jei) and [Jade](https://modrinth.com/mod/jade)
are optional integrations. Download them from their official project pages; their binaries are not
redistributed by this repository.

KubeJS integration
------------------

**[Руководство по KubeJS на русском](docs/kubejs.rst)** · [Working furnace example](examples/kubejs) · [Optional recipe changes](examples/optional/metal_recipes.js)

Starting with `port.1`, TConstruct includes an optional plugin for [KubeJS](https://modrinth.com/mod/kubejs)
`2101.7.2` or later and [Rhino](https://modrinth.com/mod/rhino). No separate connector is needed.
Install compatible versions on the server and each client. Keep block definitions identical and
restart both sides after changing them.

The plugin registers three block builders:

- `tconstruct:furnace_component`: a structural block, or a real tank with `.tankCapacity(mB)`.
- `tconstruct:furnace_controller`: a heating multiblock with configurable geometry, role counts,
  fuel, capacity, speed and alloying. The role constants are named `TConstrictFurnaceRoles`.
- `tconstruct:process_controller`: a non-heating controller that requires a Java addon's registered
  process provider. The port does not include a provider.

For example, this `kubejs/startup_scripts` script adds a controller that uses the default foundry
block tags and disables alloying. The controller faces away from the hollow interior.

```javascript
StartupEvents.registry('block', event => {
  event.create('kubejs:foundry', 'tconstruct:furnace_controller')
    .texture('minecraft:block/furnace_front')
    .mode('foundry')
    .alloying(false)
})
```

For a playable example, merge [examples/kubejs](examples/kubejs) into your instance's `kubejs`
directory. It adds [six blocks](examples/kubejs/startup_scripts/bronze_furnace.js) and
[their crafting recipes](examples/kubejs/server_scripts/bronze_crafting.js). The
[separate recipe example](examples/optional/metal_recipes.js) replaces five recipes **globally**
using `ServerEvents.recipes`, `event.remove` and `event.custom`. It is not required for the furnace.
Use `/reload` for recipe changes.

**Furnace roles.** Define roles on the controller, not the component. Use block IDs, block tags
such as `#tconstruct:smeltery/wall`, or arrays of either. A call to
`.role('mypack:vent', 'wall', 1, 2, 'minecraft:iron_bars')` requires one or two walls made
of iron bars. Positions are `any`, `floor`, `wall`, `frame` and `ceiling`. Use `-1` for no maximum.
Repeating a role ID replaces its rule. A block counts toward every matching rule.

| Controller methods | Effect |
| --- | --- |
| `casing`, `floor`, `wall`, `frame`, `ceiling` | Allow blocks in the shell. Use `geometry` to require the floor, frame or ceiling. |
| `fuelTank` | Supplies fuel from a real fluid handler. |
| `fluidTank` | Increases the controller's molten capacity by `capacityPerFluidTank` per match. |
| `burner` | Reduces fuel use with `burnerEfficiency`. |
| `injector`, `nozzle` | Increase heating speed with `injectorSpeed`. |
| `drain`, `duct`, `faucet`, `itemInput`, `itemOutput`, `fluidInput`, `fluidOutput`, `observer` | Check placement and counts only. Use native parts for actual transfer or sensing. |

Building the mods
-----------------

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
