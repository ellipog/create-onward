package com.zurrtum.create.client.infrastructure.command;

import com.mojang.brigadier.Command;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.BooleanArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.zurrtum.create.client.content.kinetics.KineticDebugger;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class ToggleDebugCommand {
    public static LiteralArgumentBuilder<SuggestionContext> register() {
        return ClientCommand.literal(
            "rainbowDebug", context -> {
                Component text = Component.literal("Rainbow Debug Utility is currently: ")
                    .append(boolToText(KineticDebugger.rainbowDebug));
                Minecraft.getInstance().gui.chatListener().handleSystemMessage(text, false);
                return Command.SINGLE_SUCCESS;
            }
        ).then(ClientCommand.argument(
            "status", BooleanArgument.bool(), context -> {
                KineticDebugger.rainbowDebug = BooleanArgument.getBool(context, "status");
                Component text = boolToText(KineticDebugger.rainbowDebug).append(Component.literal(
                    " Rainbow Debug Utility").withStyle(ChatFormatting.WHITE));
                Minecraft.getInstance().gui.chatListener().handleSystemMessage(text, false);
                return Command.SINGLE_SUCCESS;
            }
        ));
    }

    private static MutableComponent boolToText(boolean b) {
        if (b) {
            return Component.literal("enabled").withStyle(ChatFormatting.GREEN);
        }
        return Component.literal("disabled").withStyle(ChatFormatting.RED);
    }
}
