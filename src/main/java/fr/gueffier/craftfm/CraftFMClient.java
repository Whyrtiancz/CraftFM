package fr.gueffier.craftfm;

import com.mojang.blaze3d.platform.InputConstants;
import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.PlaybackState;
import fr.gueffier.craftfm.gui.CraftFMConfigScreen;
import fr.gueffier.craftfm.gui.CraftFMPlayerScreen;
import fr.gueffier.craftfm.gui.hud.MusicHudOverlay;
import fr.gueffier.craftfm.source.local.LocalMusicLibrary;
import fr.gueffier.craftfm.source.radio.RadioStationRegistry;
import fr.gueffier.craftfm.audio.LoopPlayer;
import fr.gueffier.craftfm.audio.VolumeControl;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@Mod(value = CraftFM.MODID, dist = Dist.CLIENT)
public class CraftFMClient {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CraftFM.MODID, "categories.craftfm"));

    // Key mappings — use InputConstants.Key for the conflict-context-aware constructor
    public static final KeyMapping KEY_OPEN_PLAYER = new KeyMapping(
            "key.craftfm.open_player", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_M), CATEGORY);
    public static final KeyMapping KEY_PLAY_PAUSE = new KeyMapping(
            "key.craftfm.play_pause", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_PERIOD), CATEGORY);
    public static final KeyMapping KEY_NEXT = new KeyMapping(
            "key.craftfm.next_track", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RBRACKET), CATEGORY);
    public static final KeyMapping KEY_PREV = new KeyMapping(
            "key.craftfm.prev_track", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_LBRACKET), CATEGORY);
    public static final KeyMapping KEY_SWITCH_SOURCE = new KeyMapping(
            "key.craftfm.switch_source", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_N), CATEGORY);
    public static final KeyMapping KEY_VOL_UP = new KeyMapping(
            "key.craftfm.volume_up", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_ADD), CATEGORY);
    public static final KeyMapping KEY_VOL_DOWN = new KeyMapping(
            "key.craftfm.volume_down", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_MINUS), CATEGORY);

    public CraftFMClient(ModContainer container, IEventBus modEventBus) {
        // Config screen: Mods → CraftFM → Config
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mc, parent) -> new CraftFMConfigScreen(parent));

        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(this::onRegisterKeyMappings);
        modEventBus.addListener(this::onRegisterHudLayers);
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

    private void onRegisterHudLayers(RegisterHudLayersEvent event) {
        event.registerAboveAll(
                Identifier.fromNamespaceAndPath(CraftFM.MODID, "music_hud"),
                new MusicHudOverlay());
    }

    // ── Game-bus events (client tick, keyboard shortcuts) ──────────────────

    @EventBusSubscriber(modid = CraftFM.MODID, value = Dist.CLIENT)
    public static class GameEvents {

        /**
         * Suppress MC background music while CraftFM is active.
         * Setting music to null stops any playing MC track and prevents new ones.
         * Jukeboxes use SoundSource.RECORD and are unaffected.
         */
        @SubscribeEvent
        public static void onSelectMusic(SelectMusicEvent event) {
            if (AudioEngine.isInitialised()
                    && AudioEngine.getInstance().getState() != PlaybackState.STOPPED) {
                event.overrideMusic(null);
            }
        }

        @SubscribeEvent
        public static void onClientTickPost(ClientTickEvent.Post event) {
            VolumeControl.tick();

            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null || mc.gui.screen() != null) return;

            if (KEY_OPEN_PLAYER.consumeClick()) {
                mc.gui.setScreen(new CraftFMPlayerScreen(null));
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

            // Holding the key gives several clicks per tick
            while (KEY_VOL_UP.consumeClick()) VolumeControl.increase();
            while (KEY_VOL_DOWN.consumeClick()) VolumeControl.decrease();
        }
    }
}
