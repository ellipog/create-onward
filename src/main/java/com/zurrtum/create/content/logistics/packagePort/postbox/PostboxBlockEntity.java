package com.zurrtum.create.content.logistics.packagePort.postbox;

import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.Create;
import com.zurrtum.create.catnip.animation.LerpedFloat;
import com.zurrtum.create.catnip.animation.LerpedFloat.Chaser;
import com.zurrtum.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.zurrtum.create.content.logistics.packagePort.PackagePortTarget;
import com.zurrtum.create.content.trains.graph.EdgePointType;
import com.zurrtum.create.content.trains.graph.TrackGraph;
import com.zurrtum.create.content.trains.station.GlobalPackagePort;
import com.zurrtum.create.content.trains.station.GlobalStation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;

public class PostboxBlockEntity extends PackagePortBlockEntity {

    public WeakReference<@Nullable GlobalStation> trackedGlobalStation;

    public LerpedFloat flag;
    public boolean forceFlag;

    private boolean sendParticles;
    private boolean lookedForStation;

    public PostboxBlockEntity(BlockPos pos, BlockState state) {
        super(AllBlockEntityTypes.PACKAGE_POSTBOX, pos, state);
        trackedGlobalStation = new WeakReference<>(null);
        flag = LerpedFloat.linear().startWithValue(0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide() && !isVirtual()) {
            if (sendParticles) {
                sendData();
            }
            return;
        }

        float currentTarget = flag.getChaseTarget();
        if (currentTarget == 0 || flag.settled()) {
            int target = inventory.isEmpty() && !forceFlag ? 0 : 1;
            if (target != currentTarget) {
                flag.chase(target, 0.1f, Chaser.LINEAR);
                if (target == 1) {
                    AllSoundEvents.CONTRAPTION_ASSEMBLE.playAt(level, worldPosition, 1, 2, true);
                }
            }
        }
        boolean settled = flag.getValue() > 0.15f;
        flag.tickChaser();
        if (currentTarget == 0 && settled != flag.getValue() > 0.15f) {
            AllSoundEvents.CONTRAPTION_DISASSEMBLE.playAt(level, worldPosition, 0.75f, 1.5f, true);
        }

        if (sendParticles) {
            sendParticles = false;
            BoneMealItem.addGrowthParticles(level, worldPosition, 40);
        }
    }

    @Override
    protected void onOpenChange(boolean open) {
        // cached getBlockState doesn't update if we're exploded in the meantime, refreshBlockState crashes validation
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof PostboxBlock)) {
            return;
        }

        level.setBlockAndUpdate(worldPosition, state.setValue(PostboxBlock.OPEN, open));
        level.playSound(
            null,
            worldPosition,
            open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE,
            SoundSource.BLOCKS
        );
    }

    public void spawnParticles() {
        sendParticles = true;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (clientPacket && sendParticles) {
            view.putBoolean("Particles", true);
        }
        sendParticles = false;
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        sendParticles = clientPacket && view.getBooleanOr("Particles", false);
    }

    /**
     * A train may have been there while this wasn't loaded. The station itself is only asked once this ticks, or later if it
     * isn't loaded yet, and hoppers would lose or double packages until then.
     */
    @Override
    protected void beforeInventoryUse() {
        GlobalStation station = findStation();
        if (station == null) {
            return;
        }
        GlobalPackagePort port = station.connectedPorts.get(worldPosition);
        if (port != null) {
            port.restoreOfflineBuffer(this);
        }
    }

    /** The station that has a port for this postbox, also if this hasn't ticked since it was loaded. */
    @Nullable
    private GlobalStation findStation() {
        GlobalStation station = trackedGlobalStation.get();
        if (station != null || lookedForStation) {
            return station;
        }
        if (!(level instanceof ServerLevel) || !(target instanceof PackagePortTarget.TrainStationFrogportTarget)) {
            return null;
        }
        lookedForStation = true;
        for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values()) {
            for (GlobalStation other : graph.getPoints(EdgePointType.STATION)) {
                if (other.getBlockEntityDimension() == level.dimension() && other.connectedPorts.containsKey(worldPosition)) {
                    trackedGlobalStation = new WeakReference<>(other);
                    return other;
                }
            }
        }
        return null;
    }

    /** Not only when it's broken: a contraption that takes it has what's in it. */
    @Override
    public void remove() {
        super.remove();
        GlobalStation station = findStation();
        if (station != null && station.connectedPorts.remove(worldPosition) != null) {
            Create.RAILWAYS.markTracksDirty();
        }
    }

    @Override
    public void setChanged() {
        saveOfflineBuffer();
        super.setChanged();
    }

    private void saveOfflineBuffer() {
        if (level == null || level.isClientSide()) {
            return;
        }
        GlobalStation station = findStation();
        if (station == null) {
            return;
        }
        GlobalPackagePort globalPackagePort = station.connectedPorts.get(worldPosition);
        if (globalPackagePort == null) {
            return;
        }
        globalPackagePort.saveOfflineBuffer(inventory);
    }
}