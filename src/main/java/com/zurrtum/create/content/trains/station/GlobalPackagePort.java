package com.zurrtum.create.content.trains.station;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.Create;
import com.zurrtum.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.zurrtum.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import net.minecraft.world.Container;
import org.jspecify.annotations.Nullable;

public class GlobalPackagePort {
    public static final Codec<GlobalPackagePort> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("address").forGetter(i -> i.address),
        ItemStackHandler.CODEC.fieldOf("offlineBuffer").forGetter(i -> i.offlineBuffer),
        Codec.BOOL.fieldOf("primed").forGetter(i -> i.primed),
        Codec.BOOL.fieldOf("restoring").forGetter(i -> i.restoring)
    ).apply(instance, GlobalPackagePort::new));

    public String address;
    public ItemStackHandler offlineBuffer;
    public boolean primed;
    private boolean restoring;

    public GlobalPackagePort() {
        this("", new ItemStackHandler(18), false, false);
    }

    private GlobalPackagePort(String address, ItemStackHandler offlineBuffer, boolean primed, boolean restoring) {
        this.address = address;
        this.offlineBuffer = offlineBuffer;
        this.primed = primed;
    }

    public void restoreOfflineBuffer(PackagePortBlockEntity ppbe) {
        if (!primed || restoring) {
            return;
        }

        restoring = true;

        for (int slot = 0, size = offlineBuffer.getContainerSize(); slot < size; slot++) {
            ppbe.inventory.setItem(slot, offlineBuffer.getItem(slot).copy());
        }

        restoring = false;
        primed = false;
        ppbe.notifyUpdate();
        Create.RAILWAYS.markTracksDirty();
    }

    public void saveOfflineBuffer(Container inventory) {
        /*
         * Each time restoreOfflineBuffer changes a slot, the inventory
         * calls this method. We must filter out those calls to prevent
         * overwriting later slots which haven't been restored yet and
         * to avoid unnecessary work.
         */
        if (restoring) {
            return;
        }

        // TODO: Call save method on individual slots rather than iterating
        for (int slot = 0, size = inventory.getContainerSize(); slot < size; slot++) {
            offlineBuffer.setItem(slot, inventory.getItem(slot).copy());
        }

        Create.RAILWAYS.markTracksDirty();
    }

    /**
     * A train took packages or brought some.
     *
     * @param box the postbox if it's loaded, or null if they went in or out of the buffer
     */
    public void mailMoved(@Nullable PostboxBlockEntity box) {
        if (box == null) {
            primed = true;
            Create.RAILWAYS.markTracksDirty();
            return;
        }
        // The postbox only knows its station once it has ticked
        saveOfflineBuffer(box.inventory);
        box.setChanged();
        box.spawnParticles();
    }
}
