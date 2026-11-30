package com.taczammobox.client;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.config.FeatureFlags;
import com.taczammobox.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Marks the toy items as easter eggs in their tooltip.
 *
 * <p>The belt, the satellite racks and the tier magazines are deliberately unbalanced, so
 * they live in the normal creative tab but carry a visible gold label instead of looking
 * like regular gear. This is the 1.21 port of the 1.20.1 class of the same name: NeoForge
 * 1.21 keeps {@code ItemTooltipEvent} on the game bus, which is what
 * {@link EventBusSubscriber} subscribes to by default.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, value = Dist.CLIENT)
public final class EasterEggTooltip {

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        boolean easterEgg = stack.is(ModItems.AMMO_BELT.get())
                || stack.is(ModItems.SATELLITE_RACK.get())
                || stack.is(ModItems.SATELLITE_RACK_UPKEEP.get())
                || FeatureFlags.isEasterTierMagazine(stack);
        if (easterEgg) {
            event.getToolTip().add(Component.translatable("tooltip.taczammobox.easter_egg")
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    private EasterEggTooltip() {
    }
}
