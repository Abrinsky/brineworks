# Brineworks

Standalone hydrology, zero-breakage coastal saltwater extraction, solar evaporation, copper desalination, and salt economy for Minecraft 1.21.1 (NeoForge 21.1.172, Java 21).

Zero hard mod dependencies. Every block and item is craftable with vanilla materials.

## Wave 1 Features (0.1.0)

### 1. Rate-Limited Water Source Regeneration
- Vanilla 2x2 starter wells, swimming pools, hand-bucketing, and cobblestone generators continue to work normally.
- Infinite water source regeneration (`CreateFluidSourceEvent`) is rate-limited by a configurable per-position cooldown (default 60 ticks / 3 seconds) and per-chunk trickle cooldown (default 20 ticks / 1 second).
- Slow hand-bucketing feels natural, while high-speed industrial pumps drain tiny puddles dry and reward real lakes, rain harvesting, or coastal desalination.

### 2. Zero-Breakage Ocean Saltwater
- Oceans remain 100% vanilla `minecraft:water` in worldgen so shaders, Distant Horizons, fish, kelp, and conduits never break.
- Filling an empty bucket from water inside `#minecraft:is_ocean` or `#minecraft:is_beach` biomes yields a **Saltwater Bucket** (`brineworks:saltwater_bucket`).
- Pouring saltwater onto dry land or pits places real `brineworks:saltwater` fluid (sea-teal tint). Pouring it back into an ocean or beach biome merges cleanly into vanilla water, and pouring freshwater into a saltwater pit converts the target block cleanly without runaway flood-fills.
- Sipping a Saltwater Bucket in open air triggers a brief Nausea and Hunger warning.

### 3. Solar Evaporation Pan
- Shallow copper-and-stone tray (`brineworks:evaporation_pan`).
- Pour in saltwater via bucket or fluid automation (`IFluidHandler`).
- Under open sky during clear daytime (faster in warm and dry biomes), saltwater visibly evaporates down into harvestable **Salt** (`brineworks:salt`) crystals.
- Right-click to collect salt, or extract with hoppers (`IItemHandler`).

### 4. Copper Desalination Still
- Place a **Copper Desalination Still** (`brineworks:desalination_still`) over a heat source (lit Campfire, Magma Block, Fire, lit Furnace, or superheated Soul Campfire / Lava).
- Boils `brineworks:saltwater` into purified **Distilled Water** (`brineworks:distilled_water`, extractable via empty bucket or `IFluidHandler`) plus **Salt** byproduct (`IItemHandler`).
- Early-game fallback: smelt, smoke, or campfire-cook a Saltwater Bucket directly into Salt.

### 5. Salt Economy
- **Salt** (`brineworks:salt`) and **Salt Block** (`brineworks:salt_block`, 9x compact storage).
- **Salted Trail Foods**: `brineworks:salted_beef`, `brineworks:salted_pork`, and `brineworks:salted_fish` crafted from cooked meat + Salt for high-saturation trail rations.
- **De-Icing Salt**: Right-click Salt onto Snow Layers, Snow Blocks, or Ice to cleanly melt a 3x3 patch and protect the cleared walkway against refreezing.

### 6. Command and Configuration
- `/brineworks info` reports whether your current biome is saline (Ocean/Beach), the active water source rate-limit cooldown status, and the local solar evaporation sun multiplier.
- Live NeoForge in-game configuration screen backed by `BrineworksConfig`.

## Building and Testing

```bash
./gradlew test build
```
