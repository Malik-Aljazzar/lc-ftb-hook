package dev.malik.lcftbhook.client.journeymap;

import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.common.JourneyMapPlugin;

/**
 * JourneyMap finds this class by its annotation and only instantiates it when JourneyMap is
 * installed - nothing else in the mod references JourneyMap types unless JourneyMap is loaded
 * (see {@link dev.malik.lcftbhook.client.map.MapOverlays}). Keep it free of static client state:
 * JourneyMap may scan plugins on a dedicated server too, it only initializes client plugins on
 * the client.
 */
@JourneyMapPlugin(apiVersion = "2.0.0")
public final class LcJourneyMapPlugin implements IClientPlugin {
    @Override
    public String getModId() {
        return JourneyMapIntegration.MOD_ID;
    }

    @Override
    public void initialize(IClientAPI api) {
        JourneyMapIntegration.init(api);
    }
}
