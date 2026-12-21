package com.zurrtum.create.impl.contraption.dispenser;

import com.zurrtum.create.AllItemTags;
import com.zurrtum.create.Create;
import com.zurrtum.create.api.contraption.dispenser.DefaultMountedDispenseBehavior;
import com.zurrtum.create.api.contraption.dispenser.MountedDispenseBehavior;
import com.zurrtum.create.api.contraption.dispenser.MountedProjectileDispenseBehavior;
import com.zurrtum.create.api.registry.SimpleRegistry;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.core.dispenser.EquipSulfurCubeDispenseBehavior;
import net.minecraft.core.dispenser.ShootProjectileDispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

public enum DispenserBehaviorConverter implements SimpleRegistry.Provider<Item, MountedDispenseBehavior> {
    INSTANCE;

    @Override
    @Nullable
    @SuppressWarnings("deprecation")
    public MountedDispenseBehavior get(Item item, Level world) {
        ItemStack stack = new ItemStack(item);
        if (!stack.isItemEnabled(world.enabledFeatures())) {
            return null;
        }

        Holder<List<DispenseBehavior>> holder = stack.get(DataComponents.DISPENSE_BEHAVIOR);
        List<DispenseBehavior> behaviors = holder == null ? List.of() : holder.value();

        // when the item is only dropped or given to a sulfur cube, return null. The default will be used anyway, avoid caching it for no reason.
        if (behaviors.stream().allMatch(DispenserBehaviorConverter::isDefault)) {
            return null;
        }

        // if the item is explicitly blocked from having its behavior wrapped, ignore it
        if (item.builtInRegistryHolder().is(AllItemTags.DISPENSE_BEHAVIOR_WRAP_BLACKLIST)) {
            return null;
        }

        if (item instanceof ProjectileItem projectile && behaviors.getFirst() instanceof ShootProjectileDispenseBehavior shoot) {
            return MountedProjectileDispenseBehavior.of(projectile, shoot);
        }

        // other behaviors are more dangerous due to BlockSource providing a BlockEntity, which contraptions can't do.
        // wrap in a fallback that will watch for errors.
        return new FallbackBehavior(item, behaviors);
    }

    private static boolean isDefault(DispenseBehavior behavior) {
        return behavior instanceof DropItemDispenseBehavior || behavior instanceof EquipSulfurCubeDispenseBehavior;
    }

    @Override
    @Nullable
    public MountedDispenseBehavior get(Item item) {
        Create.LOGGER.warn("Requires World parameter");
        return null;
    }

    @Override
    public void onRegister(Runnable invalidate) {
        // invalidate if the blacklist tag might've changed
        //TODO
        //        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
        //            if (event.shouldUpdateStaticData()) {
        //                invalidate.run();
        //            }
        //        });
    }

    private static final class FallbackBehavior extends DefaultMountedDispenseBehavior {
        private final Item item;
        private final List<DispenseBehavior> wrapped;
        private boolean hasErrored;

        private FallbackBehavior(Item item, List<DispenseBehavior> wrapped) {
            this.item = item;
            this.wrapped = wrapped;
        }

        @Override
        protected ItemStack execute(ItemStack stack, MovementContext context, BlockPos pos, Vec3 facing) {
            if (hasErrored || !(context.world instanceof ServerLevel serverLevel)) {
                return stack;
            }

            Direction nearestFacing = MountedDispenseBehavior.getClosestFacingDirection(facing);
            BlockState state = context.state;
            if (state.hasProperty(BlockStateProperties.FACING)) {
                state = state.setValue(BlockStateProperties.FACING, nearestFacing);
            }

            BlockSource source = new BlockSource(serverLevel, pos, state, null);

            try {
                // use a copy in case of implosion after modifying it
                return DispenseBehavior.dispense(wrapped, source, stack.copy());
            } catch (NullPointerException e) {
                // likely due to the lack of a BlockEntity
                Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
                String message = "Error dispensing item '" + itemId + "' from contraption, not doing that anymore";
                Create.LOGGER.error(message, e);
                hasErrored = true;
                return stack;
            }
        }
    }
}
