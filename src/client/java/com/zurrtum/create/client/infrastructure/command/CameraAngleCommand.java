package com.zurrtum.create.client.infrastructure.command;


import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.zurrtum.create.client.foundation.utility.CameraAngleAnimationService;
import com.zurrtum.create.client.foundation.utility.CameraAngleAnimationService.Mode;
import com.zurrtum.create.client.foundation.utility.CameraAngleAnimationService.ModeArgument;
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.commands.suggestions.SuggestionContext;

public class CameraAngleCommand {
    public static LiteralArgumentBuilder<SuggestionContext> register() {
        return ClientCommand.literal("angle").then(ClientCommand.literal("yaw").then(ClientCommand.argument(
            "degrees", FloatArgument.floatArg(), context -> {
                CameraAngleAnimationService.setYawTarget(FloatArgument.getFloat(context, "degrees"));
                return Command.SINGLE_SUCCESS;
            }
        ))).then(ClientCommand.literal("pitch").then(ClientCommand.argument(
            "degrees", FloatArgument.floatArg(), context -> {
                CameraAngleAnimationService.setPitchTarget(FloatArgument.getFloat(context, "degrees"));
                return Command.SINGLE_SUCCESS;
            }
        ))).then(ClientCommand.literal("mode").then(ClientCommand.argument(
            "mode", ModeArgument.INSTANCE.toBrigadier(), context -> {
                CameraAngleAnimationService.setAnimationMode(context.getArgument("mode", Mode.class));
                return Command.SINGLE_SUCCESS;
            }
        ).then(ClientCommand.argument(
            "speed", FloatArgument.floatArg(0), context -> {
                CameraAngleAnimationService.setAnimationMode(context.getArgument("mode", Mode.class));
                CameraAngleAnimationService.setAnimationSpeed(FloatArgument.getFloat(context, "speed"));
                return Command.SINGLE_SUCCESS;
            }
        ))));
    }
}
