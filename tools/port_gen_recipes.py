import pathlib

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
main = base / "src" / "main" / "java" / "com" / "taczammobox"

(main / "compat" / "GeneratedRecipes.java").write_text('''package com.taczammobox.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.registry.AmmoTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes the crafting recipes for ammo types that only exist in the config.
 *
 * <p>1.20.1 built {@code ShapelessRecipe} objects in memory and gave them ids by hand.
 * 1.21 takes recipe ids from the datapack path, so the recipes are written as JSON into a
 * generated datapack instead.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class GeneratedRecipes {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String PACK_DIR = "generated_datapack";
    private static final String PACK_ID = "taczammobox_generated_data";

    private GeneratedRecipes() {
    }

    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        Path root = FMLPaths.CONFIGDIR.get().resolve("taczammobox").resolve(PACK_DIR);
        try {
            int written = generate(root);
            if (written == 0) {
                return;
            }
        } catch (IOException exception) {
            TaczAmmoBoxMod.LOGGER.error("[taczammobox] could not write the generated recipes", exception);
            return;
        }

        event.addRepositorySource(consumer -> {
            var location = new net.minecraft.server.packs.PackLocationInfo(
                    PACK_ID,
                    Component.literal("TACZ Ammo Box generated recipes"),
                    PackSource.BUILT_IN,
                    java.util.Optional.empty());
            Pack pack = Pack.readMetaAndCreate(
                    location,
                    new net.minecraft.server.packs.PathPackResources.PathResourcesSupplier(root),
                    PackType.SERVER_DATA,
                    new net.minecraft.server.packs.PackSelectionConfig(false, Pack.Position.TOP, false));
            if (pack != null) {
                consumer.accept(pack);
            }
        });
    }

    /** Writes box/crate recipes for every ammo type that has no packaged item yet. */
    private static int generate(Path root) throws IOException {
        Path recipes = root.resolve("data").resolve(TaczAmmoBoxMod.MOD_ID).resolve("recipe");
        Files.createDirectories(recipes);

        JsonObject meta = new JsonObject();
        JsonObject pack = new JsonObject();
        pack.addProperty("description", "TACZ Ammo Box generated recipes");
        pack.addProperty("pack_format", 48);
        meta.add("pack", pack);
        Files.writeString(root.resolve("pack.mcmeta"), GSON.toJson(meta) + NL, StandardCharsets.UTF_8);

        int written = 0;
        for (var type : AmmoTypes.all()) {
            String ammo = type.ammoId().toString();
            String box = TaczAmmoBoxMod.MOD_ID + ":box_" + type.itemName();
            String crate = TaczAmmoBoxMod.MOD_ID + ":crate_" + type.itemName();
            int rounds = com.taczammobox.util.AmmoBoxHelper.roundsPerBox(type);
            if (rounds <= 0) {
                continue;
            }

            // loose ammo -> box
            written += writeRecipe(recipes, type.itemName() + "_box_from_ammo", ammo, rounds, box, 1);
            // crate -> 9 boxes
            written += writeRecipe(recipes, type.itemName() + "_boxes_from_crate", crate, 1, box, 9);
        }
        return written;
    }

    private static int writeRecipe(Path dir, String name, String ingredient, int ingredientCount,
                                   String result, int resultCount) throws IOException {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shapeless");

        JsonArray ingredients = new JsonArray();
        for (int i = 0; i < Math.max(1, ingredientCount); i++) {
            JsonObject entry = new JsonObject();
            entry.addProperty("item", ingredient);
            ingredients.add(entry);
        }
        recipe.add("ingredients", ingredients);

        JsonObject out = new JsonObject();
        out.addProperty("id", result);
        out.addProperty("count", resultCount);
        recipe.add("result", out);

        Path file = dir.resolve(name + ".json");
        Files.writeString(file, GSON.toJson(recipe) + NL, StandardCharsets.UTF_8);
        return 1;
    }
}
''', encoding="utf-8", newline=NL)
print("GeneratedRecipes written")
