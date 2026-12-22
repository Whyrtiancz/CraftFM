package fr.gueffier.craftfm.registry;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.item.WalkmanItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CraftFM.MODID);

    public static final DeferredItem<WalkmanItem> WALKMAN = ITEMS.register(
            "walkman",
            () -> new WalkmanItem(new Item.Properties().stacksTo(1))
    );
}
