package com.zurrtum.create.infrastructure.click;

import com.zurrtum.create.content.contraptions.glue.SuperGlueItem;
import com.zurrtum.create.content.equipment.clipboard.ClipboardValueSettingsHandler;
import com.zurrtum.create.content.equipment.tool.CardboardSwordItem;
import com.zurrtum.create.content.equipment.wrench.WrenchEventHandler;
import com.zurrtum.create.content.equipment.zapper.ZapperInteractionHandler;
import com.zurrtum.create.content.kinetics.deployer.ManualApplicationHelper;
import com.zurrtum.create.content.kinetics.simpleRelays.CogwheelBlockItem;
import com.zurrtum.create.content.logistics.funnel.FunnelItem;
import com.zurrtum.create.content.redstone.displayLink.ClickToLinkBlockItem;
import com.zurrtum.create.content.redstone.link.controller.LinkedControllerItem;
import com.zurrtum.create.foundation.blockEntity.behaviour.edgeInteraction.EdgeInteractionHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * What Create does with a click on a block before the block and the item get it. Players and deployers share this.
 */
public class ServerClicks {
    private static final List<ServerRightClickHandle> RIGHT_CLICK = List.of(
        WrenchEventHandler::useOwnWrenchLogicForCreateBlocks,
        ClipboardValueSettingsHandler::rightClickToCopy,
        ManualApplicationHelper::manualApplicationRecipesApplyInWorld,
        EdgeInteractionHandler::onBlockActivated,
        LinkedControllerItem::onItemUseFirst,
        CogwheelBlockItem::onItemUseFirst
    );

    /**
     * @return null when the click goes on to the block
     */
    public static @Nullable InteractionResult rightClickBlock(
        Level level,
        ServerPlayer player,
        ItemStack stack,
        InteractionHand hand,
        BlockHitResult hit,
        BlockPos pos
    ) {
        for (ServerRightClickHandle handler : RIGHT_CLICK) {
            InteractionResult result = handler.onRightClickBlock(level, player, stack, hand, hit, pos);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    /**
     * @param start whether this is the first tick of breaking the block
     * @return true when the click ends here
     */
    public static boolean leftClickBlock(
        Level level,
        ServerPlayer player,
        ItemStack stack,
        Direction side,
        BlockPos pos,
        boolean start
    ) {
        if (ZapperInteractionHandler.leftClickingBlocksWithTheZapperSelectsTheBlock(player, stack)) {
            return true;
        }
        if (ClipboardValueSettingsHandler.leftClickToPaste(level, player, stack, side, pos)) {
            return true;
        }
        if (start) {
            CardboardSwordItem.cardboardSwordsMakeNoiseOnClick(player, pos);
        }
        return false;
    }

    /**
     * Whether the item is placed or used even though the block could do something with the click.
     */
    public static boolean itemComesBeforeBlock(
        Level level,
        ServerPlayer player,
        ItemStack stack,
        InteractionHand hand,
        BlockHitResult hit
    ) {
        return FunnelItem.funnelItemAlwaysPlacesWhenUsed(stack)
            || ClickToLinkBlockItem.linkableItemAlwaysPlacesWhenUsed(level, hit.getBlockPos(), stack)
            || SuperGlueItem.glueItemAlwaysPlacesWhenUsed(level, player, hand, hit) != null;
    }
}
