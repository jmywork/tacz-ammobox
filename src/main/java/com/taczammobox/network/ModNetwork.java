package com.taczammobox.network;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Client/server messages. The 1.20.1 implementation used SimpleChannel; NeoForge 1.21 wants
 * {@code CustomPacketPayload} records registered through {@code RegisterPayloadHandlersEvent}.
 * Until that port lands these are no-ops, so the hotkeys and config sync do nothing.
 */
public final class ModNetwork {
    private ModNetwork() {
    }

    public static void register() {
    }

    public static void sendFill() {
    }

    public static void sendFill(int slot, int containerId) {
    }

    public static void sendFocus(int entityId) {
    }

    public static void sendPack() {
    }

    public static void sendAssemblerTransfer(BlockPos pos, int index) {
    }

    public static void sendSettings(ServerPlayer player) {
    }

    public static void sendConfig(ServerPlayer player) {
    }

    public static void sendConfigReply(List<String> types) {
    }
}
