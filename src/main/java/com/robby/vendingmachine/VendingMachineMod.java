package com.robby.vendingmachine;

import com.robby.vendingmachine.registry.ModBlockEntities;
import com.robby.vendingmachine.registry.ModBlocks;
import com.robby.vendingmachine.registry.ModItems;
import com.robby.vendingmachine.registry.ModMenus;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VendingMachineMod implements ModInitializer {
    public static final String MOD_ID = "vendingmachine";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModBlocks.register();
        ModItems.register();
        ModBlockEntities.register();
        ModMenus.register();
        ModBlocks.registerCreativeTabs();
        com.robby.vendingmachine.event.ModGameEvents.register();
        com.robby.vendingmachine.event.ModCapabilities.register();
        LOGGER.info("Vending Machine mod loading...");
    }
}
