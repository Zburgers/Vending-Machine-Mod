package com.robby.vendingmachine.menu;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.function.BiFunction;

public final class BlockPosMenuProvider implements ExtendedMenuProvider<BlockPos> {
    private final Component title;
    private final BlockPos pos;
    private final BiFunction<Integer, Inventory, AbstractContainerMenu> factory;

    public BlockPosMenuProvider(Component title, BlockPos pos, BiFunction<Integer, Inventory, AbstractContainerMenu> factory) {
        this.title = title;
        this.pos = pos;
        this.factory = factory;
    }

    @Override public Component getDisplayName() { return title; }
    @Override public BlockPos getScreenOpeningData(ServerPlayer player) { return pos; }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, net.minecraft.world.entity.player.Player player) {
        return factory.apply(id, inventory);
    }
}
