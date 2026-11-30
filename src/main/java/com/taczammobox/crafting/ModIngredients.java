package com.taczammobox.crafting;

import com.taczammobox.TaczAmmoBoxMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** Ingredient types used by the generated gun smith table recipes. */
public final class ModIngredients {
    public static final DeferredRegister<IngredientType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, TaczAmmoBoxMod.MOD_ID);

    public static final Supplier<IngredientType<TaczAttachmentIngredient>> ATTACHMENT =
            TYPES.register("attachment", () -> new IngredientType<>(
                    TaczAttachmentIngredient.CODEC, TaczAttachmentIngredient.STREAM_CODEC));

    private ModIngredients() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }
}
