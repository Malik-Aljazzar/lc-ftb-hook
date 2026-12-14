package dev.malik.lcftbhook.client.journeymap;

import dev.malik.lcftbhook.client.ChunkActions;
import dev.malik.lcftbhook.client.ClientClaims;
import dev.malik.lcftbhook.data.ChunkPosKey;
import dev.malik.lcftbhook.data.ClaimedChunkInfo;
import journeymap.api.v2.client.event.PopupMenuEvent;
import journeymap.api.v2.client.fullscreen.ModPopupMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Region and marketplace actions ({@link ChunkActions}: assign to region, new region, manage
 * region, sell, buy, cancel listing, expropriate ...) for the chunk under the mouse, as a
 * sub-menu of JourneyMap's fullscreen right-click menu - the same actions Xaero's right-click
 * menu offers. The opened screens return to the map.
 */
final class JourneyMapChunkMenu {
    private JourneyMapChunkMenu() {
    }

    static void onPopupMenu(PopupMenuEvent.FullscreenPopupMenuEvent event) {
        BlockPos pos = JourneyMapInfoPanel.hoveredBlock();
        ResourceKey<Level> dimension = JourneyMapInfoPanel.hoveredDimension();
        if (pos == null || dimension == null) {
            return;
        }
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        ClaimedChunkInfo claim = ClientClaims.chunk(dimension, chunkX, chunkZ);
        if (claim == null) {
            return;
        }
        List<ChunkActions.ChunkAction> actions = ChunkActions.forSelection(
                List.of(ChunkPosKey.encode(dimension.location(), chunkX, chunkZ)), List.of(claim.teamId()));
        if (actions.isEmpty()) {
            return;
        }
        Screen map = event.getFullscreen().getScreen();
        ModPopupMenu menu = event.getPopupMenu().createSubItemList(Component.translatable("gui.lc_ftb_hook.map.menu").getString());
        for (ChunkActions.ChunkAction action : actions) {
            // JourneyMap closes its popup (back to the map) AFTER running the item's action, which
            // would replace a screen opened right away - so open it on the next task run instead.
            menu.addMenuItem(action.label().getString(), clicked -> Minecraft.getInstance().tell(() -> action.run().accept(map)));
        }
    }
}
