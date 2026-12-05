package com.robby.vendingmachine.event;

import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class ModGameEvents {
    private ModGameEvents() { }

    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (!(state.getBlock() instanceof VendingMachineBlock)) return true;
            BlockPos lowerPos = VendingMachineBlock.getLowerPos(state, pos);
            if (!(level.getBlockEntity(lowerPos) instanceof VendingMachineBlockEntity machine) || machine.canPlayerAdmin(player)) {
                return true;
            }

            String owner = machine.getOwnerName();
            if (owner.isBlank()) owner = "another player";
            player.sendOverlayMessage(Component.literal("You cannot break this vending machine. It belongs to " + owner + "."));
            return false;
        });
    }
}
