package fr.gueffier.craftfm.audio;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Drives the OpenAL buffer pool on the render/client thread and enforces
 * the rule that audio only plays while the Walkman is equipped.
 *
 * ClientTickEvent is in the client event package; it fires on the client thread
 * which is also the OpenAL context owner in Minecraft.
 */
@EventBusSubscriber(modid = CraftFM.MODID, value = Dist.CLIENT)
public class AudioTickHandler {

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (!AudioEngine.isInitialised()) return;

        AudioEngine engine = AudioEngine.getInstance();

        // Stop audio if the Walkman is no longer equipped
        if (engine.getState() != PlaybackState.STOPPED && !isWalkmanEquipped(mc.player)) {
            engine.stop();
            return;
        }

        // Drive PCM → OpenAL pipeline (must stay on the render/client thread)
        engine.tick();
    }

    @SuppressWarnings("deprecation")
    private static boolean isWalkmanEquipped(Player player) {
        return CuriosApi.getCuriosHelper()
                .findFirstCurio(player, ModItems.WALKMAN.get())
                .isPresent();
    }
}
