package dev.malik.lcftbhook.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import dev.malik.lcftbhook.util.MoneyAmount;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * The {@code <amount>} of the bank commands: the notation the mod prints ("2d4e") or a plain number
 * of the smallest coin ("24000", as before 4.6.0). One word, so arguments after it still work.
 */
final class MoneyArgument {
    static final String NAME = "amount";

    private static final DynamicCommandExceptionType INVALID = new DynamicCommandExceptionType(
            input -> Component.translatable("message.lc_ftb_hook.amount_invalid", input));

    private MoneyArgument() {
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> amount() {
        return Commands.argument(NAME, StringArgumentType.word());
    }

    static long get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String raw = StringArgumentType.getString(context, NAME);
        return MoneyAmount.parse(raw).orElseThrow(() -> INVALID.create(raw));
    }
}
