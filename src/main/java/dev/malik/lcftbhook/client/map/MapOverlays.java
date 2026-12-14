package dev.malik.lcftbhook.client.map;

import dev.malik.lcftbhook.client.xaero.XaeroHighlightRefresh;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * "Synced claim data changed, redraw the map overlays" - one entry point for every map
 * integration, so the client data holders don't know which map mods exist. Xaero's refresh
 * guards itself (checks for Xaero World Map); other integrations register a refresher once their
 * map mod has initialized them (JourneyMap: {@code JourneyMapIntegration.init}), so no class of an
 * absent or incompatible map mod is ever loaded from here.
 */
public final class MapOverlays {
    private static final List<Runnable> REFRESHERS = new CopyOnWriteArrayList<>();

    private MapOverlays() {
    }

    /** Called by a map integration when its map mod initialized it. */
    public static void register(Runnable refresher) {
        REFRESHERS.add(refresher);
    }

    /** Only these chunks changed (Xaero invalidates just their tiles; others rebuild). */
    public static void refresh(Collection<String> chunkKeys) {
        XaeroHighlightRefresh.refresh(chunkKeys);
        REFRESHERS.forEach(Runnable::run);
    }

    public static void refreshAll() {
        XaeroHighlightRefresh.refreshAll();
        REFRESHERS.forEach(Runnable::run);
    }
}
