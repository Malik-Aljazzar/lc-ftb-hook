package dev.malik.lcftbhook.client.map;

import dev.malik.lcftbhook.client.ClientClaimPrices;
import dev.malik.lcftbhook.client.ProtectionInfoLines;
import dev.malik.lcftbhook.client.ProtectionInfoPanelRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * The info panel a world map shows on its left side: the always-visible money panel (claim price,
 * balance, force-load upkeep) and, below it, the hovered chunk's claim info (owner, region, sale
 * status, every protection field). Map-mod agnostic - Xaero and JourneyMap only say where the
 * mouse is and where the panel goes.
 */
public final class ClaimInfoPanel {
    private static final int MIN_PANEL_WIDTH = 170;

    private ClaimInfoPanel() {
    }

    /** @param dimension the map's dimension, or null when unknown (then only the money panel shows) */
    public static void render(GuiGraphics graphics, @Nullable ResourceKey<Level> dimension, int mouseBlockX, int mouseBlockZ,
                              int panelX, int panelY) {
        var moneyContent = new ProtectionInfoLines.Content(ClientClaimPrices.moneyLines(false), null);
        ProtectionInfoLines.Content content = dimension == null
                ? ProtectionInfoLines.Content.EMPTY
                : ProtectionInfoLines.build(dimension, mouseBlockX >> 4, mouseBlockZ >> 4);
        int width = ProtectionInfoPanelRenderer.width(MIN_PANEL_WIDTH, graphics.guiWidth() / 2 - panelX, moneyContent, content);

        int moneyHeight = ProtectionInfoPanelRenderer.height(moneyContent);
        int hoverPanelY = panelY;
        if (moneyHeight > 0) {
            ProtectionInfoPanelRenderer.draw(graphics, moneyContent, panelX, panelY, width);
            hoverPanelY = panelY + moneyHeight + 4;
        }
        ProtectionInfoPanelRenderer.draw(graphics, content, panelX, hoverPanelY, width);
    }
}
