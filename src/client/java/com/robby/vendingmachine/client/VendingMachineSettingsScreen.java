package com.robby.vendingmachine.client;

import com.robby.vendingmachine.menu.VendingMachineSettingsMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class VendingMachineSettingsScreen extends AbstractContainerScreen<VendingMachineSettingsMenu> {
    private static final String[] SIGN_NAMES = {
            "Ingots",
            "Food",
            "Tools",
            "Ores",
            "Blocks",
            "Magic",
            "General"
    };

    public VendingMachineSettingsScreen(VendingMachineSettingsMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 96);


        this.titleLabelX = 8;
        this.titleLabelY = 6;

        this.inventoryLabelX = 8;
        this.inventoryLabelY = 1000; // hidden/offscreen because this screen has no inventory slots
    }

    @Override
    protected void init() {
        super.init();

        this.addRenderableWidget(
                Button.builder(
                                Component.literal("<"),
                                button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0)
                        )
                        .bounds(this.leftPos + 18, this.topPos + 42, 24, 20)
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(
                                Component.literal(">"),
                                button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 1)
                        )
                        .bounds(this.leftPos + 134, this.topPos + 42, 24, 20)
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(
                                Component.literal("Back"),
                                button -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 999)
                        )
                        .bounds(this.leftPos + 68, this.topPos + 68, 40, 20)
                        .build()
        );
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
        int x = this.leftPos;
        int y = this.topPos;

        guiGraphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF2F2F2F);
        guiGraphics.fill(x + 4, y + 4, x + this.imageWidth - 4, y + 18, 0xFF3F3F3F);

        guiGraphics.fill(x + 8, y + 26, x + this.imageWidth - 8, y + 64, 0xFF1F2730);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        guiGraphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFFFF, false);

        guiGraphics.text(this.font, Component.literal("Display Sign"), 12, 28, 0xFFA0C8FF, false);

        String signName = getSignName(this.menu.getSignPreset());
        int textWidth = this.font.width(signName);

        guiGraphics.text(
                this.font,
                Component.literal(signName),
                (this.imageWidth - textWidth) / 2,
                48,
                0xFFFFFFFF,
                false
        );
    }

    private String getSignName(int index) {
        if (index < 0 || index >= SIGN_NAMES.length) {
            return SIGN_NAMES[0];
        }

        return SIGN_NAMES[index];
    }
}