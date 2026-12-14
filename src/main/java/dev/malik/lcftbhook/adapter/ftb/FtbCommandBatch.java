package dev.malik.lcftbhook.adapter.ftb;

import dev.malik.lcftbhook.bank.ClaimBatchContext;
import dev.malik.lcftbhook.util.Guard;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/**
 * Wraps FTB Chunks' {@code /ftbchunks claim|unclaim [radius]} in a claim batch: FTB only prints
 * "Claimed chunks: N", so without a batch every refused chunk of an area printed its own line and a
 * rank refusal printed nothing at all. Now one summary follows the command (paid/refunded total,
 * how many chunks lacked money and whose account, why the rest was refused).
 */
public final class FtbCommandBatch {
    private FtbCommandBatch() {
    }

    public static int run(CommandSourceStack source, ClaimBatchContext.Operation operation, Supplier<Integer> command) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !FtbIntegration.isActive() || ClaimBatchContext.isExecuting()) {
            return command.get();
        }
        Guard.run("FTB command claim batch start", () -> ClaimBatchContext.beginCommandExecution(operation, player.getUUID()));
        try {
            return command.get();
        } finally {
            // Always closes the batch - also when the command throws - so no later claim is silently batched.
            Guard.run("FTB command claim summary", () -> ClaimBatchContext.flush(player));
        }
    }
}
