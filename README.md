# IE Assembler Automation for AE2

Minecraft 1.12.2 Forge integration for Immersive Engineering blueprint assemblers and Applied Energistics 2 rv6.

## Development target

- Minecraft `1.12.2`
- Forge `14.23.5.2860`
- Immersive Engineering `0.12-98`
- Applied Energistics 2 `rv6-stable-7`
- Java 8 bytecode

The project uses local jars under `libs/` for the two mod APIs. These files are not packaged as dependencies and are ignored by Git.

## Current implementation

The server scans IE's blueprint registry and exposes a shared catalog through a portable blueprint terminal. The terminal provides paginated recipe browsing, input/output tooltips, refresh and blank-pattern encoding. Right-click the assembler interface to manage its nine pattern slots. Configuration requires AE2 BUILD permission.

Place the interface directly against the assembler's rear item input port. Connect it to a powered AE2 network with a channel. Place encoded patterns in the interface and extract finished products through the assembler's normal output port using external transport.

Patterns are AE2 processing patterns with exact NBT-bearing inputs. Each accepted push can supply a whole number of recipe operations. Duplicate materials are combined before batch validation. Every material must specify the same batch count, with no extra items. Input stacks can be distributed across AE2's supplied grid. Input staging is atomic against the assembler's 18 internal input slots. A conservative capacity preflight reserves space for the staged inputs and the entire batch's products and container returns. The integration uses a runtime blueprint bridge and registers no crafting-table recipes.

IE 0.12-98 performs assembler crafting immediately on its 16-tick update cadence. A persisted counter is recorded when IE commits ingredient consumption. Completion also waits for secondary outputs to reach extractable slots. Active recipe selection and operation limits are restored after loading.

Active tasks persist their owning interface position. Bridge execution pauses while the owner chunk is unloaded. Recovery checks the owner before rebinding the recipe. Energy preflight uses IE's configured assembler consumption. Completed operations retain their lock while secondary outputs are blocked. Breaking the interface drops its stored patterns.

Run `gradlew.bat --no-daemon clean build` with the Java 8 installation configured in `gradle.properties`.

Development runs apply the access rules supplied by IE 0.12-98 through `config/immersiveengineering_at.cfg`. Classes and resources share an output directory so FML 1.12 can discover the mod's assets. The published jar relies on IE's own access transformer.

The legacy `mergetool 0.2.3.2` injects a `Side` enum containing `BUKKIT` into its merged Minecraft cache. Forge 2860 initializes network maps for `CLIENT` and `SERVER` only, so that injected enum causes `NetworkRegistry.newChannel` to fail. This workstation's merged caches were repaired with the `Side.class` from the official Forge 2860 jar, and the derived project cache was regenerated. Backups were retained. Regenerating the legacy merge cache can reintroduce the problem.

## Current limits and verification

- The build and reobfuscation pass. The build check includes ten dependency-free batch quantity checks. The development client has completed loading all seven mods and indexed 15 IE blueprint recipes. End-to-end crafting, terminal/interface GUI interactions and dedicated-server execution remain unverified.
- The terminal catalog is server-wide. Players consume their own blank patterns. It has no search or category filter yet.
- A machine accepts one active batch at a time and executes its operations at IE's native cadence. Multiple machines can operate independently. AE2 may still deliver single-operation pushes. Concurrent execution across the three modes remains unfinished.
- Fluid inputs use filled item containers. Exact draining produces the remaining container, including partially filled containers. Unsupported exact-drain containers and recipes with fluid outputs are excluded from the catalog.
- Automatic substitution is disabled so declared container returns agree with supplied items. Tools and catalysts are handled only when their item container behavior expresses the return.
- Recipes exceeding nine input types or native inventory limits are excluded. NBT variants that IE's item/metadata-only output merging would combine are also excluded.
- A failed preflight leaves AE2's materials untouched. After an accepted push, timeout stops further bridge operations and retains unconsumed materials in the assembler for recovery. Automatic return to ME storage remains unfinished.
- The completion counter confirms IE's committed craft. It does not independently audit quantities after downstream extraction.

## Planned packages

```text
com.example.ieaeassembler
├── registry       Forge item/block registration
├── pattern        AE2 rv6 pattern item and details
├── recipe         IE blueprint registry scanner and stable recipe keys
├── assembler      IE master lookup and version adapter
├── machine        interface tile, task state machine, rollback
└── terminal       containers, client screens and catalog synchronization
```

## 1.12.2 API decisions

AE2 rv6 uses `ICraftingPatternDetails` and `ICraftingProvider.provideCrafting`. The provider receives a crafting medium and must accept the pattern through `ICraftingMedium.pushPattern`. High-version `pushPattern` APIs are not used.

IE 0.12-98 exposes blueprint recipes through `BlueprintCraftingRecipe.recipeList` and assembler input conversion through `AssemblerHandler`. Version-specific inventory access and runtime bridge selection are isolated in the assembler package.
