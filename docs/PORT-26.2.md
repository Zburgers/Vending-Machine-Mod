# Vending Machine Mod — Fabric 26.2 port

## Ported features and verification map

| Original feature | Fabric 26.2 implementation | Verification |
| --- | --- | --- |
| Two-block facing machine | `VendingMachineBlock`, lower-half block entity and upper-half state | `machinePlacementOwnerStockSaleAndPersistence`; client screenshot `vending-machine-world-block` |
| Machine, admin tool and vendor coin | Fabric registry registration with registry keys; original creative tabs | `clean build`, server boot, jar audit |
| 9 sales, separate product and price templates with adjustable quantities | Original config inventory and owner sales tab retained; menu click buttons use vanilla container-button networking | `machinePlacementOwnerStockSaleAndPersistence`; screenshots `vending-machine-admin-sales`, `vending-machine-config` |
| Owner/admin access | Owner UUID/name retained; owner and command-admin checks retained; Fabric attack-block callback protects break attempts | `machinePlacementOwnerStockSaleAndPersistence`; manual unauthorized-player break check not run |
| Customer checkout | Validates configured product/payment, buyer funds, stock, output capacity and cashbox capacity before transferring payment and product | `machinePlacementOwnerStockSaleAndPersistence`; client screen exercise in `VendingMachineClientTests` |
| Stock, output and cashbox inventories | Fixed-slot Fabric-native handler with menu `Slot` bridge; no NeoForge dependencies | Purchase GameTest and admin screenshots |
| Automation | Fabric Transfer API `ItemStorage.SIDED`; only configured products may be inserted; extraction is blocked | `automationOnlyFillsConfiguredStock` |
| Admin stock, sales, cashbox and display tabs; separate config/settings screens | Fabric extended menu types with BlockPos opening data and registered Fabric screens | Client screenshots: `vending-machine-admin-stock`, `vending-machine-admin-sales`, `vending-machine-admin-cashbox`, `vending-machine-settings`, `vending-machine-config` |
| Sale product render and sign overlay | 26.2 block-entity render-state extraction and submit pipeline, with item states and custom sign geometry | `vending-machine-world-block` screenshot |
| Machine owner, sign and inventories in world saves and when moved as an item | `ValueInput`/`ValueOutput` block-entity serialization plus `TypedEntityData` for the item form | `machinePlacementOwnerStockSaleAndPersistence` checks `saveWithFullMetadata`/`BlockEntity.loadStatic` and the packed-item round trip |
| Client display of owner, sale config and inventory state | Block entity `getUpdatePacket` and `getUpdateTag` serialize the custom ValueInput/ValueOutput data, sent through block updates | Client GameTest sale slots show the diamond and coin; checkout state reaches the customer UI |
| Crafting recipes and recipe advancements | Original recipes retained in 26.2 `data/vendingmachine/recipe` directory; 26.2 ingredient strings and recipe categories used | `allCraftingRecipesProduceTheirItems` matches and assembles each of the three recipes |
| Breaking a stocked machine | Player-break hook packs owner and inventory data into one dropped machine item; lower and upper block halves are removed together | `breakingMachineDropsPackedContents` checks one packed item and restores its four stock items |

## Deviations and known gaps

- The original repository includes image assets for only three of its seven selectable sign presets. Presets 0–2 use the upstream ingots, food and tools images. Presets 3–6 reuse those existing images (ores → ingots, blocks → food, magic → tools, general → ingots) to avoid missing textures. The selected preset itself still persists and synchronizes.
- The upstream `README.md` mentions JEI support, but the checked-in project has no JEI integration code or runtime dependency; none was added.
- Block-entity serialized save/load and packed-machine data round-trip in GameTests. A save/close/reopen of the integrated-server world has not yet been verified.
- The unauthorized player break denial is wired through Fabric's attack-block callback, but a second-player multiplayer test has not been run.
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
./gradlew clean build --console plain
flock /tmp/mcmods-game.lock ./gradlew runGameTest --console plain
ALSOFT_DRIVERS=null timeout 600 flock /tmp/mcmods-game.lock xvfb-run -a ./gradlew runClientGameTest --console plain
```

Server GameTests are in `src/gametest/java/com/robby/vendingmachine/test/VendingMachineGameTests.java`: `allCraftingRecipesProduceTheirItems`, `breakingMachineDropsPackedContents`, `machinePlacementOwnerStockSaleAndPersistence`, and `automationOnlyFillsConfiguredStock`. Client singleplayer GUI and screenshot tests are in `src/gametest/java/com/robby/vendingmachine/test/VendingMachineClientTests.java`.

Client screenshots are saved under `run/screenshots/`: `0000_vending-machine-world-block.png`, `0001_vending-machine-customer.png`, `0002_vending-machine-admin-stock.png`, `0003_vending-machine-admin-sales.png`, `0004_vending-machine-admin-cashbox.png`, `0005_vending-machine-settings.png`, and `0006_vending-machine-config.png`.

## Credit

Original mod by gatiger. MIT License; upstream copyright and permission notice are retained in `LICENSE`.
