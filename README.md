# Create: Agroecology

A focused, cozy farming and agriculture addon for **Create** on **NeoForge**—built to make large fields and contraption setups smoother and more rewarding without bloated mechanics or multi-year scope creep.

## Planned Features

* **Combine Harvester:** Contraption header with a spinning reel, neighbor-aware side supports that hide when adjacent harvesters are chained together, directional placement helper arrow support, automatic replanting on mature crops, and surplus drops routed into contraption storage.
* **Agro Sprinkler:** High-reach field sprinkler with a 25–30 block square reach using sampled hydration so wide plots stay watered cleanly.
* **Sowing Packets:** Craftable packets (`1 paper + 1–6` valid plantable items) supporting `3×2` patch hand-sowing and contraption seeding without adding extra seed or berry items.
* **Mechanical Sower:** Contraption-mounted centrifuge sower with filter ports that pulls from **Sowing Packets** or loose tagged plantables to plant `1×3` strips using Option C overshoot (`≥ 1` valid slot plants open spots and consumes up to `3` seeds/charges) and unpacks `< 3` remaining packet seeds into loose contraption inventory.
* **Liquids, Dusters & Compatibility:** **Liquid Fertilizer** (`water + bonemeal`) for crop growth speed, contraption-mounted and handheld dusters, Create wrench and goggle integration, and optional soft compatibility with *Farmer's Delight*—including **Liquid Enricher** (`water + mushroom + bonemeal`) for Rich Soil hooks when *Farmer's Delight* is loaded.

## Status
This mod is in **early alpha/beta development**. Core mechanics and quality-of-life features are already in place, while remaining features, edge-case tests, and polish are actively rolling out. Expect rough edges and frequent updates.

## Building From Source
1. Clone the repository and open it in your IDE (such as IntelliJ IDEA).
2. Run a build from the project root:
   ```bash
   sh gradlew build
