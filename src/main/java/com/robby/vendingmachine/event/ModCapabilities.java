package com.robby.vendingmachine.event;

import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import com.robby.vendingmachine.registry.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

public final class ModCapabilities {
    private ModCapabilities() { }

    public static void register() {
        ItemStorage.SIDED.registerForBlocks((level, pos, state, blockEntity, side) -> {
            var lower = level.getBlockEntity(VendingMachineBlock.getLowerPos(state, pos));
            return lower instanceof VendingMachineBlockEntity machine ? machine.getAutomationStorage() : null;
        }, ModBlocks.VENDING_MACHINE);
    }
}
