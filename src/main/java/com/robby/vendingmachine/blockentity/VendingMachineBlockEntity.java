package com.robby.vendingmachine.blockentity;

import com.robby.vendingmachine.VendingMachineMod;
import com.robby.vendingmachine.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import com.robby.vendingmachine.inventory.ItemStackHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.TypedEntityData;
import com.robby.vendingmachine.registry.ModBlocks;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

public class VendingMachineBlockEntity extends BlockEntity {
    public static final int SALE_SLOT_COUNT = 9;
    public static final int CONFIG_SLOTS_PER_SALE = 2;
    public static final int CONFIG_SLOTS = SALE_SLOT_COUNT * CONFIG_SLOTS_PER_SALE;

    public static final int STOCK_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 9;
    public static final int CASHBOX_SLOTS = 9;

    public static final int DEFAULT_STOCK_STACK_LIMIT = 1024;
    /** 9 stock slots x 3640 stays below Short.MAX_VALUE for the synced per-sale stock count. */
    public static final int MAX_LOADED_STOCK_STACK_LIMIT = 3640;

    public static final int SIGN_PRESET_COUNT = 7;

    private int maxStockStackSize = DEFAULT_STOCK_STACK_LIMIT;

    private UUID ownerUuid = null;
    private String ownerName = "";

    private int signPreset = 0;

    public int getSignPreset() {
        return signPreset;
    }

    public void setSignPreset(int signPreset) {
        int max = Math.max(1, SIGN_PRESET_COUNT);
        this.signPreset = Math.floorMod(signPreset, max);

        setChanged();
        syncToClient();
    }

    public void cycleSignPreset(int amount) {
        setSignPreset(this.signPreset + amount);
    }

    private void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(
                    worldPosition,
                    getBlockState(),
                    getBlockState(),
                    Block.UPDATE_CLIENTS
            );
        }
    }

    private final AutomationStorage automationStorage = new AutomationStorage();

    public Storage<ItemVariant> getAutomationStorage() {
        return automationStorage;
    }

    private final class AutomationStorage extends SnapshotParticipant<ItemStack[]> implements Storage<ItemVariant> {
        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (maxAmount <= 0 || !isAllowedAutomationStockItem(resource.toStack())) return 0;

            long remaining = maxAmount;
            for (int slot = 0; slot < stockInventory.getSlots() && remaining > 0; slot++) {
                ItemStack offered = resource.toStack((int) Math.min(Integer.MAX_VALUE, remaining));
                ItemStack remainder = stockInventory.insertItem(slot, offered, true);
                int accepted = offered.getCount() - remainder.getCount();
                if (accepted > 0) {
                    updateSnapshots(transaction);
                    int count = stockInventory.getStackInSlot(slot).getCount() + accepted;
                    stockInventory.setStackInSlotSilently(slot, resource.toStack(count));
                    remaining -= accepted;
                }
            }
            return maxAmount - remaining;
        }

        @Override
        protected ItemStack[] createSnapshot() {
            ItemStack[] snapshot = new ItemStack[stockInventory.getSlots()];
            for (int slot = 0; slot < snapshot.length; slot++) {
                snapshot[slot] = stockInventory.getStackInSlot(slot).copy();
            }
            return snapshot;
        }

        @Override
        protected void readSnapshot(ItemStack[] snapshot) {
            for (int slot = 0; slot < snapshot.length; slot++) {
                stockInventory.setStackInSlotSilently(slot, snapshot[slot]);
            }
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }

        @Override public boolean supportsExtraction() { return false; }
        @Override public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) { return 0; }
        @Override public java.util.Iterator<StorageView<ItemVariant>> iterator() {
            java.util.List<StorageView<ItemVariant>> views = new java.util.ArrayList<>();
            for (int i = 0; i < stockInventory.getSlots(); i++) {
                final int slot = i;
                views.add(new StorageView<>() {
                    @Override public long extract(ItemVariant resource, long amount, TransactionContext transaction) { return 0; }
                    @Override public boolean isResourceBlank() { return stockInventory.getStackInSlot(slot).isEmpty(); }
                    @Override public ItemVariant getResource() { return ItemVariant.of(stockInventory.getStackInSlot(slot)); }
                    @Override public long getAmount() { return stockInventory.getStackInSlot(slot).getCount(); }
                    @Override public long getCapacity() { return stockInventory.getSlotLimit(slot); }
                });
            }
            return views.iterator();
        }
    }
    public static int getSellConfigSlot(int saleIndex) {
        return saleIndex * CONFIG_SLOTS_PER_SALE;
    }

    public static int getPriceConfigSlot(int saleIndex) {
        return saleIndex * CONFIG_SLOTS_PER_SALE + 1;
    }

    private final ItemStackHandler configInventory = new ItemStackHandler(CONFIG_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            syncToClient();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 999;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return 999;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (isVendingMachineStack(stack)) {
                return stack;
            }

    return super.insertItem(slot, stack, simulate);
}
    };

    private final ItemStackHandler stockInventory = new ItemStackHandler(STOCK_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return maxStockStackSize;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return maxStockStackSize;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (isVendingMachineStack(stack)) {
                return stack;
            }

            return super.insertItem(slot, stack, simulate);
        }
    };

    private final ItemStackHandler outputInventory = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return stack.getMaxStackSize();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (isVendingMachineStack(stack)) {
                return stack;
            }

            return super.insertItem(slot, stack, simulate);
        }
    };

    private final ItemStackHandler cashboxInventory = new ItemStackHandler(CASHBOX_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return maxStockStackSize;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return maxStockStackSize;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (isVendingMachineStack(stack)) {
                return stack;
            }

            return super.insertItem(slot, stack, simulate);
        }
    };

    private boolean isVendingMachineStack(ItemStack stack) {
        return stack.is(ModBlocks.VENDING_MACHINE.asItem());
    }

    public VendingMachineBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.VENDING_MACHINE, pos, blockState);
    }

    public ItemStackHandler getConfigInventory() {
        return configInventory;
    }

    public ItemStackHandler getStockInventory() {
        return stockInventory;
    }



    public ItemStackHandler getOutputInventory() {
        return outputInventory;
    }

    public ItemStackHandler getCashboxInventory() {
        return cashboxInventory;
    }

    public boolean hasOwner() {
        return ownerUuid != null;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName == null ? "" : ownerName;
    }

    public void setOwner(Player player) {
        this.ownerUuid = player.getUUID();
        this.ownerName = player.getPlainTextName();
        setChanged();
    }

    public boolean canPlayerAdmin(Player player) {
        if (ownerUuid == null) {
            return true;
        }

        return player.getUUID().equals(ownerUuid) || player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }

    public ItemStack getConfiguredSellStack(int saleIndex) {
        if (saleIndex < 0 || saleIndex >= SALE_SLOT_COUNT) {
            return ItemStack.EMPTY;
        }

        return configInventory.getStackInSlot(getSellConfigSlot(saleIndex)).copy();
    }

    public ItemStack getConfiguredPriceStack(int saleIndex) {
        if (saleIndex < 0 || saleIndex >= SALE_SLOT_COUNT) {
            return ItemStack.EMPTY;
        }

        return configInventory.getStackInSlot(getPriceConfigSlot(saleIndex)).copy();
    }

    public int getMaxStockStackSize() {
        return maxStockStackSize;
    }

    public void setMaxStockStackSize(int maxStockStackSize) {
        this.maxStockStackSize = Math.max(64, maxStockStackSize);
        setChanged();
    }

    public int getConfiguredSaleStockCount(int saleIndex) {
        ItemStack configuredSellStack = getConfiguredSellStack(saleIndex);

        if (configuredSellStack.isEmpty()) {
            return 0;
        }

        int count = 0;

        for (int slot = 0; slot < stockInventory.getSlots(); slot++) {
            ItemStack stockStack = stockInventory.getStackInSlot(slot);

            if (ItemStack.isSameItemSameComponents(stockStack, configuredSellStack)) {
                count += stockStack.getCount();
            }
        }

        return count;
    }

    public boolean tryBuyConfiguredItem(Player player, int saleIndex) {
        ItemStack itemToSell = getConfiguredSellStack(saleIndex);
        ItemStack payment = getConfiguredPriceStack(saleIndex);

        if (itemToSell.isEmpty() || payment.isEmpty()) {
            player.sendOverlayMessage(
                    net.minecraft.network.chat.Component.literal("This sale slot is not configured.")
            );
            return false;
        }

        if (!hasItemInPlayerInventory(player, payment)) {
            player.sendOverlayMessage(
                    net.minecraft.network.chat.Component.literal(
                            "You need " + payment.getCount() + " x " + payment.getHoverName().getString() + "."
                    )
            );
            return false;
        }

        if (!hasStockItem(itemToSell)) {
            player.sendOverlayMessage(
                    net.minecraft.network.chat.Component.literal("This item is out of stock.")
            );
            return false;
        }

        if (!canInsertIntoOutput(itemToSell)) {
            player.sendOverlayMessage(
                    net.minecraft.network.chat.Component.literal("The output tray is full.")
            );
            return false;
        }

        if (!canInsertIntoCashbox(payment)) {
            player.sendOverlayMessage(
                    net.minecraft.network.chat.Component.literal("The vending machine cashbox is full.")
            );
            return false;
        }

        removeItemFromPlayerInventory(player, payment);
        removeStockItem(itemToSell);
        insertIntoOutput(itemToSell.copy());
        insertIntoCashbox(payment.copy());

        setChanged();

        player.sendOverlayMessage(
                net.minecraft.network.chat.Component.literal(
                        "Purchased " + itemToSell.getCount() + " x " + itemToSell.getHoverName().getString() + "."
                )
        );

        return true;
    }

    private boolean hasStockItem(ItemStack required) {
        int remaining = required.getCount();

        for (int slot = 0; slot < stockInventory.getSlots(); slot++) {
            ItemStack stack = stockInventory.getStackInSlot(slot);

            if (ItemStack.isSameItemSameComponents(stack, required)) {
                remaining -= stack.getCount();

                if (remaining <= 0) {
                    return true;
                }
            }
        }

        return false;
    }

    private void removeStockItem(ItemStack required) {
        int remaining = required.getCount();

        for (int slot = 0; slot < stockInventory.getSlots(); slot++) {
            if (remaining <= 0) {
                break;
            }

            ItemStack stack = stockInventory.getStackInSlot(slot);

            if (ItemStack.isSameItemSameComponents(stack, required)) {
                int toExtract = Math.min(remaining, stack.getCount());
                stockInventory.extractItem(slot, toExtract, false);
                remaining -= toExtract;
            }
        }
    }

    private boolean canInsertIntoOutput(ItemStack stackToInsert) {
        ItemStack remaining = stackToInsert.copy();

        for (int slot = 0; slot < outputInventory.getSlots(); slot++) {
            remaining = outputInventory.insertItem(slot, remaining, true);

            if (remaining.isEmpty()) {
                return true;
            }
        }

        return false;
    }

    private void insertIntoOutput(ItemStack stackToInsert) {
        ItemStack remaining = stackToInsert.copy();

        for (int slot = 0; slot < outputInventory.getSlots(); slot++) {
            remaining = outputInventory.insertItem(slot, remaining, false);

            if (remaining.isEmpty()) {
                return;
            }
        }
    }

    private boolean canInsertIntoCashbox(ItemStack stackToInsert) {
        ItemStack remaining = stackToInsert.copy();

        for (int slot = 0; slot < cashboxInventory.getSlots(); slot++) {
            remaining = cashboxInventory.insertItem(slot, remaining, true);

            if (remaining.isEmpty()) {
                return true;
            }
        }

        return false;
    }

    private void insertIntoCashbox(ItemStack stackToInsert) {
        ItemStack remaining = stackToInsert.copy();

        for (int slot = 0; slot < cashboxInventory.getSlots(); slot++) {
            remaining = cashboxInventory.insertItem(slot, remaining, false);

            if (remaining.isEmpty()) {
                return;
            }
        }
    }

    private boolean hasItemInPlayerInventory(Player player, ItemStack required) {
        int remaining = required.getCount();

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);

            if (ItemStack.isSameItemSameComponents(stack, required)) {
                remaining -= stack.getCount();

                if (remaining <= 0) {
                    return true;
                }
            }
        }

        return false;
    }

    private void removeItemFromPlayerInventory(Player player, ItemStack required) {
        int remaining = required.getCount();

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (remaining <= 0) {
                break;
            }

            ItemStack stack = player.getInventory().getItem(slot);

            if (ItemStack.isSameItemSameComponents(stack, required)) {
                int toRemove = Math.min(remaining, stack.getCount());
                stack.shrink(toRemove);
                remaining -= toRemove;

                if (stack.isEmpty()) {
                    player.getInventory().setItem(slot, ItemStack.EMPTY);
                }
            }
        }

        player.getInventory().setChanged();
    }

    private boolean isAllowedAutomationStockItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        if (isVendingMachineStack(stack)) {
            return false;
        }

        for (int saleIndex = 0; saleIndex < SALE_SLOT_COUNT; saleIndex++) {
            ItemStack configuredSellStack = getConfiguredSellStack(saleIndex);

            if (!configuredSellStack.isEmpty()
                    && ItemStack.isSameItemSameComponents(stack, configuredSellStack)) {
                return true;
            }
        }

        return false;
    }

    public void saveToItemStack(ItemStack stack, HolderLookup.Provider registries) {
        stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(getType(), saveCustomOnly(registries)));
    }

    public void loadFromItemStack(ItemStack stack, HolderLookup.Provider registries) {
        TypedEntityData<?> customData = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (customData != null) customData.loadInto(this, registries);
        setChanged();
    }

    private void writeInventory(ValueOutput output, String key, ItemStackHandler inventory) {
        ValueOutput.ValueOutputList items = output.childrenList(key);
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            ValueOutput entry = items.addChild();
            entry.putInt("Slot", i);
            entry.putInt("Count", stack.getCount());
            entry.store("Stack", ItemStack.CODEC, stack.copyWithCount(1));
        }
    }

    private void readInventory(ValueInput input, String key, ItemStackHandler inventory) {
        input.childrenList(key).ifPresent(items -> {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                inventory.setStackInSlotSilently(slot, ItemStack.EMPTY);
            }
            for (ValueInput entry : items) {
                int slot = entry.getIntOr("Slot", -1);
                if (slot < 0 || slot >= inventory.getSlots()) continue;
                ItemStack stack = entry.read("Stack", ItemStack.CODEC).orElse(ItemStack.EMPTY);
                int count = entry.getIntOr("Count", stack.getCount());
                inventory.setStackInSlotSilently(slot, stack.copyWithCount(count));
            }
        });
    }

    private void writeMachineData(ValueOutput output) {
        output.putInt("MaxStockStackSize", maxStockStackSize);
        output.putInt("SignPreset", signPreset);
        output.putString("OwnerUUID", ownerUuid == null ? "" : ownerUuid.toString());
        output.putString("OwnerName", ownerName == null ? "" : ownerName);
        writeInventory(output, "ConfigInventory", configInventory);
        writeInventory(output, "StockInventory", stockInventory);
        writeInventory(output, "OutputInventory", outputInventory);
        writeInventory(output, "CashboxInventory", cashboxInventory);
    }

    private void readMachineData(ValueInput input) {
        // Saved values below 64 are kept for parity with the original; the clamp keeps edited data from
        // blocking stock (<= 0) or overflowing the 16-bit per-sale stock count synced to the customer screen.
        maxStockStackSize = Mth.clamp(input.getIntOr("MaxStockStackSize", maxStockStackSize), 1, MAX_LOADED_STOCK_STACK_LIMIT);
        signPreset = Math.floorMod(input.getIntOr("SignPreset", signPreset), SIGN_PRESET_COUNT);
        ownerName = input.getStringOr("OwnerName", ownerName);
        input.getString("OwnerUUID").ifPresent(uuid -> {
            try {
                ownerUuid = uuid.isBlank() ? null : UUID.fromString(uuid);
            } catch (IllegalArgumentException ignored) {
                ownerUuid = null;
            }
        });
        readInventory(input, "ConfigInventory", configInventory);
        readInventory(input, "StockInventory", stockInventory);
        readInventory(input, "OutputInventory", outputInventory);
        readInventory(input, "CashboxInventory", cashboxInventory);
    }

    @Override protected void saveAdditional(ValueOutput output) { super.saveAdditional(output); writeMachineData(output); }
    @Override protected void loadAdditional(ValueInput input) { super.loadAdditional(input); readMachineData(input); }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

}
