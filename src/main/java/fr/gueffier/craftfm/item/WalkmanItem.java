package fr.gueffier.craftfm.item;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.PlaybackState;
import fr.gueffier.craftfm.audio.TrackInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public class WalkmanItem extends Item implements ICurioItem {

    public WalkmanItem(Properties properties) {
        super(properties);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        // Audio engine tick is handled centrally in AudioTickHandler on the render thread.
        // This hook only fires server-side logic (none needed currently).
    }

    /** Right-clicking with the Walkman in hand puts it in its slot, like armor. */
    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        if (slotContext.entity().level().isClientSide()) {
            CraftFM.LOGGER.debug("[CraftFM] Walkman equipped");
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (slotContext.entity().level().isClientSide()) {
            CraftFM.LOGGER.debug("[CraftFM] Walkman unequipped");
            if (AudioEngine.isInitialised()) {
                AudioEngine.getInstance().stop();
            }
        }
    }

    /** Renders the enchantment glint when music is actively playing. */
    @Override
    public boolean isFoil(ItemStack stack) {
        if (AudioEngine.isInitialised()) {
            return AudioEngine.getInstance().getState() == PlaybackState.PLAYING;
        }
        return false;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (AudioEngine.isInitialised()) {
            TrackInfo track = AudioEngine.getInstance().getCurrentTrack();
            PlaybackState state = AudioEngine.getInstance().getState();

            if (track != null && state == PlaybackState.PLAYING) {
                tooltip.accept(Component.translatable("craftfm.walkman.tooltip.playing", track.toShortString()));
            } else if (track != null && state == PlaybackState.PAUSED) {
                tooltip.accept(Component.translatable("craftfm.walkman.tooltip.paused", track.toShortString()));
            } else {
                tooltip.accept(Component.translatable("craftfm.walkman.tooltip.equip"));
            }
        } else {
            tooltip.accept(Component.translatable("craftfm.walkman.tooltip.equip"));
        }
    }
}
