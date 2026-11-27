package com.taczammobox.util;

/**
 * Compile-time switch for developer diagnostics.
 *
 * <p>{@code ON} is a constant {@code false}, so javac removes every {@code if (Debug.ON)}
 * block from the release jar: the code neither runs nor occupies space. Flip it to
 * {@code true} for a debug build.</p>
 */
public final class Debug {

    public static final boolean ON = false;

    private Debug() {
    }
}
