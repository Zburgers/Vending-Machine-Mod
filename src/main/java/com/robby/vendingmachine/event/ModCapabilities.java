package com.robby.vendingmachine.event;

import com.robby.vendingmachine.registry.ModBlockEntities;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

public final class ModCapabilities {
    private ModCapabilities() { }
    public static void register() {
        ItemStorage.SIDED.registerForBlockEntity((machine, side) -> machine.getAutomationStorage(), ModBlockEntities.VENDING_MACHINE);
    }
}
