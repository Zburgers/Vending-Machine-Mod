package com.robby.vendingmachine.test;

import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import com.robby.vendingmachine.registry.ModBlocks;
import com.robby.vendingmachine.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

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
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long moved = machine.getAutomationStorage().insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.IRON_INGOT), 8, transaction);
            if (moved != 8) { helper.fail("Automation should insert configured stock"); return; }
            transaction.commit();
        }
        if (machine.getStockInventory().getStackInSlot(0).getCount() != 8) { helper.fail("Automation stock count mismatch"); return; }
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long rejected = machine.getAutomationStorage().insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.GOLD_INGOT), 1, transaction);
            if (rejected != 0) { helper.fail("Automation should reject unconfigured stock"); return; }
            transaction.commit();
        }
        helper.succeed();
    }
}
