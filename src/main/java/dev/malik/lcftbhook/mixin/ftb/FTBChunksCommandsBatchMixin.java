package dev.malik.lcftbhook.mixin.ftb;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ftb.mods.ftbteams.api.Team;
import dev.malik.lcftbhook.adapter.ftb.FtbCommandBatch;
import dev.malik.lcftbhook.bank.ClaimBatchContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/**
 * One summary per {@code /ftbchunks claim|unclaim [radius]} - see {@link FtbCommandBatch}.
 * {@code require = 0}: purely a messaging improvement, so a changed command method in a future
 * FTB Chunks only loses the summary, never the game start.
 */
@Mixin(targets = "dev.ftb.mods.ftbchunks.FTBChunksCommands", remap = false)
public abstract class FTBChunksCommandsBatchMixin {
    @WrapMethod(method = "claim(Lnet/minecraft/commands/CommandSourceStack;Ldev/ftb/mods/ftbteams/api/Team;ILnet/minecraft/server/level/ColumnPos;Lnet/minecraft/world/level/Level;)I",
            remap = false, require = 0)
    private static int lcFtbHook$batchClaimCommand(CommandSourceStack source, Team team, int radius, ColumnPos anchor, Level level,
                                                   Operation<Integer> original) {
        return FtbCommandBatch.run(source, ClaimBatchContext.Operation.CLAIM, () -> original.call(source, team, radius, anchor, level));
    }

    @WrapMethod(method = "unclaim(Lnet/minecraft/commands/CommandSourceStack;Ldev/ftb/mods/ftbteams/api/Team;ILnet/minecraft/server/level/ColumnPos;Lnet/minecraft/world/level/Level;)I",
            remap = false, require = 0)
    private static int lcFtbHook$batchUnclaimCommand(CommandSourceStack source, Team team, int radius, ColumnPos anchor, Level level,
                                                     Operation<Integer> original) {
        return FtbCommandBatch.run(source, ClaimBatchContext.Operation.UNCLAIM, () -> original.call(source, team, radius, anchor, level));
    }
}
