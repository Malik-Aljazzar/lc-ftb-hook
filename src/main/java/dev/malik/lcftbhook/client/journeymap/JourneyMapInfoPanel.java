package dev.malik.lcftbhook.client.journeymap;

import dev.malik.lcftbhook.client.map.ClaimInfoPanel;
import journeymap.api.v2.client.event.FullscreenMapEvent;
import journeymap.api.v2.client.event.FullscreenRenderEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * The claim info panel on JourneyMap's fullscreen map - the same panel as on Xaero's World Map
 * ({@link ClaimInfoPanel}): money summary, and the hovered chunk's owner, region, sale status and
 * protection. Also remembers the hovered block, which the right-click menu acts on.
 */
final class JourneyMapInfoPanel {
    /** Right of JourneyMap's zoom/search buttons on the left edge. */
    private static final int PANEL_X = 30;
    /** Below JourneyMap's own top toolbar. */
    private static final int PANEL_Y = 36;

    @Nullable
    private static BlockPos hovered;
    @Nullable
    private static ResourceKey<Level> hoveredDimension;

    private JourneyMapInfoPanel() {
    }

    static void onMouseMove(FullscreenMapEvent.MouseMoveEvent event) {
        BlockPos pos = event.getInfo() != null ? event.getInfo().getBlockPos() : event.getLocation();
        hovered = pos;
        hoveredDimension = pos != null ? event.getLevel() : null;
    }

    /**
     * A right click on the map: the popup menu that follows acts on exactly this block - the hover
     * position can lag behind when the mouse jumped straight to the click.
     */
    static void onClick(FullscreenMapEvent.ClickEvent event) {
        if (event.getButton() == 1 && event.getLocation() != null) {
            hovered = event.getLocation();
            hoveredDimension = event.getLevel();
        }
    }

    static void onRender(FullscreenRenderEvent event) {
        BlockPos pos = hovered;
        ClaimInfoPanel.render(event.getGraphics(), pos != null ? hoveredDimension : null,
                pos != null ? pos.getX() : 0, pos != null ? pos.getZ() : 0, PANEL_X, PANEL_Y);
    }

    @Nullable
    static BlockPos hoveredBlock() {
        return hovered;
    }

    @Nullable
    static ResourceKey<Level> hoveredDimension() {
        return hoveredDimension;
    }
}
