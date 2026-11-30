package com.taczammobox.client;

import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.item.PackagedAmmo;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Adds the "press V to fill the ammo box" hint to everything the key works on.
 *
 * <p>1.20.1 shipped this as {@code ClientTooltip}; the 1.21 port lost it, which made the
 * key look broken because nothing on the item explained what it does. The hint now also
 * covers an ammo box held in hand, since that fills too.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, value = Dist.CLIENT)
public final class ClientTooltip {

    private ClientTooltip() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof PackagedAmmo
                || stack.getItem() instanceof IAmmo
                || stack.getItem() instanceof IAmmoBox) {
            event.getToolTip().add(Component.translatable("tooltip.taczammobox.fill",
                            ModKeyMappings.FILL_AMMO_BOX.getTranslatedKeyMessage())
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
