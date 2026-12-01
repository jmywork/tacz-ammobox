package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.item.SatelliteRackItem;
import com.taczammobox.util.SatelliteRackManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Carries the "focus this target" keybind. Id 0 asks the server to pick whatever the
 * player is looking at; when that also finds nothing the mark is cleared.
 */
public record FocusTargetPacket(int entityId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FocusTargetPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, "focus_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FocusTargetPacket> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, FocusTargetPacket::entityId, FocusTargetPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FocusTargetPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            com.taczammobox.util.FeatureGuard.run("packet.focus", () -> {
                if (PayloadCooldown.blocked("focus", player, 5)) {
                    return;
                }
                packet.handle(player);
            });
        });
    }

    private void handle(ServerPlayer player) {
        ItemStack rack = SatelliteRackManager.findRack(player);
        if (rack.isEmpty()) {
            return;
        }
        if (entityId == 0) {
            LivingEntity looked = pickByRay(player);
            if (looked != null) {
                SatelliteRackItem.setFocus(rack, looked.getUUID());
                player.displayClientMessage(Component.translatable("message.taczammobox.focus.set",
                        looked.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
            } else {
                SatelliteRackItem.setFocus(rack, null);
                player.displayClientMessage(Component.translatable("message.taczammobox.focus.cleared")
                        .withStyle(ChatFormatting.GRAY), true);
            }
        } else {
            Entity entity = player.level().getEntity(entityId);
            if (entity instanceof LivingEntity living && living.isAlive()
                    && player.distanceToSqr(living) <= 64.0D * 64.0D) {
                SatelliteRackItem.setFocus(rack, living.getUUID());
                player.displayClientMessage(Component.translatable("message.taczammobox.focus.set",
                        living.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
            } else {
                player.displayClientMessage(Component.translatable("message.taczammobox.focus.none")
                        .withStyle(ChatFormatting.GRAY), true);
            }
        }
        if (player.containerMenu != null) {
            player.containerMenu.broadcastFullState();
        }
    }

    /**
     * Server-side fallback: the client's picker ignores entities that are not
     * "pickable" (some dummies and armour stands), so cast our own box ray.
     */
    private static LivingEntity pickByRay(ServerPlayer player) {
        var eye = player.getEyePosition();
        var look = player.getLookAngle();
        var end = eye.add(look.scale(64.0D));
        var box = player.getBoundingBox().expandTowards(look.scale(64.0D)).inflate(1.0D);
        LivingEntity best = null;
        double bestDistance = 64.0D * 64.0D;
        for (LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity != player && entity.isAlive() && !entity.isSpectator())) {
            var hit = candidate.getBoundingBox().inflate(0.3D).clip(eye, end);
            if (hit.isPresent()) {
                double distance = eye.distanceToSqr(hit.get());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = candidate;
                }
            }
        }
        return best;
    }
}
