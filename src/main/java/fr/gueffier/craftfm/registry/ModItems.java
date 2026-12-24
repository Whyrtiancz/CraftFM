package fr.gueffier.craftfm.registry;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.item.WalkmanItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CraftFM.MODID);

    // NeoForge 26.x: use registerItem so the ID is set on the Properties before the factory runs.
    public static final DeferredItem<WalkmanItem> WALKMAN = ITEMS.registerItem(
            "walkman",
            properties -> new WalkmanItem(properties.stacksTo(1))
    );
}
