package com.zurrtum.create.client.infrastructure.command;

import com.mojang.brigadier.Command;
import net.minecraft.commands.arguments.FloatArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.zurrtum.create.client.content.trains.CameraDistanceModifier;
import net.minecraft.commands.suggestions.SuggestionContext;

public class CameraDistanceCommand {
    public static LiteralArgumentBuilder<SuggestionContext> register() {
        return ClientCommand.literal("camera").then(ClientCommand.literal(
            "reset", context -> {
                CameraDistanceModifier.zoomOut(1);
                return Command.SINGLE_SUCCESS;
            }
        )).then(ClientCommand.argument(
            "multiplier", FloatArgument.floatArg(1), context -> {
                CameraDistanceModifier.zoomOut(FloatArgument.getFloat(context, "multiplier"));
                return Command.SINGLE_SUCCESS;
            }
        ));
    }
}
