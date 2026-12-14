package dev.malik.lcftbhook.client.xaero;

import dev.malik.lcftbhook.client.map.ClaimInfoPanel;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Fixed-position info panel on the left side of the World Map, shown while
 * hovering a claimed chunk - replaces ftbxaerocompat's plain bottom-center
 * tooltip (suppressed in {@link dev.malik.lcftbhook.mixin.client.xaero.ClaimsHighlighterTooltipMixin})
 * with owner (+ skin head for private owners), region, for-sale status/price,
 * and every protection property. The panel itself is map-mod agnostic
 * ({@link ClaimInfoPanel}, also used on JourneyMap).
 * <p>
 * Plain (non-mixin) class - see {@code XaeroMarketplaceMenu}'s javadoc for
 * why {@code GuiMapClaimInfoPanelMixin} only calls into this via reflection
 * instead of containing this logic itself.
 */
public final class XaeroClaimInfoPanel {
    static final int PANEL_X = 8;
    static final int PANEL_Y = 60;

    private XaeroClaimInfoPanel() {
    }

    public static void render(GuiGraphics graphics, int mouseBlockPosX, int mouseBlockPosZ) {
        ClaimInfoPanel.render(graphics, XaeroMapDimension.current(), mouseBlockPosX, mouseBlockPosZ, PANEL_X, PANEL_Y);
    }
}
