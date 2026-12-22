package com.zurrtum.create.foundation.block;

import com.zurrtum.create.api.entity.FakePlayerHandler;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Tells other mods about blocks a player removes without mining them, for example with a wrench, so that a claim can
 * refuse it. Does nothing when Fabric API isn't installed.
 */
public class BlockBreakEvents {
    public static boolean isAllowed(
        Level level,
        @Nullable Player player,
        BlockPos pos,
        BlockState state,
        @Nullable BlockEntity blockEntity
    ) {
        return player == null || !FakePlayerHandler.FABRIC || FabricEvents.isAllowed(
            level,
            player,
            pos,
            state,
            blockEntity
        );
    }

    public static void removed(
        Level level,
        @Nullable Player player,
        BlockPos pos,
        BlockState state,
        @Nullable BlockEntity blockEntity
    ) {
        if (player != null && FakePlayerHandler.FABRIC) {
            FabricEvents.removed(level, player, pos, state, blockEntity);
        }
    }

    private static class FabricEvents {
        static boolean isAllowed(
            Level level,
            Player player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity
        ) {
            if (PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, blockEntity)) {
                return true;
            }
            PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(level, player, pos, state, blockEntity);
            return false;
        }

        static void removed(
            Level level,
            Player player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity
        ) {
            PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, player, pos, state, blockEntity);
        }
    }
}
