package com.taczammobox;

import com.mojang.logging.LogUtils;
import com.taczammobox.registry.ModBlocks;
import com.taczammobox.registry.ModCreativeTabs;
import com.taczammobox.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(TaczAmmoBoxMod.MOD_ID)
public class TaczAmmoBoxMod {
    public static final String MOD_ID = "taczammobox";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TaczAmmoBoxMod(IEventBus modBus, ModContainer container) {
        LOGGER.info("[taczammobox] loading on 1.21.1 / NeoForge");
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModCreativeTabs.register(modBus);
    }
}
