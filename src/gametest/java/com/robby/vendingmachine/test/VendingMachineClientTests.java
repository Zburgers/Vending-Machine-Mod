package com.robby.vendingmachine.test;

import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import com.robby.vendingmachine.client.VendingMachineAdminScreen;
import com.robby.vendingmachine.client.VendingMachineConfigScreen;
import com.robby.vendingmachine.client.VendingMachineScreen;
import com.robby.vendingmachine.client.VendingMachineSettingsScreen;
import com.robby.vendingmachine.menu.VendingMachineAdminMenu;
import com.robby.vendingmachine.menu.VendingMachineConfigMenu;
import com.robby.vendingmachine.menu.VendingMachineMenu;
import com.robby.vendingmachine.menu.VendingMachineSettingsMenu;
import com.robby.vendingmachine.registry.ModBlocks;
import com.robby.vendingmachine.registry.ModItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

public final class VendingMachineClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        AtomicReference<VendingMachineAdminMenu> adminMenuRef = new AtomicReference<>();
        AtomicReference<VendingMachineBlockEntity> machineRef = new AtomicReference<>();
        AtomicReference<BlockPos> machinePosRef = new AtomicReference<>();
        try (var singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            context.waitFor(client -> client.player != null && client.level != null);
            context.runOnClient(client -> {
                client.options.guiScale().set(1);
                client.resizeGui();
                var player = client.player;
                player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                        net.minecraft.world.phys.Vec3.atCenterOf(player.blockPosition().offset(0, 0, 3)));
            });
            var ownerId = context.computeOnClient(client -> client.player.getUUID());
            singleplayer.getServer().runOnServer(server -> {
                var owner = server.getPlayerList().getPlayer(ownerId);
                if (owner == null) throw new AssertionError("Singleplayer owner must be connected to the integrated server");
                var level = server.overworld();
                BlockPos machinePos = owner.blockPosition().offset(0, 0, 3);
                machinePosRef.set(machinePos);
                level.setBlock(machinePos.below(), Blocks.STONE.defaultBlockState(), 3);
                var lower = ModBlocks.VENDING_MACHINE.defaultBlockState().setValue(VendingMachineBlock.FACING, Direction.NORTH).setValue(VendingMachineBlock.HALF, DoubleBlockHalf.LOWER);
                level.setBlock(machinePos, lower, 3);
                var machine = (VendingMachineBlockEntity) level.getBlockEntity(machinePos);
                ModBlocks.VENDING_MACHINE.setPlacedBy(level, machinePos, lower, owner, new ItemStack(ModBlocks.VENDING_MACHINE_ITEM));
                machine.setOwner(owner);
                machine.getConfigInventory().setStackInSlot(VendingMachineBlockEntity.getSellConfigSlot(0), new ItemStack(Items.DIAMOND, 2));
                machine.getConfigInventory().setStackInSlot(VendingMachineBlockEntity.getPriceConfigSlot(0), new ItemStack(ModItems.VENDOR_COIN));
                machine.getStockInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 8));
                machine.getCashboxInventory().setStackInSlot(0, new ItemStack(ModItems.VENDOR_COIN, 5));
                owner.getInventory().setItem(0, new ItemStack(ModItems.VENDOR_COIN, 1));
                machine.setSignPreset(1);
                machine.setChanged();
                level.sendBlockUpdated(machinePos, lower, lower, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            });
            context.waitFor(client -> client.level.getBlockEntity(machinePosRef.get()) instanceof VendingMachineBlockEntity);
            context.waitTicks(40);
            context.runOnClient(client -> {
                var machinePos = machinePosRef.get();
                var player = client.player;
                var machine = (VendingMachineBlockEntity) client.level.getBlockEntity(machinePos);
                machineRef.set(machine);
                player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(machinePos));
            });
            context.runOnClient(client -> {
                var inventory = client.player.getInventory();
                var menu = new VendingMachineMenu(1, inventory, machineRef.get());
                client.setScreenAndShow(new VendingMachineScreen(menu, inventory, Component.literal("Vending Machine")));
            });
            context.waitForScreen(VendingMachineScreen.class);
            context.runOnClient(client -> client.setScreenAndShow(null));
            context.waitTicks(40);
            takeScreenshot(context, "vending-machine-world-block");
            context.runOnClient(client -> {
                var player = client.player;
                var machine = machineRef.get();
                var menu = new VendingMachineMenu(1, player.getInventory(), machine);
                client.setScreenAndShow(new VendingMachineScreen(menu, player.getInventory(), Component.literal("Vending Machine")));
            });
            context.waitForScreen(VendingMachineScreen.class);
            takeScreenshot(context, "vending-machine-customer");

            singleplayer.getServer().runOnServer(server -> {
                var owner = server.getPlayerList().getPlayer(ownerId);
                var machine = (VendingMachineBlockEntity) server.overworld().getBlockEntity(machinePosRef.get());
                if (!machine.tryBuyConfiguredItem(owner, 0)) throw new AssertionError("Customer purchase should work on the integrated server");
                if (owner.getInventory().getItem(0).getCount() != 0 || machine.getStockInventory().getStackInSlot(0).getCount() != 6
                        || machine.getOutputInventory().getStackInSlot(0).getCount() != 2 || machine.getCashboxInventory().getStackInSlot(0).getCount() != 6) {
                    throw new AssertionError("Customer purchase inventory transfer mismatch");
                }
                var state = machine.getBlockState();
                server.overworld().sendBlockUpdated(machinePosRef.get(), state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            });
            context.runOnClient(client -> {
                var machine = machineRef.get();
                var adminMenu = new VendingMachineAdminMenu(2, client.player.getInventory(), machine);
                adminMenuRef.set(adminMenu);
                client.setScreenAndShow(new VendingMachineAdminScreen(adminMenu, client.player.getInventory(), Component.literal("Machine Admin")));
            });
            context.waitForScreen(VendingMachineAdminScreen.class);
            takeScreenshot(context, "vending-machine-admin-stock");
            context.runOnClient(client -> {
                var adminMenu = adminMenuRef.get();
                adminMenu.clickMenuButton(client.player, VendingMachineAdminMenu.TAB_BUTTON_OFFSET + 1);
                client.setScreenAndShow(new VendingMachineAdminScreen(adminMenu, client.player.getInventory(), Component.literal("Machine Admin")));
            });
            takeScreenshot(context, "vending-machine-admin-sales");
            context.runOnClient(client -> {
                var adminMenu = adminMenuRef.get();
                adminMenu.clickMenuButton(client.player, VendingMachineAdminMenu.TAB_BUTTON_OFFSET + 2);
                client.setScreenAndShow(new VendingMachineAdminScreen(adminMenu, client.player.getInventory(), Component.literal("Machine Admin")));
            });
            takeScreenshot(context, "vending-machine-admin-cashbox");
            context.runOnClient(client -> {
                var adminMenu = adminMenuRef.get();
                var machine = machineRef.get();
                adminMenu.clickMenuButton(client.player, VendingMachineAdminMenu.TAB_BUTTON_OFFSET + 3);
                client.setScreenAndShow(new VendingMachineAdminScreen(adminMenu, client.player.getInventory(), Component.literal("Machine Admin")));
                adminMenu.clickMenuButton(client.player, VendingMachineAdminMenu.SIGN_NEXT_BUTTON_ID);
                if (machine.getSignPreset() != 2) throw new AssertionError("Sign next button must cycle presets");
                client.setScreenAndShow(new VendingMachineSettingsScreen(new VendingMachineSettingsMenu(5, client.player.getInventory(), machine), client.player.getInventory(), Component.literal("Settings")));
            });
            context.waitForScreen(VendingMachineSettingsScreen.class);
            takeScreenshot(context, "vending-machine-settings");
            context.runOnClient(client -> client.setScreenAndShow(new VendingMachineConfigScreen(new VendingMachineConfigMenu(6, client.player.getInventory(), machineRef.get()), client.player.getInventory(), Component.literal("Configure Sales"))));
            context.waitForScreen(VendingMachineConfigScreen.class);
            takeScreenshot(context, "vending-machine-config");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void takeScreenshot(ClientGameTestContext context, String name) {
        Path screenshot = context.takeScreenshot(name);
        System.out.println("Client GameTest screenshot: " + screenshot.toAbsolutePath());
        if (!Files.isRegularFile(screenshot)) {
            throw new AssertionError("Client GameTest screenshot was not written: " + screenshot);
        }
    }
}
