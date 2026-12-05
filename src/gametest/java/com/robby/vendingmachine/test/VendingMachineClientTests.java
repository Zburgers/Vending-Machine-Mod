package com.robby.vendingmachine.test;

import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import com.robby.vendingmachine.client.VendingMachineAdminScreen;
import com.robby.vendingmachine.client.VendingMachineConfigScreen;
import com.robby.vendingmachine.client.VendingMachineScreen;
import com.robby.vendingmachine.client.VendingMachineSettingsScreen;
import com.robby.vendingmachine.menu.BlockPosMenuProvider;
import com.robby.vendingmachine.menu.VendingMachineConfigMenu;
import com.robby.vendingmachine.menu.VendingMachineSettingsMenu;
import com.robby.vendingmachine.registry.ModBlocks;
import com.robby.vendingmachine.registry.ModItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;

public final class VendingMachineClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        TestWorldSave save;
        BlockPos machinePos;
        try (var singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            save = singleplayer.getWorldSave();
            context.waitFor(client -> client.player != null && client.level != null);
            var ownerId = context.computeOnClient(client -> client.player.getUUID());
            context.runOnClient(client -> {
                client.options.guiScale().set(1);
                client.resizeGui();
            });
            var server = singleplayer.getServer();
            machinePos = server.computeOnServer(integrated -> {
                var owner = integrated.getPlayerList().getPlayer(ownerId);
                var level = owner.level();
                BlockPos pos = owner.blockPosition().south(3);
                level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                var lower = ModBlocks.VENDING_MACHINE.defaultBlockState().setValue(VendingMachineBlock.FACING, Direction.NORTH);
                level.setBlock(pos, lower, Block.UPDATE_ALL);
                ModBlocks.VENDING_MACHINE.setPlacedBy(level, pos, lower, owner, new ItemStack(ModBlocks.VENDING_MACHINE_ITEM));
                var machine = (VendingMachineBlockEntity) level.getBlockEntity(pos);
                machine.getConfigInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 2));
                machine.getConfigInventory().setStackInSlot(1, new ItemStack(ModItems.VENDOR_COIN));
                machine.getConfigInventory().setStackInSlot(2, new ItemStack(Items.EMERALD, 100));
                machine.getConfigInventory().setStackInSlot(3, new ItemStack(ModItems.VENDOR_COIN, 999));
                machine.getStockInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 1024));
                machine.getCashboxInventory().setStackInSlot(0, new ItemStack(ModItems.VENDOR_COIN, 1000));
                owner.getInventory().setItem(0, new ItemStack(ModItems.VENDOR_COIN));
                owner.getInventory().setItem(1, new ItemStack(ModItems.ADMIN_TOOL));
                machine.setSignPreset(1);
                return pos;
            });
            context.waitFor(client -> client.level.getBlockEntity(machinePos) instanceof VendingMachineBlockEntity machine
                    && machine.getStockInventory().getStackInSlot(0).getCount() == 1024
                    && machine.getConfiguredPriceStack(1).getCount() == 999
                    && client.player.getInventory().getItem(0).is(ModItems.VENDOR_COIN));
            context.runOnClient(client -> client.player.lookAt(EntityAnchorArgument.Anchor.EYES,
                    Vec3.atBottomCenterOf(machinePos).add(0, 1, 0)));
            capture(context, "vending-machine-world-block");

            useMachine(context, machinePos);
            context.waitForScreen(VendingMachineScreen.class);
            context.waitFor(client -> client.gui.screen() instanceof VendingMachineScreen screen
                    && screen.getMenu().getConfiguredSaleStockCount(0) == 1024
                    && screen.getMenu().getSlot(3).getItem().getCount() == 999);
            capture(context, "vending-machine-customer");
            clickButton(context, "Buy");
            context.waitFor(client -> client.gui.screen() instanceof VendingMachineScreen screen
                    && screen.getMenu().getConfiguredSaleStockCount(0) == 1022);
            server.runOnServer(integrated -> {
                var player = integrated.getPlayerList().getPlayer(ownerId);
                check(player.getInventory().getItem(0).isEmpty(), "Buy must debit the buyer's coin");
                var machine = (VendingMachineBlockEntity) player.level().getBlockEntity(machinePos);
                assertPurchasedMachine(machine, 1);
            });
            closeMenu(context);

            context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
            useMachine(context, machinePos);
            context.waitForScreen(VendingMachineAdminScreen.class);
            context.waitFor(client -> client.gui.screen() instanceof VendingMachineAdminScreen screen
                    && screen.getMenu().getSlot(0).getItem().getCount() == 1022
                    && screen.getMenu().getSlot(18).getItem().getCount() == 1001
                    && screen.getMenu().getSignPreset() == 1);
            capture(context, "vending-machine-admin-stock");
            clickAdminTab(context, 1);
            capture(context, "vending-machine-admin-sales");
            clickAdminTab(context, 2);
            capture(context, "vending-machine-admin-cashbox");
            clickAdminTab(context, 3);
            capture(context, "vending-machine-admin-display");
            nextSign(context, 2);

            for (int preset = 3; preset <= 6; preset++) {
                nextSign(context, preset);
                int expected = preset;
                server.runOnServer(integrated -> {
                    var machine = (VendingMachineBlockEntity) integrated.overworld().getBlockEntity(machinePos);
                    check(machine.getSignPreset() == expected, "The admin screen must set server sign preset " + expected);
                });
                closeMenu(context);
                context.waitFor(client -> client.level.getBlockEntity(machinePos) instanceof VendingMachineBlockEntity machine
                        && machine.getSignPreset() == expected);
                capture(context, "vending-machine-sign-" + preset);
                if (preset < 6) {
                    useMachine(context, machinePos);
                    context.waitForScreen(VendingMachineAdminScreen.class);
                    clickAdminTab(context, 3);
                }
            }

            // The standalone menus are registered but have no gameplay entry point since upstream adopted admin tabs.
            server.runOnServer(integrated -> integrated.getPlayerList().getPlayer(ownerId).openMenu(
                    new BlockPosMenuProvider(Component.literal("Display Settings"), machinePos,
                            (id, inventory) -> new VendingMachineSettingsMenu(id, inventory, machinePos))));
            context.waitForScreen(VendingMachineSettingsScreen.class);
            capture(context, "vending-machine-settings");
            closeMenu(context);

            server.runOnServer(integrated -> integrated.getPlayerList().getPlayer(ownerId).openMenu(
                    new BlockPosMenuProvider(Component.literal("Configure Sales"), machinePos,
                            (id, inventory) -> new VendingMachineConfigMenu(id, inventory, machinePos))));
            context.waitForScreen(VendingMachineConfigScreen.class);
            capture(context, "vending-machine-config");
            closeMenu(context);
            server.runOnServer(integrated -> integrated.saveEverything(true, true, false));
        }

        try (var reopened = save.open()) {
            reopened.getServer().runOnServer(server -> {
                var machine = (VendingMachineBlockEntity) server.overworld().getBlockEntity(machinePos);
                assertPurchasedMachine(machine, 6);
            });
            context.waitFor(client -> client.level.getBlockEntity(machinePos) instanceof VendingMachineBlockEntity machine
                    && machine.getSignPreset() == 6 && machine.getStockInventory().getStackInSlot(0).getCount() == 1022);
        }
    }

    private static void assertPurchasedMachine(VendingMachineBlockEntity machine, int sign) {
        check(machine != null, "The world must contain the vending machine");
        check(ItemStack.matches(machine.getStockInventory().getStackInSlot(0), new ItemStack(Items.DIAMOND, 1022)), "Stock must have 1022 diamonds");
        check(ItemStack.matches(machine.getOutputInventory().getStackInSlot(0), new ItemStack(Items.DIAMOND, 2)), "Output must have 2 diamonds");
        check(ItemStack.matches(machine.getCashboxInventory().getStackInSlot(0), new ItemStack(ModItems.VENDOR_COIN, 1001)), "Cashbox must have 1001 coins");
        check(ItemStack.matches(machine.getConfiguredSellStack(0), new ItemStack(Items.DIAMOND, 2)), "The first product quantity must be 2");
        check(ItemStack.matches(machine.getConfiguredPriceStack(0), new ItemStack(ModItems.VENDOR_COIN)), "The first price must be one coin");
        check(ItemStack.matches(machine.getConfiguredSellStack(1), new ItemStack(Items.EMERALD, 100)), "The second product quantity must be 100");
        check(ItemStack.matches(machine.getConfiguredPriceStack(1), new ItemStack(ModItems.VENDOR_COIN, 999)), "The second price must be 999 coins");
        check(machine.getSignPreset() == sign, "Sign must be preset " + sign);
    }

    private static void useMachine(ClientGameTestContext context, BlockPos machinePos) {
        context.runOnClient(client -> {
            var hit = new BlockHitResult(Vec3.atCenterOf(machinePos).add(0, 0, -0.5), Direction.NORTH, machinePos, false);
            check(client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                    "Using the vending machine must consume the interaction");
        });
    }

    private static void closeMenu(ClientGameTestContext context) {
        context.runOnClient(client -> client.player.closeContainer());
        context.waitForScreen(null);
    }

    private static void nextSign(ClientGameTestContext context, int expected) {
        clickButton(context, ">");
        context.waitFor(client -> client.gui.screen() instanceof VendingMachineAdminScreen screen
                && screen.getMenu().getSignPreset() == expected);
    }

    private static void clickAdminTab(ClientGameTestContext context, int tab) {
        context.runOnClient(client -> {
            var screen = (VendingMachineAdminScreen) client.gui.screen();
            // Hit the visible portion of the inactive tab just beyond the right edge of the 176 by 384 panel.
            click(screen, (screen.width + 176) / 2 + 6, (screen.height - 384) / 2 + 43 + tab * 28);
            check(screen.getMenu().getActiveTabIndex() == tab, "Admin screen must open tab " + tab);
        });
    }

    private static void clickButton(ClientGameTestContext context, String label) {
        context.runOnClient(client -> {
            Screen screen = client.gui.screen();
            var button = screen.children().stream()
                    .filter(child -> child instanceof Button widget && widget.visible && widget.getMessage().getString().equals(label))
                    .map(Button.class::cast)
                    .findFirst().orElseThrow(() -> new AssertionError("Missing visible button: " + label));
            click(screen, button.getX() + button.getWidth() / 2, button.getY() + button.getHeight() / 2);
        });
    }

    private static void click(Screen screen, int x, int y) {
        var event = new MouseButtonEvent(x, y, new MouseButtonInfo(GLFW.GLFW_MOUSE_BUTTON_LEFT, 0));
        check(screen.mouseClicked(event, false), "Screen must consume click at " + x + ", " + y);
        screen.mouseReleased(event);
    }

    private static void capture(ClientGameTestContext context, String name) {
        context.waitTicks(3);
        Path screenshot = context.takeScreenshot(name);
        check(Files.isRegularFile(screenshot), "Screenshot must exist: " + screenshot);
        System.out.println("Client GameTest screenshot: " + screenshot.toAbsolutePath());
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
