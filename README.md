# Ice and Fire CE · EOTP Dragons

Unofficial dragon-only branch **2.2.3-eotp.11** for Minecraft 1.21.1, NeoForge 21.1.265 and Java 21. It retains the `iceandfire` mod ID.

**Use a new save.** Remove the full mod and its incompatible add-ons before testing this branch. Install the same species definitions on the client and server. Removing an ID from an existing world can orphan entities and items.

## Scope

- Fire, ice and lightning dragons, their twelve colors, eggs, growth, food, taming, riding, breeding, corpses and harvesting.
- Dragon horns and crystals, dragon equipment and tools, dragonbone, scale armor, dragonsteel and the three dragonforges.
- The six cave and roost structure definitions, pieces and chest tables remain available for deliberate placement. The build includes no placement sets, placed features or biome modifiers to introduce them naturally. No dragon is supplied automatically to new worlds.
- Other creatures and their content have been removed. Some building materials, ores and lilies are available as blocks for the dragon structures, gear or recipes. There is no automatic ore generation.
- A public hook for block entities that receive actual breath contact. `DragonInHorn.inspect` provides a read-only view of a living stored dragon.
- Industrial dragonsteel, liquid dragon blood and the optional storage, aspect and lumen integrations are built into this fork. See [集成说明与注册名](docs/dragon-integrations-zh.md) for the integration matrix and recipe example.
- All new registry entries belong to the existing iceandfire mod. Use the single fork jar on both sides. Remove the former standalone DragonLink jar before launch. Old prototype storage keys and patterns need fresh encoding under the new namespace.

Check individual IDs when porting add-ons. The dragon branch excludes unrelated creatures, and third-party APIs remain external dependencies.

## Build and verify

Use JDK 21. Set ICEAND_FIRE_DEPS to the Jupiter, Uranus and Ponder jar directory and ICEAND_FIRE_MODS to the mod directory containing 1.21.1 NeoForge JEI, Jade, Rhino, KubeJS, AE2, AE2 JEI Integration, AE2 Crystal Science, LDLib2, Astral Sorcery and NuclearCraft Neohaul. Point ICEAND_FIRE_LINK_LIBS at the Taffy and Yoga jars used by LDLib2. The build compiles optional integrations even if you run without these mods. No separate DragonLink or previous Ice and Fire jar is used as a dependency.

Run ./gradlew build. The check tasks exercise the catalog, equipment, generated resources, AE2 transactions, JEI and an isolated classpath without AE2. These tasks do not start Minecraft. If necessary set -PnativeTestClient to a 1.21.1 vanilla client jar to provide the language and version files for the JVM fixtures. No Minecraft test resources are distributed. The mod is in build/libs/.

For a game install, use NeoForge and the 1.21.1 releases of **Jupiter 2.3.7** and **Uranus 3.0-beta.1**. KubeJS 2101 is optional. Keep add-ons on matching Minecraft and loader versions. JEI, Jade and Ponder integrations activate only when their respective mods are available.

## Define a species

Pick one of the following routes per ID. The registry closes at startup, so fully restart both endpoints to change the catalog. A datapack reload can update recipes and loot after the IDs exist.

### JSON

Put [rime.json](examples/dragon_types/rime.json) in `config/iceandfire/dragon_types/`. Its file name is the ID. The examples directory is outside the resources in the distributed jar.

```json
{
  "id": "rime",
  "base": "ice",
  "name": "Rime",
  "zh_name": "霜",
  "tint": "#93E9FF",
  "piscivore": true,
  "breath": { "color": "#61E8FF", "particle": "minecraft:snowflake" },
  "variants": [
    { "id": "rime_pale", "skin": "white", "formatting": "aqua" }
  ]
}
```

### KubeJS

Put [tempest.js](examples/startup_scripts/tempest.js) in `kubejs/startup_scripts/` when KubeJS is present.

```js
IceAndFireEvents.dragonTypes(event => {
  event.create('tempest')
    .base('lightning')
    .name('Tempest').zhName('风暴')
    .tint('#A3D9FF').piscivore(false)
    .breathColor('#CB94FF')
    .breathParticle('minecraft:dust')
    .variant('storm_cloud', 'electric', 'aqua')
})
```

Species and variant IDs must match `[a-z][a-z0-9_]{0,47}`. Each variant ID must be unique across the entire catalog. Species IDs are unique across JSON and scripts. Each species accepts up to 64 variants. The three shipped types are reserved. See [the built-in definitions](src/main/resources/data/iceandfire/dragon_types) for all skin identifiers.

| Base | Donor skins | Default incubation |
| --- | --- | --- |
| fire | red, green, bronze, gray | Fire |
| ice | blue, white, sapphire, silver | Water and ice |
| lightning | electric, amethyst, copper, black | Rain and open sky |

The base selects the existing entity model, AI, incubation and breath behavior. The actual species determines its breeding group, materials and forge compatibility. New species have distinct scales, scale armor, eggs, blood, flesh, hearts, skulls, summoning crystals, dragonsteel ingots and blocks. Each species also has its own dragonsteel tools, armor, dragon barding and blood-tempered sword. Tint controls the spawn egg and remains available to integrations. Supply resource pack overrides for custom skins. See [中文配置说明](docs/dragon-equipment-zh.md).

The generated client pack aliases donor images without copying them to disk. Override individual files under `assets/iceandfire/textures/entity/rimedragon/`, for example `rime_pale_1.png`, `rime_pale_1_eyes.png`, `rime_pale_1_sleeping.png`, `male_rime_pale.png` or `egg_rime_pale.png`. Stages range from 1 to 5. The generated server pack supplies replaceable tags, forge recipes, block drops and scale crafts. The rime example creates `iceandfire:rime_dragon`, `iceandfire:dragonegg_rime_pale`, `iceandfire:dragonforge_rime_core_disabled` and `iceandfire:dragonsteel_rime_ingot` among other IDs.

### Equipment and forge

Each custom species registers 14 pieces once, independent of its variant count. The five tools and four player armor pieces use its own ingots for crafting and repairs. The four barding pieces use its own steel blocks. Temper a dragonbone sword with its bottled blood and repair it with dragonbone. The base provides the original hit abilities, models and combat stats. Only a complete matching lightning-based set grants lightning immunity. Each variant separately retains its own scale armor.

The standard 3×3×3 forge uses eight dragonbone corner blocks, seventeen same-species bricks, one same-species input on any horizontal face and one matching central core. The generated pack supplies forge crafting recipes and two ordinary processing recipes. A scale plus a glass bottle yields blood at 750 progress, and an iron ingot plus bottled blood yields a steel ingot at 1000 progress. Recipe type, input, core and dragon must agree on the actual species. Custom cores participate in JEI and Ponder when installed. With AE2, each species adds a matching ME core and a network breath key. The ME forge consumes one mB of that species’ breath and one processing tick per point of cookTime. Both forges read the same recipe type.

### Breath visuals

Color and accent particle are independent. Omitting both preserves the native behavior. A color is six hexadecimal digits with an optional leading #. An accent is a registered simple particle ID, or `minecraft:dust` for tinted dust. Other particles requiring extra parameters, and unknown IDs, skip the accent. The native breath remains visible. These options affect continuous breath and projectile effects without changing damage, speed, terrain interaction, breeding or forge eligibility.

Built-ins also allow a visual-only override. Use [fire.json](examples/dragon_types/fire.json) in `config/iceandfire/dragon_types/` or [ice_breath.js](examples/startup_scripts/ice_breath.js) in `kubejs/startup_scripts/`. Choose exactly one declaration per species. Built-in JSON overrides accept only the `breath` object. New species use the definition builder shown above. Restart both sides with matching versions and definitions. The particle stream carries the species ID in this release.

### Java integrations

Read `DragonCatalog.all()` from a low priority NeoForge `NewRegistryEvent` listener or later. The default resources use the lowest pack priority. A block entity may implement `DragonBreathReceiver`, call its static `request` method from server ticks, and award work exclusively on `onBreathContact`. Range checks, visibility and target ownership are shared. Returning false from `wantsBreath` releases an occupied dragon. Rate limit repeated contacts in your receiver.

## Credits

Based on [Ice and Fire Community Edition](https://github.com/IAFEnvoy/IceAndFire-CE/tree/38b449770fead65164ad60f14392742b4d711c2a) by IAFEnvoy, xiaowu, uoay, aelux and contributors, derived from [Ice and Fire](https://github.com/AlexModGuy/Ice_and_Fire) by AlexModGuy and Raptorfarian. Please direct issues about this branch to this fork. See [NOTICE](NOTICE.md), [LICENSE](LICENSE) and [full license texts](LICENSES). Older documents in the history and upstream project notes describe upstream features and may cover content outside this branch.
