package fr.gueffier.craftfm;

import com.mojang.blaze3d.platform.InputConstants;
import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.gui.CraftFMConfigScreen;
import fr.gueffier.craftfm.gui.CraftFMPlayerScreen;
import fr.gueffier.craftfm.gui.hud.MusicHudOverlay;
import fr.gueffier.craftfm.source.local.LocalMusicLibrary;
import fr.gueffier.craftfm.source.radio.RadioStationRegistry;
import fr.gueffier.craftfm.audio.LoopPlayer;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

@Mod(value = CraftFM.MODID, dist = Dist.CLIENT)
public class CraftFMClient {

    // Key mappings — use InputConstants.Key for the conflict-context-aware constructor
    public static final KeyMapping KEY_OPEN_PLAYER = new KeyMapping(
            "key.craftfm.open_player", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_M), "key.categories.craftfm");
    public static final KeyMapping KEY_PLAY_PAUSE = new KeyMapping(
            "key.craftfm.play_pause", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_PERIOD), "key.categories.craftfm");
    public static final KeyMapping KEY_NEXT = new KeyMapping(
            "key.craftfm.next_track", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_RIGHT_BRACKET), "key.categories.craftfm");
    public static final KeyMapping KEY_PREV = new KeyMapping(
            "key.craftfm.prev_track", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_LEFT_BRACKET), "key.categories.craftfm");
    public static final KeyMapping KEY_SWITCH_SOURCE = new KeyMapping(
            "key.craftfm.switch_source", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_N), "key.categories.craftfm");
    public static final KeyMapping KEY_VOL_UP = new KeyMapping(
            "key.craftfm.volume_up", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_KP_ADD), "key.categories.craftfm");
    public static final KeyMapping KEY_VOL_DOWN = new KeyMapping(
            "key.craftfm.volume_down", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_KP_SUBTRACT), "key.categories.craftfm");

    public CraftFMClient(ModContainer container, IEventBus modEventBus) {
        // Config screen: Mods → CraftFM → Config
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mc, parent) -> new CraftFMConfigScreen(parent));

        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(this::onRegisterKeyMappings);
        modEventBus.addListener(this::onRegisterGuiLayers);
        modEventBus.addListener(this::onSoundEngineLoad);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        LocalMusicLibrary.getInstance().initialise();
        RadioStationRegistry.getInstance().load();
        CraftFM.LOGGER.info("[CraftFM] Client setup complete");
    }

    /** Fired after each (re)start of Minecraft's sound engine, e.g. when the audio device changes. */
    private void onSoundEngineLoad(SoundEngineLoadEvent event) {
        if (AudioEngine.isInitialised()) AudioEngine.getInstance().onSoundEngineRestarted();
    }

    private void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KEY_OPEN_PLAYER);
        event.register(KEY_PLAY_PAUSE);
        event.register(KEY_NEXT);
        event.register(KEY_PREV);
        event.register(KEY_SWITCH_SOURCE);
        event.register(KEY_VOL_UP);
        event.register(KEY_VOL_DOWN);
    }

    private void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(CraftFM.MODID, "music_hud"),
                new MusicHudOverlay());
    }

    // ── Game-bus events (client tick, keyboard shortcuts) ──────────────────

    @EventBusSubscriber(modid = CraftFM.MODID, value = Dist.CLIENT)
    public static class GameEvents {

        @SubscribeEvent
        public static void onClientTickPost(ClientTickEvent.Post event) {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;

            if (KEY_OPEN_PLAYER.consumeClick()) {
                mc.setScreen(new CraftFMPlayerScreen(null));
            }

            if (KEY_PLAY_PAUSE.consumeClick() && AudioEngine.isInitialised()) {
                AudioEngine engine = AudioEngine.getInstance();
                switch (engine.getState()) {
                    case PLAYING -> engine.pause();
                    case PAUSED  -> engine.resume();
                    default -> {}
                }
            }

            if (KEY_NEXT.consumeClick()) LoopPlayer.next();
            if (KEY_PREV.consumeClick()) LoopPlayer.previous();
            if (KEY_SWITCH_SOURCE.consumeClick()) LoopPlayer.switchSource();

            if (KEY_VOL_UP.consumeClick() && AudioEngine.isInitialised()) {
                AudioEngine engine = AudioEngine.getInstance();
                engine.setVolume(Math.min(1.0f, engine.getVolume() + 0.05f));
            }
            if (KEY_VOL_DOWN.consumeClick() && AudioEngine.isInitialised()) {
                AudioEngine engine = AudioEngine.getInstance();
                engine.setVolume(Math.max(0.0f, engine.getVolume() - 0.05f));
            }
        }
    }
}
