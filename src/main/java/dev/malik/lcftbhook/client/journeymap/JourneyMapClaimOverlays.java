package dev.malik.lcftbhook.client.journeymap;

import dev.malik.lcftbhook.client.ClientClaims;
import dev.malik.lcftbhook.client.ClientPublicRegions;
import dev.malik.lcftbhook.client.ClientRegionMembership;
import dev.malik.lcftbhook.client.ClientRegions;
import dev.malik.lcftbhook.data.ChunkPosKey;
import dev.malik.lcftbhook.data.ClaimedChunkInfo;
import dev.malik.lcftbhook.data.Region;
import dev.malik.lcftbhook.data.TeamDisplayInfo;
import dev.malik.lcftbhook.port.map.ChunkHighlightResolver;
import dev.malik.lcftbhook.port.map.MarketplaceHighlight;
import journeymap.api.v2.client.display.Overlay;
import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.model.MapPolygonWithHoles;
import journeymap.api.v2.client.model.ShapeProperties;
import journeymap.api.v2.client.util.PolygonHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Builds the JourneyMap overlays from the synced claim data (map-mod agnostic answers from
 * {@link ChunkHighlightResolver}, rendering choices here):
 * <ul>
 *   <li>each team's land as merged polygons in the team color (hover title = team),</li>
 *   <li>region borders inside a team's land, as thin white outlines (hover title = team + region),</li>
 *   <li>per-chunk status on top: orange = for sale and buyable by you, purple = your private chunk,
 *   blue = someone else's private chunk, red outline = force-loaded or force-load pending - the
 *   same colors as on Xaero's World Map.</li>
 * </ul>
 */
final class JourneyMapClaimOverlays {
    private static final int ORANGE_RGB = 0xFF9800;
    private static final int PURPLE_RGB = 0x9C27B0;
    private static final int BLUE_RGB = 0x2196F3;
    private static final int FORCE_LOAD_RED_RGB = 0xF44336;
    private static final int BORDER_RGB = 0xFFFFFF;
    /** Map polygons are 2D; JourneyMap only uses Y for underground slices. */
    private static final int POLYGON_Y = 64;
    private static final String GROUP = "Claims";

    private record TeamKey(ResourceKey<Level> dimension, UUID team) {
    }

    private record RegionKey(ResourceKey<Level> dimension, UUID team, @Nullable UUID region) {
    }

    private JourneyMapClaimOverlays() {
    }

    /**
     * Everything the overlays show, as one number: a sync that changed nothing visible (most
     * pending-state and ownership syncs) then skips the polygon merging and JourneyMap's
     * re-render. Order-independent (summed per chunk), so equal snapshots always match.
     */
    static int fingerprint() {
        int sum = 0;
        for (Map.Entry<String, ClaimedChunkInfo> entry : ClientClaims.allChunks().entrySet()) {
            String key = entry.getKey();
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ChunkPosKey.dimension(key));
            int x = ChunkPosKey.x(key);
            int z = ChunkPosKey.z(key);
            UUID team = entry.getValue().teamId();
            UUID region = ClientRegionMembership.rawRegionOf(key);
            TeamDisplayInfo info = ClientClaims.team(team);
            sum += Objects.hash(key, team, region, regionName(team, region), info,
                    ChunkHighlightResolver.marketplaceHighlight(dimension, x, z),
                    ChunkHighlightResolver.isForceLoadWanted(dimension, x, z), entry.getValue().forceLoaded());
        }
        return 31 * sum + ClientClaims.allChunks().size();
    }

    static List<Overlay> build() {
        Map<TeamKey, List<ChunkPos>> teamLand = new HashMap<>();
        Map<RegionKey, List<ChunkPos>> regionLand = new HashMap<>();
        List<Overlay> statusOverlays = new ArrayList<>();
        for (Map.Entry<String, ClaimedChunkInfo> entry : ClientClaims.allChunks().entrySet()) {
            String key = entry.getKey();
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, ChunkPosKey.dimension(key));
            ChunkPos pos = new ChunkPos(ChunkPosKey.x(key), ChunkPosKey.z(key));
            UUID team = entry.getValue().teamId();
            teamLand.computeIfAbsent(new TeamKey(dimension, team), k -> new ArrayList<>()).add(pos);
            regionLand.computeIfAbsent(new RegionKey(dimension, team, ClientRegionMembership.rawRegionOf(key)), k -> new ArrayList<>()).add(pos);
            addStatusOverlay(statusOverlays, dimension, pos);
        }
        List<Overlay> overlays = new ArrayList<>();
        teamLand.forEach((team, chunks) -> addTeamLand(overlays, team, chunks));
        addRegionBorders(overlays, regionLand);
        overlays.addAll(statusOverlays);
        return overlays;
    }

    private static void addTeamLand(List<Overlay> overlays, TeamKey team, List<ChunkPos> chunks) {
        TeamDisplayInfo info = ClientClaims.team(team.team());
        int rgb = info != null ? info.color() & 0xFFFFFF : 0xAAAAAA;
        ShapeProperties shape = new ShapeProperties()
                .setFillColor(rgb).setFillOpacity(0.22F)
                .setStrokeColor(rgb).setStrokeOpacity(0.9F).setStrokeWidth(2.0F);
        String title = info != null ? info.name() : "?";
        for (MapPolygonWithHoles polygon : PolygonHelper.createChunksPolygon(chunks, POLYGON_Y)) {
            overlays.add(new PolygonOverlay(JourneyMapIntegration.MOD_ID, team.dimension(), shape, polygon)
                    .setOverlayGroupName(GROUP).setTitle(title).setDisplayOrder(100));
        }
    }

    /** Only teams whose land in that dimension spans more than one region get borders. */
    private static void addRegionBorders(List<Overlay> overlays, Map<RegionKey, List<ChunkPos>> regionLand) {
        Map<TeamKey, Integer> regionsPerTeam = new HashMap<>();
        regionLand.keySet().forEach(region -> regionsPerTeam.merge(new TeamKey(region.dimension(), region.team()), 1, Integer::sum));
        ShapeProperties shape = new ShapeProperties()
                .setFillOpacity(0.0F)
                .setStrokeColor(BORDER_RGB).setStrokeOpacity(0.75F).setStrokeWidth(1.0F);
        regionLand.forEach((region, chunks) -> {
            if (regionsPerTeam.getOrDefault(new TeamKey(region.dimension(), region.team()), 0) < 2) {
                return;
            }
            String title = teamName(region.team()) + " · " + regionName(region.team(), region.region());
            for (MapPolygonWithHoles polygon : PolygonHelper.createChunksPolygon(chunks, POLYGON_Y)) {
                overlays.add(new PolygonOverlay(JourneyMapIntegration.MOD_ID, region.dimension(), shape, polygon)
                        .setOverlayGroupName(GROUP).setTitle(title).setDisplayOrder(110));
            }
        });
    }

    private static void addStatusOverlay(List<Overlay> overlays, ResourceKey<Level> dimension, ChunkPos pos) {
        MarketplaceHighlight marketplace = ChunkHighlightResolver.marketplaceHighlight(dimension, pos.x, pos.z);
        boolean forceLoad = ChunkHighlightResolver.isForceLoadWanted(dimension, pos.x, pos.z);
        if (marketplace == MarketplaceHighlight.NONE && !forceLoad) {
            return;
        }
        int fillRgb = marketplaceRgb(marketplace);
        ShapeProperties shape = new ShapeProperties()
                .setFillColor(fillRgb != 0 ? fillRgb : FORCE_LOAD_RED_RGB).setFillOpacity(fillRgb != 0 ? 0.45F : 0.15F)
                .setStrokeColor(forceLoad ? FORCE_LOAD_RED_RGB : fillRgb).setStrokeOpacity(0.95F).setStrokeWidth(forceLoad ? 2.5F : 1.5F);
        overlays.add(new PolygonOverlay(JourneyMapIntegration.MOD_ID, dimension, shape,
                PolygonHelper.createChunkPolygon(pos.x, POLYGON_Y, pos.z))
                .setOverlayGroupName(GROUP).setTitle(statusTitle(dimension, pos, marketplace, forceLoad)).setDisplayOrder(120));
    }

    private static int marketplaceRgb(MarketplaceHighlight highlight) {
        return switch (highlight) {
            case OWNED_BY_VIEWER -> PURPLE_RGB;
            case BUYABLE -> ORANGE_RGB;
            case OWNED_BY_OTHER -> BLUE_RGB;
            case NONE -> 0;
        };
    }

    private static String statusTitle(ResourceKey<Level> dimension, ChunkPos pos, MarketplaceHighlight marketplace, boolean forceLoad) {
        List<String> parts = new ArrayList<>();
        UUID team = ClientClaims.ownerTeam(dimension, pos.x, pos.z);
        if (team != null) {
            parts.add(teamName(team));
        }
        if (marketplace != MarketplaceHighlight.NONE) {
            parts.add(Component.translatable("gui.lc_ftb_hook.map.status." + marketplace.name().toLowerCase(java.util.Locale.ROOT)).getString());
        }
        if (forceLoad) {
            ClaimedChunkInfo claim = ClientClaims.chunk(dimension, pos.x, pos.z);
            boolean active = claim != null && claim.forceLoaded();
            parts.add(Component.translatable(active ? "gui.lc_ftb_hook.map.status.force_loaded"
                    : "gui.lc_ftb_hook.map.status.force_load_pending").getString());
        }
        return String.join(" · ", parts);
    }

    private static String teamName(UUID team) {
        TeamDisplayInfo info = ClientClaims.team(team);
        return info != null ? info.name() : "?";
    }

    /** Own team's regions are synced in full; other teams' only where public (marketplace). */
    private static String regionName(UUID team, @Nullable UUID regionId) {
        Region region = regionId == null ? defaultRegion(team) : regionById(regionId);
        return region != null ? region.name() : Region.DEFAULT_NAME;
    }

    @Nullable
    private static Region regionById(UUID regionId) {
        Region own = ClientRegions.get(regionId);
        return own != null ? own : ClientPublicRegions.get(regionId);
    }

    @Nullable
    private static Region defaultRegion(UUID team) {
        if (Objects.equals(team, ClientClaims.ownTeam())) {
            return ClientRegions.getDefault();
        }
        return ClientPublicRegions.getDefaultFor(team);
    }
}
