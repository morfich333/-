package dev.alphaecho;

import dev.alphaecho.network.AlphaNetwork;
import dev.alphaecho.registry.ModBlocks;
import dev.alphaecho.registry.ModItems;
import dev.alphaecho.registry.ModTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(AlphaEchoMod.MOD_ID)
public class AlphaEchoMod {
    public static final String MOD_ID = "alphaecho";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public AlphaEchoMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModTabs.TABS.register(modBus);

        modBus.addListener(this::onCommonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, AlphaEchoConfig.SPEC);
        LOGGER.info("Alpha Echo loaded.");
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(AlphaNetwork::register);
    }
}
