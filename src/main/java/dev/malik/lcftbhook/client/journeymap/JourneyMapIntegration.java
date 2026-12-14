package dev.malik.lcftbhook.client.journeymap;

import dev.malik.lcftbhook.LCFtbHook;
import dev.malik.lcftbhook.client.map.MapOverlays;
import dev.malik.lcftbhook.util.Guard;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.display.Overlay;
import journeymap.api.v2.client.event.MappingEvent;
import journeymap.api.v2.common.event.ClientEventRegistry;
import journeymap.api.v2.common.event.FullscreenEventRegistry;
import net.minecraft.client.Minecraft;

import javax.annotation.Nullable;

/**
 * JourneyMap adapter of the map integration: draws every claim (team colors, region borders,
 * marketplace and force-load status - {@link JourneyMapClaimOverlays}), the claim info panel while
 * hovering ({@link JourneyMapInfoPanel}) and the region/marketplace actions in the fullscreen map's
 * right-click menu ({@link JourneyMapChunkMenu}). All data comes from this mod's own client sync,
 * so it works with every claim mod (FTB Chunks, Open Parties and Claims) - neither of them draws
 * claims on JourneyMap itself.
 * <p>
 * Everything JourneyMap calls into is guarded: an exception here must never break JourneyMap.
 */
public final class JourneyMapIntegration {
    static final String MOD_ID = LCFtbHook.MOD_ID;

    @Nullable
    private static IClientAPI api;
    private static boolean mapping;
    private static boolean refreshQueued;
    /** Fingerprint of what the shown overlays were built from; null = nothing shown. */
    @Nullable
    private static Integer shownFingerprint;

    private JourneyMapIntegration() {
    }

    static void init(IClientAPI clientApi) {
        api = clientApi;
        ClientEventRegistry.MAPPING_EVENT.subscribe(MOD_ID, event -> Guard.run("JourneyMap mapping event", () -> onMapping(event)));
        FullscreenEventRegistry.FULLSCREEN_MAP_MOVE_EVENT.subscribe(MOD_ID,
                event -> Guard.run("JourneyMap mouse move", () -> JourneyMapInfoPanel.onMouseMove(event)));
        FullscreenEventRegistry.FULLSCREEN_MAP_CLICK_EVENT.subscribe(MOD_ID,
                event -> Guard.run("JourneyMap map click", () -> JourneyMapInfoPanel.onClick(event)));
        FullscreenEventRegistry.FULLSCREEN_RENDER_EVENT.subscribe(MOD_ID,
                event -> Guard.run("JourneyMap info panel", () -> JourneyMapInfoPanel.onRender(event)));
        FullscreenEventRegistry.FULLSCREEN_POPUP_MENU_EVENT.subscribe(MOD_ID,
                event -> Guard.run("JourneyMap chunk menu", () -> JourneyMapChunkMenu.onPopupMenu(event)));
        MapOverlays.register(JourneyMapIntegration::requestRefresh);
        LCFtbHook.LOGGER.info("JourneyMap integration active: claims, regions, marketplace and force-loads on the map");
    }

    /** Synced claim data changed: rebuild the overlays once, on the next client tick. */
    static void requestRefresh() {
        if (api == null || refreshQueued) {
            return;
        }
        refreshQueued = true;
        Minecraft.getInstance().execute(() -> {
            refreshQueued = false;
            Guard.run("JourneyMap overlay rebuild", JourneyMapIntegration::rebuild);
        });
    }

    private static void onMapping(MappingEvent event) {
        mapping = event.getStage() == MappingEvent.Stage.MAPPING_STARTED;
        shownFingerprint = null;
        if (mapping) {
            rebuild();
        } else if (api != null) {
            api.removeAll(MOD_ID);
        }
    }

    private static void rebuild() {
        IClientAPI clientApi = api;
        if (clientApi == null || !mapping) {
            return;
        }
        int fingerprint = JourneyMapClaimOverlays.fingerprint();
        if (shownFingerprint != null && shownFingerprint == fingerprint) {
            return;
        }
        clientApi.removeAll(MOD_ID);
        shownFingerprint = null;
        for (Overlay overlay : JourneyMapClaimOverlays.build()) {
            try {
                clientApi.show(overlay);
            } catch (Exception e) {
                LCFtbHook.LOGGER.warn("JourneyMap refused a claim overlay: {}", e.toString());
                return;
            }
        }
        shownFingerprint = fingerprint;
    }
}
