package com.robby.vendingmachine.inventory;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Container-menu slot bridge for the mod's fixed inventory. */
public class SlotItemHandler extends Slot {
    private final ItemStackHandler handler;
    private final int handlerSlot;

    public SlotItemHandler(ItemStackHandler handler, int slot, int x, int y) {
        super(new SimpleContainer(1), 0, x, y);
        this.handler = handler;
        this.handlerSlot = slot;
    }

    protected ItemStackHandler getItemHandler() {
        return handler;
    }

    public int getSlotIndex() {
        return handlerSlot;
    }

    @Override public ItemStack getItem() { return handler.getStackInSlot(handlerSlot); }
    @Override public void set(ItemStack stack) { handler.setStackInSlot(handlerSlot, stack); }
    @Override public boolean hasItem() { return !getItem().isEmpty(); }
    @Override public ItemStack remove(int amount) { return handler.extractItem(handlerSlot, amount, false); }
    @Override public boolean mayPlace(ItemStack stack) { return handler.isItemValid(handlerSlot, stack); }
    @Override public boolean mayPickup(Player player) { return !getItem().isEmpty(); }
    @Override public int getMaxStackSize() { return handler.getSlotLimit(handlerSlot); }
    @Override public int getMaxStackSize(ItemStack stack) { return Math.min(getMaxStackSize(), stack.getMaxStackSize()); }
    @Override public void setChanged() { }
    @Override public void onTake(Player player, ItemStack stack) { }
}
