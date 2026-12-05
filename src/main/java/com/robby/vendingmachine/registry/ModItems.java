package com.robby.vendingmachine.registry;

import com.robby.vendingmachine.VendingMachineMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class ModItems {
    private static Item item(String name, Item.Properties properties) {
        Identifier id = Identifier.fromNamespaceAndPath(VendingMachineMod.MOD_ID, name);
        return Registry.register(BuiltInRegistries.ITEM, id,
                new Item(properties.setId(ResourceKey.create(Registries.ITEM, id))));
    }

    public static final Item ADMIN_TOOL = item("admin_tool", new Item.Properties().stacksTo(1));
    public static final Item VENDOR_COIN = item("vendor_coin", new Item.Properties());

    private ModItems() { }
    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(ADMIN_TOOL));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(VENDOR_COIN));
    }
}
