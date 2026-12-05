package com.robby.vendingmachine.item;

import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class VendingMachineBlockItem extends BlockItem {
    public VendingMachineBlockItem(Block block, Item.Properties properties) { super(block, properties); }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flags) {
        super.appendHoverText(stack, context, display, tooltip, flags);
        TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) {
            tooltip.accept(Component.literal("New vending machine").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.accept(Component.literal("Contains saved vending machine data").withStyle(ChatFormatting.GOLD));
        if (data.contains("OwnerName")) {
            String owner = data.getUnsafe().getStringOr("OwnerName", "");
            if (!owner.isBlank()) tooltip.accept(Component.literal("Owner: " + owner).withStyle(ChatFormatting.YELLOW));
        }
        if (data.contains("StockInventory") || data.contains("CashboxInventory") || data.contains("ConfigInventory")) {
            tooltip.accept(Component.literal("Keeps config, inventory, and cashbox").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
