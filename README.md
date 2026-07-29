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

Ready-to-install port jars are kept in this repository:

- [tconstruct-1.21.1-3.11.2-port.0.jar](dist/mods/tconstruct-1.21.1-3.11.2-port.0.jar)
- [mantle-1.21.1-1.12.0-port.0.jar](dist/mods/mantle-1.21.1-1.12.0-port.0.jar)

Install both jars from `dist/mods` into a Minecraft 1.21.1 NeoForge `mods` directory.

[Just Enough Items](https://modrinth.com/mod/jei) and [Jade](https://modrinth.com/mod/jade)
are optional integrations. Download them from their official project pages; their binaries are not
redistributed by this repository.

To build the installable TConstruct and Mantle port jars:

```bash
./gradlew installModJars
```

The task writes the current mod jars and configured runtime mod jars to:

```text
build/install/mods
```

JEI and Jade remain development-runtime dependencies and are not copied to the install directory.

Development
-----------

Run the automated GameTest suite:

```bash
./gradlew runGameTestServer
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
