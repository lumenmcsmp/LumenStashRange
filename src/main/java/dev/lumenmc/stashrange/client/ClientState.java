package dev.lumenmc.stashrange.client;

import dev.lumenmc.stashrange.net.StashInfo;
import dev.lumenmc.stashrange.net.StashResult;
import net.minecraft.network.chat.Component;

/** What the client last heard from the server: its limits (on join) and the outcome of the last request. */
public final class ClientState {
    private static volatile StashInfo info;
    private static volatile Component lastResult = Component.empty();

    private ClientState() {
    }

    /** Null until the server sent its limits, i.e. the mod is not installed there. */
    public static StashInfo info() {
        return info;
    }

    public static void setInfo(StashInfo value) {
        info = value;
    }

    public static Component lastResult() {
        return lastResult;
    }

    public static void setResult(StashResult r) {
        lastResult = Component.translatable(r.messageKey(), r.messageArgs());
    }

    /** Forgets everything when leaving a world, so a stale server's numbers never show on the next one. */
    public static void reset() {
        info = null;
        lastResult = Component.empty();
    }
}
