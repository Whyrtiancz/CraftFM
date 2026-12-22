package fr.gueffier.craftfm;

import com.mojang.logging.LogUtils;
import fr.gueffier.craftfm.network.ModNetwork;
import fr.gueffier.craftfm.registry.ModCreativeTabs;
import fr.gueffier.craftfm.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(CraftFM.MODID)
public class CraftFM {

    public static final String MODID = "craftfm";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CraftFM(IEventBus modEventBus, ModContainer modContainer) {
        // Register items and creative tab
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        // Register CLIENT-only config (all features are client-side)
        modContainer.registerConfig(ModConfig.Type.CLIENT, CraftFMConfig.SPEC);

        LOGGER.info("[CraftFM] Mod initialised");
    }
}
