package com.robby.vendingmachine.event;

import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class ModGameEvents {
    private ModGameEvents() { }

    public static void register() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof VendingMachineBlock)) return InteractionResult.PASS;
            BlockPos lowerPos = state.getValue(VendingMachineBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            if (!(world.getBlockEntity(lowerPos) instanceof VendingMachineBlockEntity machine) || machine.canPlayerAdmin(player)) return InteractionResult.PASS;
            String owner = machine.getOwnerName();
            if (owner == null || owner.isBlank()) owner = "another player";
            if (!world.isClientSide()) player.sendOverlayMessage(Component.literal("You cannot break this vending machine. It belongs to " + owner + "."));
            return InteractionResult.FAIL;
        });
    }
}
