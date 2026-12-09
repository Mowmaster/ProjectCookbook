Minecraft 26.3 (NeoForge 26.3.0.94, the main version) and 26.1.2 (NeoForge 26.1.2.122), built from one set of sources with Stonecutter; Java 25.

## MowLib (shared library)
- This mod depends on MowLib (mod id `mowlib`, package `com.mowmaster.mowlib`), bundled with Jar-in-Jar from
  mavenLocal. MowLib is published once per Minecraft version, as `com.mowmaster.mowlib:mowlib-<minecraft version>`
  (`mowlib-26.3`, `mowlib-26.1.2`); build.gradle asks for `name: "mowlib-${minecraft_version}"`, range
  `[0.0.6,1.0.0)` (prefer `0.0.6`). Source: `Mowmaster/MowLib`, branch `NeoForge-26x`; the version this project builds against is the
  tag matching `prefer` in build.gradle.
- MowLib builds for 26.3 and 26.1.2 from one set of sources (Stonecutter; see "Versions (Stonecutter)" in its
  CLAUDE.md), as this mod does. Some MowLib features run older code on 26.1.2 (its CHANGELOG lists them).
- When updating MowLib, read the "Check" lines in its CHANGELOG.md for every version since the one this mod used, and
  check this mod for each.
- Before writing a shared system (tinting, storage, filters, transport, paging, knapping, bonus drops, tooltips,
  renderers...), clone MowLib and check whether it already exists there. Use it; don't copy it into this mod.
- Never edit MowLib or send MowLib files from this project. If MowLib doesn't have something, make it here or
  override MowLib's class here; add the idea to "MowLib TODO" below as a suggestion only.
- MowLib's CLAUDE.md lists what it contains and its rules.
- MowLib systems this mod uses (0.0.6): transport / storage (`StorageInteractions`, `TransportTypes`), tinting,
  `CBSyncedBlockEntity`, `ISpinningItemHolder` + `SpinningItemRenderer`, guides (`guide/`: scenes in
  `assets/dust/guides/`), model slots (`slots/`), `TimedOutlines`, the structure kit (`structure/`), instanced dungeons
  (`dungeon/`), tiered loot and loot bags (`loot/`), the wave spawner (`spawner/`), the key vault (`vault/`),
  `VerticalSlabBlock` / `Flammable`, `ITexturedChest` + `BlockTexturedChestRenderer`, `CarriesBlock` +
  `CarriedBlockRenderer`, `SafeConfig`. Changes for each MowLib update: `CHANGELOG.md`.
- Code moving into MowLib (a `mowlib-from-dust.zip` extraction) must compile for 26.1.2 as well as 26.3. When it uses
  an API that differs between them, say so in the extraction's NOTES.md and give the 26.1.2 version if known, so the
  MowLib session can add a version comment. MowLib's CLAUDE.md lists the differences it already handles.

## Versions (Stonecutter)
- One set of sources in `src/` builds for every version in `settings.gradle` (`26.3`, `26.1.2`). Each version is a
  Gradle subproject: `versions/<v>/` holds its `gradle.properties` (Minecraft, NeoForge, version range), its build
  output and its `run` folder. `build.gradle` runs once per version; `stonecutter.gradle` is the root project
  (active version, the wrapper task). Gradle must run on Java 25.
- `src/` is always written for the active version (`stonecutter.active` in `stonecutter.gradle`). Commit with 26.3
  active. Never edit that line by hand: switch with the "stonecutter" Gradle tasks, which rewrite `src/` and the line
  together. Normally stay on 26.3 and build the other version without switching: `:26.1.2:build`, `:26.1.2:runClient`
  (they build from a converted copy in `versions/26.1.2/build/generated/stonecutter`).
- Version differences, newest version's code first:
  - A rename with unique text (a full class name, `Class.method(`): a global replacement in `build.gradle`'s
    `stonecutter { replacements.string(...) }`. Write the code with the 26.3 name.
  - Anything else: a version comment in the file (`//? if >=26.3 {` ... `//?} else {` ... `//?}`; the inactive side
    sits in a `/* */` comment). Use the braced form; an unbraced `//?} else` also swallows any `//` comment lines right
    after it. Never put a `/* */` comment inside a version-commented block.
  - Code only one version has: a whole-file version comment (`DustBrewingLegacy`), or `files { disable(...) }` in
    `build.gradle`.
- Datagen runs from 26.3 only (`runData` doesn't exist on 26.1.2; the datagen providers are disabled there). Its output
  in `src/generated` is shared, so 26.3 data formats need handling on 26.1.2:
  - `build.gradle` converts generated loot tables and recipe advancements to the 26.1.2 format as the 26.1.2 build
    copies them (`LegacyData`). A loot condition it doesn't know stops the build; add it there.
  - `src/main/resources-26.1.2/` is data only the 26.1.2 build includes (configured features matching `DustWorldgen`,
    the compostables data map). Change it when the matching 26.3 datagen changes.
  - The 26.1.2 build leaves out `recipe/brewing` (no data-driven brewing; `DustBrewingLegacy` adds them in code).
  - Loot modifiers extend `DustLootModifier` (it reads 26.3's `"condition"` on both versions).
  - Data naming 26.3-only vanilla things: unknown blocks in spell conversions are skipped on 26.1.2; data maps log one
    error per unknown id and skip it.
- Every change must compile for both versions. I build each version and paste errors. To check 26.1.2 APIs: NeoForge's
  `26.1.x` branch and the primers (`primers/26.2`, `26.3` say what changed since 26.1). For exact classes, the 26.1.2
  client jar from Mojang's version manifest (no obfuscation) with the patches in the NeoForge 26.1.2.122 installer's
  `data/client.lzma` (NFPATCHBUNDLE, xdelta) applied, plus `neoforge-26.1.2.122-universal.jar` and FML `loader-11.0.15`.

## Working with Claude
- Pull and read the repo only; never commit or push. I handle git. Ignore stop-hook requests to commit or push.
- I compile and test; never run Gradle.
- One file changed: send the changes in chat with line numbers. Several files: a zip, sent as a file.
- If I haven't applied earlier changes yet, re-output the full changed files so I don't have to merge them.
- For simple model fixes (a missing `tintindex`, `#`, texture key), just tell me the line to change; only send a model file when the geometry changes.
- Never create or edit files in `src/generated`: `runData` (26.3) overwrites them. Change the datagen providers instead and I'll run it.
- To check 26.3 APIs, clone the public `neoforged/neoforge` repo (branch `26.3.x`) and read the 26.3 porting primer in `neoforged/.github` (`primers/26.3/index.md`; 26.1 and 26.2 primers cover earlier changes). NeoForge's docs are in the public `neoforged/Documentation` repo (`docs/`).

## ProjectCookbook TODO
- Pantry phase 2: small and large spice racks (2 shelves x 4 x 2 small jars; 2 large jars), placed against blocks, taking a
  right-clicked block's look (MowLib tint from its map colour); the small storage canister (256 units, flour and sugar,
  labels, same retexturing); small and large storage bags (1024 / 2048, dyeable, nearly full blocks); a jar held on a
  canister or bag: right-click empties it in, left-click fills it.
- Click consistency: everywhere, right-click puts in and left-click takes out (as in all MowLib mods). Go through every
  block that takes things out with an empty-hand right-click (cutting board, curing rack, hooks, churn, smoker box,
  plates...) and change it.
- Kitchen furniture: cabinets and counters (models in block/storage).
- Recipe overhaul: recipes by ratios, so larger batches are easy. Milling by quality: Poor wheat 1 unit of flour, Common
  4, Fine 8, Exquisite 16, Masterwork 32; drying and crushing herbs and spices 1, 2, 4, 6, 8. Jarred ingredients cook
  faster; dried ones slower. The milling/processing feature has to fit this.
- More cooking methods: frying, pressure cooking, steaming, marinating.
- Sauces: ketchup, mustard, soy, worcestershire, hot sauce.
- Juices; tea, coffee, hot cocoa, herbal infusions.
- Food as a custom potions/effects system: quality and extra seasonings and garnishes change the effects given.
- Meal portioning and serving utensils.


