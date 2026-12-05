package com.robby.vendingmachine.registry;

import com.robby.vendingmachine.VendingMachineMod;
import com.robby.vendingmachine.menu.VendingMachineAdminMenu;
import com.robby.vendingmachine.menu.VendingMachineConfigMenu;
import com.robby.vendingmachine.menu.VendingMachineMenu;
import com.robby.vendingmachine.menu.VendingMachineSettingsMenu;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    public static final MenuType<VendingMachineMenu> VENDING_MACHINE_MENU = register("vending_machine", VendingMachineMenu::new);
    public static final MenuType<VendingMachineAdminMenu> VENDING_MACHINE_ADMIN_MENU = register("vending_machine_admin", VendingMachineAdminMenu::new);
    public static final MenuType<VendingMachineConfigMenu> VENDING_MACHINE_CONFIG_MENU = register("vending_machine_config", VendingMachineConfigMenu::new);
    public static final MenuType<VendingMachineSettingsMenu> VENDING_MACHINE_SETTINGS_MENU = register("vending_machine_settings", VendingMachineSettingsMenu::new);

    private ModMenus() { }
    private static <T extends net.minecraft.world.inventory.AbstractContainerMenu> MenuType<T> register(String name, ExtendedMenuType.ExtendedFactory<T, net.minecraft.core.BlockPos> factory) {
        return Registry.register(BuiltInRegistries.MENU,
                Identifier.fromNamespaceAndPath(VendingMachineMod.MOD_ID, name),
                new ExtendedMenuType<>(factory, net.minecraft.core.BlockPos.STREAM_CODEC));
    }
    public static void register() { }
}
