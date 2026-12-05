# Vending Machine Mod — Fabric 26.2 port

## Ported features and verification map

| Original feature | Fabric 26.2 implementation | Verification |
| --- | --- | --- |
| Two-block facing machine | `VendingMachineBlock`, lower-half block entity and upper-half state | `machinePlacementOwnerStockSaleAndPersistence`; client screenshot `vending-machine-world-block` |
| Machine, admin tool and vendor coin | Fabric registry registration with registry keys; original creative tabs | `clean build`, server boot, jar audit |
| 9 sales, separate product and price templates with adjustable quantities | Original config inventory and owner sales tab retained; menu buttons send vanilla container-button packets | `machinePlacementOwnerStockSaleAndPersistence`; screenshots `vending-machine-admin-sales`, `vending-machine-config` |
| Owner/admin access | Owner and level-2 operator access, with Fabric's server-side pre-break callback | `machineBreakRespectsOwnerAndLevelTwoOperator` |
| Customer checkout | Validates configured product/payment, buyer funds, stock, output capacity and cashbox capacity before transferring payment and product | `machinePlacementOwnerStockSaleAndPersistence`; real Buy button and server inventory assertions in `VendingMachineClientTests` |
| Stock, output and cashbox inventories | Fixed-slot Fabric-native handler with menu `Slot` bridge; no NeoForge dependencies | `largeStacksSurviveSaveAndPacking` and the admin screenshots |
| Automation | Fabric Transfer API on both machine halves. Inserts accept configured products up to the stock limit, and snapshots restore stock when a transaction aborts. Extraction is blocked. | `automationOnlyFillsConfiguredStock`, `hopperAboveUpperHalfOnlyInsertsSaleItems`, `nestedAutomationRollbackRestoresAllStock` |
| Admin stock, sales, cashbox and display tabs; separate config/settings screens | Fabric extended menu types with block position opening data and registered screens | Client screenshots `vending-machine-admin-stock`, `vending-machine-admin-sales`, `vending-machine-admin-cashbox`, `vending-machine-admin-display`, `vending-machine-settings`, `vending-machine-config` |
| Sale product render and sign overlay | 26.2 block-entity render-state pipeline with full-bright sale items and sign geometry | Screenshots `vending-machine-world-block` and `vending-machine-sign-3` through `vending-machine-sign-6` |
| Machine owner, sign and inventories in world saves and when moved as an item | Each populated slot stores a separate integer count and a count-1 stack with its components. Older 26.2 entries still load using the count inside the stack. Packed items carry the same data in `TypedEntityData`. | `machinePlacementOwnerStockSaleAndPersistence`, `largeStacksSurviveSaveAndPacking`, `legacyInventoryAndPartialDataStillLoad`, and the integrated world reopen in `VendingMachineClientTests` |
| Client display of owner, sale config and inventory state | Block updates use the same slot format as saves. Vanilla menu packets encode item counts as VarInts. | Client GameTest checks 1024 stock and 999 price on open, followed by 1022 stock after purchase |
| Crafting recipes and recipe advancements | Original recipes retained in 26.2 `data/vendingmachine/recipe` directory; 26.2 ingredient strings and recipe categories used | `allCraftingRecipesProduceTheirItems` matches and assembles each of the three recipes |
| Taking items out of large stock and cashbox slots | The admin menu hands out at most one vanilla stack per pickup, throw or hotbar swap (matching the original handler's per-extract cap). Swapping into an occupied hotbar slot is refused while the machine slot holds more than one stack. | `adminTakesAtMostOneVanillaStackFromLargeSlots` |
| Breaking a stocked machine | Player-break hook packs owner and inventory data into one dropped machine item; lower and upper block halves are removed together | `breakingMachineDropsPackedContents` checks one packed item and restores its four stock items |

## Deviations and known gaps

- A saved stock limit is clamped to 1–3640 when loaded. Values below 64 still load as in the original; the cap keeps the per-sale stock count synced to the customer screen inside 16 bits (`loadedStockLimitIsClamped`).
- The original repository includes image assets for only three of its seven selectable sign presets. Presets 0–2 use the upstream ingots, food and tools images. Presets 3–6 reuse those existing images (ores → ingots, blocks → food, magic → tools, general → ingots) to avoid missing textures. The selected preset itself still persists and synchronizes.
- The upstream `README.md` mentions JEI support, but the checked-in project has no JEI integration code or runtime dependency; none was added.
- Gameplay opens the tabbed admin screen. The standalone config and settings screens are reachable through registered menus, which the client GameTest opens from its server fixture.
- The break protection test uses mock server players. A second remote player was not tested.
- The original item tooltip and sales messages remain plain English, consistent with the upstream implementation. The supplied `examplemod` language file was removed.

## Runtime requirements

- Minecraft 26.2
- Fabric Loader 0.19.3 or newer
- Fabric API 0.156.0+26.2
- Java 25 or newer

No additional runtime mod is required.

## Build and test commands

```sh
export JAVA_HOME=/home/naki/.local/opt/android-studio/jbr
flock /tmp/mcmods-game.lock ./gradlew clean build --offline
ALSOFT_DRIVERS=null flock /tmp/mcmods-game.lock xvfb-run -a ./gradlew runClientGameTest --offline
```

`clean build` runs the server GameTests in `src/gametest/java/com/robby/vendingmachine/test/VendingMachineGameTests.java`. `VendingMachineClientTests` opens the customer and admin screens by using the machine. It buys with the customer screen button, changes the sign with the admin screen button, and verifies the stock, cashbox, prices, output and sign after closing and reopening the world.

The client GameTest writes screenshots to `build/run/clientGameTest/screenshots/`. Captures cover the machine in-world, the customer screen, all four admin tabs, sign presets 3–6 in-world, and the standalone settings and configuration screens.

## Credit

Original mod by gatiger. MIT License; upstream copyright and permission notice are retained in `LICENSE`.
