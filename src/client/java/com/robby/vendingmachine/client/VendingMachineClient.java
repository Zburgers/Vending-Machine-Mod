package com.robby.vendingmachine.client;

import com.robby.vendingmachine.registry.ModBlockEntities;
import com.robby.vendingmachine.registry.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

public final class VendingMachineClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.VENDING_MACHINE_MENU, VendingMachineScreen::new);
        MenuScreens.register(ModMenus.VENDING_MACHINE_ADMIN_MENU, VendingMachineAdminScreen::new);
        MenuScreens.register(ModMenus.VENDING_MACHINE_CONFIG_MENU, VendingMachineConfigScreen::new);
        MenuScreens.register(ModMenus.VENDING_MACHINE_SETTINGS_MENU, VendingMachineSettingsScreen::new);
        BlockEntityRendererRegistry.register(ModBlockEntities.VENDING_MACHINE, VendingMachineBlockEntityRenderer::new);
    }
}
