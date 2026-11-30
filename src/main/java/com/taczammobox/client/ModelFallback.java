package com.taczammobox.client;

import com.taczammobox.AmmoType;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.registry.AmmoTypes;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.Map;

/**
 * Gives every registered ammo type a model even when no model file exists for it.
 *
 * <p>Built-in types ship real model files. Types added through
 * {@code config/taczammobox/ammo_boxes.json} have no art; here they inherit the
 * baked generic box/crate model. A resource pack can still override any item by
 * providing {@code models/item/box_<id>.json} — existing entries are kept unless they
 * are the missing-model placeholder.</p>
 *
 * <p>1.21 keys the baking result map by {@link ModelResourceLocation}, not by a plain
 * {@link ResourceLocation}, so the lookup and the insert both use the item location.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ModelFallback {
    private ModelFallback() {
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        BakedModel box = find(models, "box_generic");
        BakedModel crate = find(models, "crate_generic");

        for (AmmoType type : AmmoTypes.all()) {
            if (box != null) {
                register(models, "box_" + type.itemName(), box);
            }
            if (crate != null) {
                register(models, "crate_" + type.itemName(), crate);
            }
        }
    }

    private static void register(Map<ModelResourceLocation, BakedModel> models, String path, BakedModel model) {
        ModelResourceLocation location = itemLocation(path);
        BakedModel existing = models.get(location);
        String name = existing == null ? "" : existing.getClass().getSimpleName().toLowerCase();
        if (existing == null || name.contains("missing")) {
            models.put(location, model);
        }
    }

    private static BakedModel find(Map<ModelResourceLocation, BakedModel> models, String path) {
        return models.get(itemLocation(path));
    }

    private static ModelResourceLocation itemLocation(String path) {
        return new ModelResourceLocation(
                ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, path), "inventory");
    }
}
