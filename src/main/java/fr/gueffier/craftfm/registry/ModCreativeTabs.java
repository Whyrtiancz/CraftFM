package fr.gueffier.craftfm.registry;

import fr.gueffier.craftfm.CraftFM;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CraftFM.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CRAFTFM_TAB =
            CREATIVE_MODE_TABS.register("craftfm_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.craftfm"))
                    .icon(() -> ModItems.WALKMAN.get().getDefaultInstance())
                    .displayItems((params, output) -> output.accept(ModItems.WALKMAN.get()))
                    .build());
}
