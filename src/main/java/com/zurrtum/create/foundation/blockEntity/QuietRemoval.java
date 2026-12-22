package com.zurrtum.create.foundation.blockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Commands and structures take blocks away with {@code UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS}, so that nothing drops from
 * them. The mod's blocks still have to leave their tank, curve or network then, which they do in the same method.
 */
public class QuietRemoval {
    private static boolean active;

    /**
     * Whether nothing may be spawned. Only for the server's thread.
     */
    public static boolean isActive() {
        return active;
    }

    public static void remove(BlockEntity blockEntity, BlockPos pos, BlockState oldState) {
        boolean before = active;
        active = true;
        try {
            blockEntity.preRemoveSideEffects(pos, oldState);
        } finally {
            active = before;
        }
    }
}
