package com.robby.vendingmachine.inventory;

import net.minecraft.world.item.ItemStack;

/** A small fixed-slot inventory with the same insertion semantics used by the original mod. */
public class ItemStackHandler {
    private final ItemStack[] stacks;

    public ItemStackHandler(int slots) {
        this.stacks = new ItemStack[slots];
        java.util.Arrays.fill(this.stacks, ItemStack.EMPTY);
    }

    public int getSlots() {
        return stacks.length;
    }

    public ItemStack getStackInSlot(int slot) {
        validateSlot(slot);
        return stacks[slot];
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        setStackInSlotSilently(slot, stack);
        onContentsChanged(slot);
    }

    /** Replaces a slot while loading saved state or applying a transaction snapshot. */
    public void setStackInSlotSilently(int slot, ItemStack stack) {
        validateSlot(slot);
        stacks[slot] = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }

    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        validateSlot(slot);
        if (stack.isEmpty() || !isItemValid(slot, stack)) return stack;
        ItemStack existing = stacks[slot];
        if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return stack;
        int cap = getStackLimit(slot, stack);
        long room = (long) cap - existing.getCount();
        int moved = (int) Math.min(Math.max(room, 0), stack.getCount());
        if (moved == 0) return stack;
        if (!simulate) {
            if (existing.isEmpty()) {
                ItemStack placed = stack.copy();
                placed.setCount(moved);
                stacks[slot] = placed;
            } else {
                existing.grow(moved);
            }
            onContentsChanged(slot);
        }
        if (moved == stack.getCount()) return ItemStack.EMPTY;
        ItemStack remainder = stack.copy();
        remainder.shrink(moved);
        return remainder;
    }

    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        validateSlot(slot);
        ItemStack existing = stacks[slot];
        if (existing.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        int removed = Math.min(amount, existing.getCount());
        ItemStack result = existing.copyWithCount(removed);
        if (!simulate) {
            existing.shrink(removed);
            if (existing.isEmpty()) stacks[slot] = ItemStack.EMPTY;
            onContentsChanged(slot);
        }
        return result;
    }

    public int getSlotLimit(int slot) {
        validateSlot(slot);
        return 64;
    }

    protected int getStackLimit(int slot, ItemStack stack) {
        return Math.min(getSlotLimit(slot), stack.getMaxStackSize());
    }

    public boolean isItemValid(int slot, ItemStack stack) {
        validateSlot(slot);
        return true;
    }

    protected void onContentsChanged(int slot) {
    }

    private void validateSlot(int slot) {
        if (slot < 0 || slot >= stacks.length) throw new IndexOutOfBoundsException("Slot " + slot + " of " + stacks.length);
    }
}
