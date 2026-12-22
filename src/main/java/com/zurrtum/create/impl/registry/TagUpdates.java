package com.zurrtum.create.impl.registry;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Runs listeners each time the tags of a registry change, on both the server and the client.
 */
public class TagUpdates {
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    public static void listen(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void changed() {
        LISTENERS.forEach(Runnable::run);
    }
}
