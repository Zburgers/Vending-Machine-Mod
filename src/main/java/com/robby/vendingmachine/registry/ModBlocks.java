package com.robby.vendingmachine.registry;

import com.robby.vendingmachine.VendingMachineMod;
import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.item.VendingMachineBlockItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
    public static final Identifier VENDING_MACHINE_ID = Identifier.fromNamespaceAndPath(VendingMachineMod.MOD_ID, "vending_machine");
    public static final VendingMachineBlock VENDING_MACHINE = new VendingMachineBlock(
            BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, VENDING_MACHINE_ID))
                    .mapColor(MapColor.METAL)
                    .strength(1.2F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
    );
    public static final Item VENDING_MACHINE_ITEM = new VendingMachineBlockItem(
            VENDING_MACHINE,
            new Item.Properties().setId(ResourceKey.create(Registries.ITEM, VENDING_MACHINE_ID))
    );

    private ModBlocks() { }

    public static void register() {
        Registry.register(BuiltInRegistries.BLOCK, VENDING_MACHINE_ID, VENDING_MACHINE);
        Registry.register(BuiltInRegistries.ITEM, VENDING_MACHINE_ID, VENDING_MACHINE_ITEM);
    }

    public static void registerCreativeTabs() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> entries.accept(VENDING_MACHINE_ITEM));
    }
}
