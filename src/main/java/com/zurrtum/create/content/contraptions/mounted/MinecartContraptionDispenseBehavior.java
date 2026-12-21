package com.zurrtum.create.content.contraptions.mounted;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.zurrtum.create.Create.MOD_ID;

// Taken and adjusted from PlaceMinecartDispenseBehavior
public class MinecartContraptionDispenseBehavior implements DispenseBehavior {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(MOD_ID, "minecart_contraption");
    public static final ResourceKey<List<DispenseBehavior>> KEY = ResourceKey.create(Registries.DISPENSE_BEHAVIOR, ID);
    public static final MinecartContraptionDispenseBehavior INSTANCE = new MinecartContraptionDispenseBehavior();
    public static final MapCodec<MinecartContraptionDispenseBehavior> CODEC = MapCodec.unit(INSTANCE);

    private MinecartContraptionDispenseBehavior() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, ID, CODEC);
    }

    @Override
    public DispenseResult execute(BlockSource source, ItemStack stack) {
        if (!(stack.getItem() instanceof MinecartContraptionItem item)) {
            return DispenseResult.failure();
        }

        Direction direction = source.state().getValue(DispenserBlock.FACING);
        ServerLevel world = source.level();
        Vec3 center = source.center();
        BlockPos pos = source.pos().relative(direction);
        BlockState state = world.getBlockState(pos);
        double yOffset;
        if (state.is(BlockTags.RAILS)) {
            yOffset = getRailShape(state).isSlope() ? 0.6 : 0.1;
        } else {
            BlockState below = world.getBlockState(pos.below());
            if (!state.isAir() || !below.is(BlockTags.RAILS)) {
                return DispenseResult.failure();
            }
            yOffset = direction != Direction.DOWN && getRailShape(below).isSlope() ? -0.4 : -0.9;
        }

        AbstractMinecart cart = item.createMinecart(
            world,
            center.x() + direction.getStepX() * 1.125,
            Math.floor(center.y()) + direction.getStepY() + yOffset,
            center.z() + direction.getStepZ() * 1.125,
            EntitySpawnReason.DISPENSER,
            stack
        );
        if (cart == null) {
            return DispenseResult.failure();
        }
        world.addFreshEntity(cart);
        MinecartContraptionItem.addContraptionToMinecart(world, stack, cart, direction);

        stack.shrink(1);
        return DispenseResult.success(stack);
    }

    static RailShape getRailShape(BlockState state) {
        return state.getBlock() instanceof BaseRailBlock rail ? state.getValue(rail.getShapeProperty()) :
            RailShape.NORTH_SOUTH;
    }

    @Override
    public MapCodec<MinecartContraptionDispenseBehavior> codec() {
        return CODEC;
    }
}
