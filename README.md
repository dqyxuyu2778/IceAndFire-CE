# Ice and Fire CE · EOTP Dragons

Unofficial dragon-only branch for Minecraft 1.21.1, NeoForge 21.1.265 and Java 21. It retains the `iceandfire` mod ID.

**Use a new save.** Remove the full mod and its incompatible add-ons before testing this branch. Install the same species definitions on the client and server. Removing an ID from an existing world can orphan entities and items.

## Scope

- Fire, ice and lightning dragons, their twelve colors, eggs, growth, food, taming, riding, breeding, corpses and harvesting.
- Dragon horns and crystals, dragon equipment and tools, dragonbone, scale armor, dragonsteel and the three dragonforges.
- The six cave and roost structure definitions, pieces and chest tables remain available for deliberate placement. The build includes no placement sets, placed features or biome modifiers to introduce them naturally. No dragon is supplied automatically to new worlds.
- Other creatures and their content have been removed. Some building materials, ores and lilies are available as blocks for the dragon structures, gear or recipes. There is no automatic ore generation.
- A public hook for block entities that receive actual breath contact. `DragonInHorn.inspect` provides a read-only view of a living stored dragon.

The branch does not ship a modpack, a network storage system or machine add-ons. Compatibility packs must check individual IDs, because mod presence alone no longer guarantees every creature from upstream exists.

## Build and verify

Use `./gradlew build` on a JDK 21 installation. The build resolves Jupiter and Uranus, compiles the isolated regression sources, and runs the catalog and generated resource assertions without starting a game. The output is in `build/libs/`. A local development build can instead point `ICEAND_FIRE_DEPS` to Jupiter, Uranus and Ponder jars, and `ICEAND_FIRE_MODS` to a compatible set of JEI, Jade, Rhino and KubeJS jars.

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
    .variant('storm_cloud', 'electric', 'aqua')
})
```

Species and variant IDs must match `[a-z][a-z0-9_]{0,47}`. Each variant ID must be unique across the entire catalog. Species IDs are unique across JSON and scripts. Each species accepts up to 64 variants. The three shipped types are reserved. See [the built-in definitions](src/main/resources/data/iceandfire/dragon_types) for all skin identifiers.

| Base | Donor skins | Default incubation |
| --- | --- | --- |
| fire | red, green, bronze, gray | Fire |
| ice | blue, white, sapphire, silver | Water and ice |
| lightning | electric, amethyst, copper, black | Rain and open sky |

The base selects the existing entity model, AI, incubation and breath behavior. The actual species determines its breeding group, materials and forge compatibility. New species have distinct scales, scale armor, eggs, blood, flesh, hearts, skulls, summoning crystals, dragonsteel ingots and blocks. The fork retains the original dragonsteel tools and armor sets. Extra species do not duplicate these tool sets. Tint controls the spawn egg and is exposed to integrations. It does not recolor the entity skin.

The generated client pack aliases donor images without copying them to disk. Override individual files under `assets/iceandfire/textures/entity/rimedragon/`, for example `rime_pale_1.png`, `rime_pale_1_eyes.png`, `rime_pale_1_sleeping.png`, `male_rime_pale.png` or `egg_rime_pale.png`. Stages range from 1 to 5. The generated server pack supplies replaceable tags, forge recipes, block drops and scale crafts. The rime example creates `iceandfire:rime_dragon`, `iceandfire:dragonegg_rime_pale`, `iceandfire:dragonforge_rime_core_disabled` and `iceandfire:dragonsteel_rime_ingot` among other IDs.

### Java integrations

Read `DragonCatalog.all()` from a low priority NeoForge `NewRegistryEvent` listener or later. The default resources use the lowest pack priority. A block entity may implement `DragonBreathReceiver`, call its static `request` method from server ticks, and award work exclusively on `onBreathContact`. Range checks, visibility and target ownership are shared. Returning false from `wantsBreath` releases an occupied dragon. Rate limit repeated contacts in your receiver.

## Credits

Based on [Ice and Fire Community Edition](https://github.com/IAFEnvoy/IceAndFire-CE/tree/38b449770fead65164ad60f14392742b4d711c2a) by IAFEnvoy, xiaowu, uoay, aelux and contributors, derived from [Ice and Fire](https://github.com/AlexModGuy/Ice_and_Fire) by AlexModGuy and Raptorfarian. Please direct issues about this branch to this fork. See [NOTICE](NOTICE.md), [LICENSE](LICENSE) and [full license texts](LICENSES). Older documents in the history and upstream project notes describe upstream features and may cover content outside this branch.
