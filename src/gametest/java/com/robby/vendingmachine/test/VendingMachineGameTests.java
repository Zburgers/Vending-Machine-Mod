package com.robby.vendingmachine.test;

import com.mojang.authlib.GameProfile;
import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import com.robby.vendingmachine.menu.VendingMachineAdminMenu;
import com.robby.vendingmachine.registry.ModBlocks;
import com.robby.vendingmachine.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.ArrayList;
import java.util.UUID;

public final class VendingMachineGameTests {
    @GameTest
    public void allCraftingRecipesProduceTheirItems(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = level.recipeAccess();

        var tool = recipes.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, java.util.List.of(
                ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.REDSTONE), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY)), level);
        var machine = recipes.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, java.util.List.of(
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GLASS), new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.CHEST), new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE), new ItemStack(Items.IRON_INGOT))), level);
        var coin = recipes.getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, java.util.List.of(
                ItemStack.EMPTY, new ItemStack(Items.GOLD_NUGGET), ItemStack.EMPTY,
                new ItemStack(Items.GOLD_NUGGET), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.GOLD_NUGGET),
                ItemStack.EMPTY, new ItemStack(Items.GOLD_NUGGET), ItemStack.EMPTY)), level);

        if (tool.isEmpty() || !tool.get().value().assemble(CraftingInput.of(3, 3, java.util.List.of(
                ItemStack.EMPTY, new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.REDSTONE), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY))).is(ModItems.ADMIN_TOOL)) {
            helper.fail("Admin tool recipe should craft"); return;
        }
        if (machine.isEmpty() || !machine.get().value().assemble(CraftingInput.of(3, 3, java.util.List.of(
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GLASS), new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.CHEST), new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.REDSTONE), new ItemStack(Items.IRON_INGOT)))).is(ModBlocks.VENDING_MACHINE_ITEM)) {
            helper.fail("Vending machine recipe should craft"); return;
        }
        if (coin.isEmpty() || coin.get().value().assemble(CraftingInput.of(3, 3, java.util.List.of(
                ItemStack.EMPTY, new ItemStack(Items.GOLD_NUGGET), ItemStack.EMPTY,
                new ItemStack(Items.GOLD_NUGGET), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.GOLD_NUGGET),
                ItemStack.EMPTY, new ItemStack(Items.GOLD_NUGGET), ItemStack.EMPTY))).getCount() != 8) {
            helper.fail("Vendor coin recipe should craft eight coins"); return;
        }
        helper.succeed();
    }

    @GameTest
    public void breakingMachineDropsPackedContents(GameTestHelper helper) {
        BlockPos lower = new BlockPos(2, 2, 2);
        helper.setBlock(lower.below(), Blocks.STONE);
        helper.setBlock(lower.above(), Blocks.AIR);
        helper.placeBlock(lower, ModBlocks.VENDING_MACHINE, Direction.NORTH);
        BlockState lowerState = helper.getBlockState(lower);
        var machine = (VendingMachineBlockEntity) helper.getBlockEntity(lower, VendingMachineBlockEntity.class);
        var owner = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        machine.setOwner(owner);
        machine.getStockInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 4));

        BlockPos worldPos = helper.absolutePos(lower);
        ModBlocks.VENDING_MACHINE.playerWillDestroy(helper.getLevel(), worldPos, lowerState, owner);
        helper.getLevel().destroyBlock(worldPos, false, owner);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(lower)).inflate(2.0), item -> item.getItem().is(ModBlocks.VENDING_MACHINE_ITEM));
        if (drops.size() != 1) {
            helper.fail("Breaking the machine should drop exactly one packed machine"); return;
        }
        machine.loadFromItemStack(drops.getFirst().getItem(), helper.getLevel().registryAccess());
        if (machine.getStockInventory().getStackInSlot(0).getCount() != 4) {
            helper.fail("Packed machine drop should retain its stock"); return;
        }
        helper.succeed();
    }

    @GameTest
    public void machinePlacementOwnerStockSaleAndPersistence(GameTestHelper helper) {
        BlockPos lower = new BlockPos(2, 2, 2);
        helper.setBlock(lower.below(), Blocks.STONE);
        BlockState lowerState = ModBlocks.VENDING_MACHINE.defaultBlockState()
                .setValue(VendingMachineBlock.FACING, Direction.SOUTH)
                .setValue(VendingMachineBlock.HALF, DoubleBlockHalf.LOWER);
        helper.setBlock(lower, lowerState);
        helper.setBlock(lower.above(), lowerState.setValue(VendingMachineBlock.HALF, DoubleBlockHalf.UPPER));
        if (!(helper.getBlockEntity(lower, VendingMachineBlockEntity.class) instanceof VendingMachineBlockEntity machine)) { helper.fail("Missing vending machine block entity"); return; }
        var owner = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        machine.setOwner(owner);
        if (!machine.hasOwner() || !machine.getOwnerUuid().equals(owner.getUUID()) || !machine.canPlayerAdmin(owner)) { helper.fail("Ownership should work"); return; }
        machine.getConfigInventory().setStackInSlot(VendingMachineBlockEntity.getSellConfigSlot(0), new ItemStack(Items.DIAMOND, 3));
        machine.getConfigInventory().setStackInSlot(VendingMachineBlockEntity.getPriceConfigSlot(0), new ItemStack(ModItems.VENDOR_COIN, 2));
        machine.getStockInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 6));
        owner.getInventory().setItem(0, new ItemStack(ModItems.VENDOR_COIN, 4));
        if (!machine.tryBuyConfiguredItem(owner, 0)) { helper.fail("Configured purchase should succeed"); return; }
        if (owner.getInventory().getItem(0).getCount() != 2 || machine.getStockInventory().getStackInSlot(0).getCount() != 3
                || machine.getOutputInventory().getStackInSlot(0).getCount() != 3 || machine.getCashboxInventory().getStackInSlot(0).getCount() != 2
                || machine.getConfiguredSaleStockCount(0) != 3) { helper.fail("Purchase should correctly transfer payment and product"); return; }
        machine.setSignPreset(6);
        var savedBlockEntity = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        var restoredBlockEntity = (VendingMachineBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                lower, lowerState, savedBlockEntity, helper.getLevel().registryAccess());
        if (restoredBlockEntity == null || restoredBlockEntity.getStockInventory().getStackInSlot(0).getCount() != 3
                || restoredBlockEntity.getOutputInventory().getStackInSlot(0).getCount() != 3
                || restoredBlockEntity.getCashboxInventory().getStackInSlot(0).getCount() != 2
                || restoredBlockEntity.getConfiguredSellStack(0).getCount() != 3
                || restoredBlockEntity.getConfiguredPriceStack(0).getCount() != 2
                || restoredBlockEntity.getSignPreset() != 6 || !owner.getUUID().equals(restoredBlockEntity.getOwnerUuid())) {
            helper.fail("Block entity save/load must preserve owner, sales, sign, and all inventories"); return;
        }
        ItemStack packed = new ItemStack(ModBlocks.VENDING_MACHINE_ITEM);
        machine.saveToItemStack(packed, helper.getLevel().registryAccess());
        BlockPos copyPos = new BlockPos(5, 2, 2);
        helper.setBlock(copyPos.below(), Blocks.STONE);
        helper.setBlock(copyPos, lowerState);
        VendingMachineBlockEntity copied = (VendingMachineBlockEntity) helper.getBlockEntity(copyPos, VendingMachineBlockEntity.class);
        copied.loadFromItemStack(packed, helper.getLevel().registryAccess());
        if (copied.getStockInventory().getStackInSlot(0).getCount() != 3 || copied.getOutputInventory().getStackInSlot(0).getCount() != 3
                || copied.getCashboxInventory().getStackInSlot(0).getCount() != 2 || copied.getConfiguredSellStack(0).getCount() != 3
                || copied.getConfiguredPriceStack(0).getCount() != 2 || copied.getSignPreset() != 6 || !owner.getUUID().equals(copied.getOwnerUuid())) {
            helper.fail("Packed machine item must preserve owner, sales, sign, and all inventories"); return;
        }
        helper.succeed();
    }

    @GameTest
    public void automationOnlyFillsConfiguredStock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, ModBlocks.VENDING_MACHINE.defaultBlockState());
        VendingMachineBlockEntity machine = (VendingMachineBlockEntity) helper.getBlockEntity(pos, VendingMachineBlockEntity.class);
        machine.getConfigInventory().setStackInSlot(VendingMachineBlockEntity.getSellConfigSlot(0), new ItemStack(Items.IRON_INGOT));
        try (var transaction = Transaction.openOuter()) {
            long moved = machine.getAutomationStorage().insert(ItemVariant.of(Items.IRON_INGOT), 8, transaction);
            if (moved != 8) { helper.fail("Automation should insert configured stock"); return; }
            transaction.commit();
        }
        if (machine.getStockInventory().getStackInSlot(0).getCount() != 8) { helper.fail("Automation stock count mismatch"); return; }
        try (var transaction = Transaction.openOuter()) {
            long rejected = machine.getAutomationStorage().insert(ItemVariant.of(Items.GOLD_INGOT), 1, transaction);
            if (rejected != 0) { helper.fail("Automation should reject unconfigured stock"); return; }
            transaction.commit();
        }
        helper.succeed();
    }

    @GameTest
    public void largeStacksSurviveSaveAndPacking(GameTestHelper helper) {
        BlockPos lower = new BlockPos(2, 2, 2);
        var machine = placeMachine(helper, lower);
        var registries = helper.getLevel().registryAccess();
        var sample = new ItemStack(Items.DIAMOND);
        sample.set(DataComponents.CUSTOM_NAME, Component.literal("Named stock"));
        int[] counts = {100, 999, 1024};
        for (int slot = 0; slot < counts.length; slot++) {
            machine.getStockInventory().setStackInSlot(slot, sample.copyWithCount(counts[slot]));
            machine.getCashboxInventory().setStackInSlot(slot, new ItemStack(ModItems.VENDOR_COIN, counts[slot]));
        }
        machine.getConfigInventory().setStackInSlot(0, sample.copyWithCount(100));
        machine.getConfigInventory().setStackInSlot(1, new ItemStack(ModItems.VENDOR_COIN, 999));

        var saved = machine.saveWithFullMetadata(registries);
        var restored = (VendingMachineBlockEntity) BlockEntity.loadStatic(
                machine.getBlockPos(), machine.getBlockState(), saved, registries);
        helper.assertTrue(restored != null, "The saved machine must load");
        assertLargeStacks(helper, restored, sample, counts);

        ItemStack packed = new ItemStack(ModBlocks.VENDING_MACHINE_ITEM);
        machine.saveToItemStack(packed, registries);
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ItemStack restoredItem = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, packed).getOrThrow()).getOrThrow();
        var unpacked = placeMachine(helper, lower.offset(3, 0, 0));
        unpacked.loadFromItemStack(restoredItem, registries);
        assertLargeStacks(helper, unpacked, sample, counts);
        helper.succeed();
    }

    @GameTest
    public void legacyInventoryAndPartialDataStillLoad(GameTestHelper helper) {
        var machine = placeMachine(helper, new BlockPos(2, 2, 2));
        var owner = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        machine.setOwner(owner);
        machine.setSignPreset(4);
        machine.getCashboxInventory().setStackInSlot(0, new ItemStack(ModItems.VENDOR_COIN, 100));
        machine.getStockInventory().setStackInSlot(1, new ItemStack(Items.EMERALD));

        // Emulate the first 26.2 build's nested stack count and an inventory list with one omitted slot.
        var registries = helper.getLevel().registryAccess();
        var legacyEntry = new CompoundTag();
        legacyEntry.putInt("Slot", 0);
        legacyEntry.put("Stack", ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE),
                new ItemStack(Items.DIAMOND, 99)).getOrThrow());
        var entries = new ListTag();
        entries.add(legacyEntry);
        var partial = new CompoundTag();
        partial.put("StockInventory", entries);
        partial.putInt("MaxStockStackSize", 32);
        machine.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, partial));

        helper.assertTrue(ItemStack.matches(machine.getStockInventory().getStackInSlot(0), new ItemStack(Items.DIAMOND, 99)),
                "Legacy nested count must be read");
        helper.assertTrue(machine.getStockInventory().getStackInSlot(1).isEmpty(), "A present inventory replaces its old slots");
        helper.assertValueEqual(machine.getMaxStockStackSize(), 32, "Saved stock limit below 64");
        helper.assertValueEqual(machine.getCashboxInventory().getStackInSlot(0).getCount(), 100, "Untouched cashbox");
        helper.assertValueEqual(machine.getSignPreset(), 4, "Untouched sign");
        helper.assertValueEqual(machine.getOwnerUuid(), owner.getUUID(), "Untouched owner");
        helper.succeed();
    }

    @GameTest
    public void hopperAboveUpperHalfOnlyInsertsSaleItems(GameTestHelper helper) {
        BlockPos lower = new BlockPos(2, 2, 2);
        var machine = placeMachine(helper, lower);
        machine.getConfigInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
        BlockPos hopperPos = lower.above(2);
        helper.setBlock(hopperPos, Blocks.HOPPER);
        var hopper = helper.getBlockEntity(hopperPos, HopperBlockEntity.class);
        hopper.setItem(0, new ItemStack(Items.GOLD_INGOT));
        hopper.setItem(1, new ItemStack(Items.IRON_INGOT));

        helper.runAfterDelay(20, () -> {
            helper.assertTrue(hopper.getItem(0).is(Items.GOLD_INGOT), "The hopper must retain the unsold item");
            helper.assertTrue(hopper.getItem(1).isEmpty(), "The hopper must move the configured sale item");
            helper.assertTrue(ItemStack.matches(machine.getStockInventory().getStackInSlot(0), new ItemStack(Items.IRON_INGOT)),
                    "The hopper above the upper half must feed the lower half's stock");
            helper.succeed();
        });
    }

    @GameTest
    public void nestedAutomationRollbackRestoresAllStock(GameTestHelper helper) {
        var machine = placeMachine(helper, new BlockPos(2, 2, 2));
        machine.getConfigInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
        machine.getStockInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 1023));
        var variant = ItemVariant.of(Items.IRON_INGOT);
        try (var outer = Transaction.openOuter()) {
            try (var inner = outer.openNested()) {
                helper.assertValueEqual(machine.getAutomationStorage().insert(variant, 4, inner), 4L, "Inserted into two slots");
                inner.commit();
            }
            helper.assertValueEqual(machine.getStockInventory().getStackInSlot(0).getCount(), 1024, "Stock at its cap");
            helper.assertValueEqual(machine.getStockInventory().getStackInSlot(1).getCount(), 3, "Overflow in the next slot");
            helper.assertValueEqual(machine.getAutomationStorage().extract(variant, 4, outer), 0L, "Automation cannot extract");
        }
        helper.assertValueEqual(machine.getStockInventory().getStackInSlot(0).getCount(), 1023, "Original stock after outer abort");
        helper.assertTrue(machine.getStockInventory().getStackInSlot(1).isEmpty(), "Formerly empty slot after outer abort");
        helper.succeed();
    }

    @GameTest
    public void adminTakesAtMostOneVanillaStackFromLargeSlots(GameTestHelper helper) {
        var machine = placeMachine(helper, new BlockPos(2, 2, 2));
        var owner = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        machine.setOwner(owner);
        machine.getStockInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 1024));
        var menu = new VendingMachineAdminMenu(1, owner.getInventory(), machine);
        menu.setActiveTabIndex(VendingMachineAdminMenu.AdminTab.STOCK.ordinal());

        menu.clicked(0, 0, ContainerInput.PICKUP, owner);
        helper.assertValueEqual(menu.getCarried().getCount(), 64, "Left click takes one vanilla stack");
        helper.assertValueEqual(machine.getStockInventory().getStackInSlot(0).getCount(), 960, "Remaining stock after left click");
        menu.setCarried(ItemStack.EMPTY);

        menu.clicked(0, 1, ContainerInput.PICKUP, owner);
        helper.assertValueEqual(menu.getCarried().getCount(), 64, "Right click is capped too");
        helper.assertValueEqual(machine.getStockInventory().getStackInSlot(0).getCount(), 896, "Remaining stock after right click");
        menu.setCarried(ItemStack.EMPTY);

        menu.clicked(0, 3, ContainerInput.SWAP, owner);
        helper.assertValueEqual(owner.getInventory().getItem(3).getCount(), 64, "Hotbar swap into an empty slot takes one stack");
        helper.assertValueEqual(machine.getStockInventory().getStackInSlot(0).getCount(), 832, "Remaining stock after swap");

        menu.clicked(0, 3, ContainerInput.SWAP, owner);
        helper.assertValueEqual(owner.getInventory().getItem(3).getCount(), 64, "Swap into an occupied hotbar slot is refused");
        helper.assertValueEqual(machine.getStockInventory().getStackInSlot(0).getCount(), 832, "Stock unchanged by a refused swap");
        helper.succeed();
    }

    @GameTest
    public void loadedStockLimitIsClamped(GameTestHelper helper) {
        var machine = placeMachine(helper, new BlockPos(2, 2, 2));
        var registries = helper.getLevel().registryAccess();
        var low = new CompoundTag();
        low.putInt("MaxStockStackSize", -5);
        machine.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, low));
        helper.assertValueEqual(machine.getMaxStockStackSize(), 1, "Non-positive limit clamps to 1");
        var high = new CompoundTag();
        high.putInt("MaxStockStackSize", 100000);
        machine.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, high));
        helper.assertValueEqual(machine.getMaxStockStackSize(), VendingMachineBlockEntity.MAX_LOADED_STOCK_STACK_LIMIT,
                "Huge limit clamps so synced stock counts fit in 16 bits");
        helper.succeed();
    }

    @GameTest
    public void machineBreakRespectsOwnerAndLevelTwoOperator(GameTestHelper helper) {
        BlockPos lower = new BlockPos(2, 2, 2);
        var machine = placeMachine(helper, lower);
        machine.setOwner(helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL));
        var level = helper.getLevel();
        var messages = new ArrayList<Component>();
        var visitor = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "visitor"),
                ClientInformation.createDefault()) {
            @Override
            public void sendOverlayMessage(Component message) {
                messages.add(message);
            }
        };
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), visitor,
                CommonListenerCookie.createInitial(visitor.getGameProfile(), false));
        BlockPos upper = helper.absolutePos(lower.above());
        helper.assertFalse(visitor.gameMode.destroyBlock(upper), "A visitor cannot break the upper half");
        helper.assertFalse(visitor.gameMode.destroyBlock(helper.absolutePos(lower)), "A visitor cannot break the lower half");
        helper.assertValueEqual(messages.size(), 2, "One warning per denied break");
        helper.assertBlockPresent(ModBlocks.VENDING_MACHINE, lower);
        helper.assertBlockPresent(ModBlocks.VENDING_MACHINE, lower.above());

        var operator = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "operator"),
                ClientInformation.createDefault()) {
            @Override
            public PermissionSet permissions() {
                return permission -> permission instanceof Permission.HasCommandLevel command
                        && PermissionLevel.GAMEMASTERS.isEqualOrHigherThan(command.level());
            }
        };
        helper.assertTrue(machine.canPlayerAdmin(operator), "Command level 2 can administer another owner's machine");
        operator.gameMode.destroyBlock(upper);
        helper.assertBlockPresent(Blocks.AIR, lower);
        helper.assertBlockPresent(Blocks.AIR, lower.above());
        helper.succeed();
    }

    private static VendingMachineBlockEntity placeMachine(GameTestHelper helper, BlockPos lower) {
        helper.setBlock(lower.below(), Blocks.STONE);
        helper.placeBlock(lower, ModBlocks.VENDING_MACHINE, Direction.NORTH);
        return helper.getBlockEntity(lower, VendingMachineBlockEntity.class);
    }

    private static void assertLargeStacks(GameTestHelper helper, VendingMachineBlockEntity machine, ItemStack sample, int[] counts) {
        for (int slot = 0; slot < counts.length; slot++) {
            helper.assertTrue(ItemStack.matches(machine.getStockInventory().getStackInSlot(slot), sample.copyWithCount(counts[slot])),
                    "Stock count and components in slot " + slot);
            helper.assertTrue(ItemStack.matches(machine.getCashboxInventory().getStackInSlot(slot), new ItemStack(ModItems.VENDOR_COIN, counts[slot])),
                    "Cashbox count in slot " + slot);
        }
        helper.assertTrue(ItemStack.matches(machine.getConfiguredSellStack(0), sample.copyWithCount(100)), "Configured product count and components");
        helper.assertTrue(ItemStack.matches(machine.getConfiguredPriceStack(0), new ItemStack(ModItems.VENDOR_COIN, 999)), "Configured price count");
    }
}
