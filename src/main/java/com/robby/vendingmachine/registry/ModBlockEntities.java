package com.robby.vendingmachine.registry;

import com.robby.vendingmachine.VendingMachineMod;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    public static BlockEntityType<VendingMachineBlockEntity> VENDING_MACHINE;
    private ModBlockEntities() { }

    public static void register() {
        VENDING_MACHINE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(VendingMachineMod.MOD_ID, "vending_machine"),
                FabricBlockEntityTypeBuilder.create(VendingMachineBlockEntity::new, ModBlocks.VENDING_MACHINE).build());
    }
}
