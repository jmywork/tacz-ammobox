import pathlib

NL = chr(10)
root = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
java = root / "src" / "main" / "java" / "com" / "taczammobox"
res = root / "src" / "main" / "resources"

for d in ("registry", "block"):
    (java / d).mkdir(parents=True, exist_ok=True)


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline=NL)


write(java / "TaczAmmoBoxMod.java", '''package com.taczammobox;

import com.mojang.logging.LogUtils;
import com.taczammobox.registry.ModBlocks;
import com.taczammobox.registry.ModCreativeTabs;
import com.taczammobox.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(TaczAmmoBoxMod.MOD_ID)
public class TaczAmmoBoxMod {
    public static final String MOD_ID = "taczammobox";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TaczAmmoBoxMod(IEventBus modBus, ModContainer container) {
        LOGGER.info("[taczammobox] loading on 1.21.1 / NeoForge");
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModCreativeTabs.register(modBus);
    }
}
''')

write(java / "block" / "SentryBlock.java", '''package com.taczammobox.block;

import net.minecraft.world.level.block.Block;

/**
 * Placeholder sentry body for the 1.21.1 skeleton. The block entity and renderer come back
 * once the port reaches the firing logic.
 */
public class SentryBlock extends Block {
    public SentryBlock(Properties properties) {
        super(properties);
    }
}
''')

write(java / "registry" / "ModBlocks.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TaczAmmoBoxMod.MOD_ID);

    public static final DeferredBlock<Block> SENTRY_FRIENDLY = registerSentry("sentry_friendly");
    public static final DeferredBlock<Block> SENTRY_NEUTRAL = registerSentry("sentry_neutral");
    public static final DeferredBlock<Block> SENTRY_HOSTILE = registerSentry("sentry_hostile");

    private ModBlocks() {
    }

    private static DeferredBlock<Block> registerSentry(String name) {
        return BLOCKS.register(name, () -> new SentryBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion()));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
''')

write(java / "registry" / "ModItems.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TaczAmmoBoxMod.MOD_ID);

    public static final DeferredItem<?> SENTRY_FRIENDLY =
            ITEMS.registerSimpleBlockItem("sentry_friendly", ModBlocks.SENTRY_FRIENDLY);
    public static final DeferredItem<?> SENTRY_NEUTRAL =
            ITEMS.registerSimpleBlockItem("sentry_neutral", ModBlocks.SENTRY_NEUTRAL);
    public static final DeferredItem<?> SENTRY_HOSTILE =
            ITEMS.registerSimpleBlockItem("sentry_hostile", ModBlocks.SENTRY_HOSTILE);

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
''')

write(java / "registry" / "ModCreativeTabs.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.taczammobox"))
                    .icon(() -> new ItemStack(ModItems.SENTRY_FRIENDLY.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.SENTRY_FRIENDLY.get());
                        output.accept(ModItems.SENTRY_NEUTRAL.get());
                        output.accept(ModItems.SENTRY_HOSTILE.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
''')

write(res / "META-INF" / "neoforge.mods.toml", '''modLoader="javafml"
loaderVersion="[4,)"
license="GPL-3.0-only"

[[mods]]
modId="taczammobox"
version="0.6.0-hotfix-1.21.1-dev"
displayName="TACZ: Ammo Box"
authors="jmywork"
logoFile="icon.png"
description=\'\'\'Ammo packaging and automated ammo-box filling for Timeless and Classics Zero.\'\'\'

[[dependencies.taczammobox]]
    modId="neoforge"
    type="required"
    versionRange="[21.1.233,)"
    ordering="NONE"
    side="BOTH"

[[dependencies.taczammobox]]
    modId="minecraft"
    type="required"
    versionRange="[1.21.1,1.21.2)"
    ordering="NONE"
    side="BOTH"

[[dependencies.taczammobox]]
    modId="tacz"
    type="required"
    versionRange="[1.2.0,)"
    ordering="AFTER"
    side="BOTH"
''')

write(res / "pack.mcmeta", '''{
  "pack": {
    "description": "TACZ Ammo Box resources",
    "pack_format": 34
  }
}
''')

stale = res / "META-INF" / "mods.toml"
if stale.exists():
    stale.unlink()

assets = res / "assets" / "taczammobox"
for variant in ("friendly", "neutral", "hostile"):
    write(assets / "models" / "block" / ("sentry_" + variant + ".json"),
          '{' + NL + '  "parent": "minecraft:block/cube_all",' + NL + '  "textures": {' + NL +
          '    "all": "taczammobox:block/sentry_' + variant + '"' + NL + '  }' + NL + '}' + NL)
    write(assets / "models" / "item" / ("sentry_" + variant + ".json"),
          '{' + NL + '  "parent": "taczammobox:block/sentry_' + variant + '"' + NL + '}' + NL)
    write(assets / "blockstates" / ("sentry_" + variant + ".json"),
          '{' + NL + '  "variants": {' + NL + '    "": {' + NL +
          '      "model": "taczammobox:block/sentry_' + variant + '"' + NL +
          '    }' + NL + '  }' + NL + '}' + NL)

write(assets / "lang" / "zh_cn.json", '''{
  "itemGroup.taczammobox": "TACZ：弹药压制",
  "block.taczammobox.sentry_friendly": "友善哨戒炮",
  "block.taczammobox.sentry_neutral": "中立哨戒炮",
  "block.taczammobox.sentry_hostile": "敌对哨戒炮"
}
''')
write(assets / "lang" / "en_us.json", '''{
  "itemGroup.taczammobox": "TACZ: Ammo Box",
  "block.taczammobox.sentry_friendly": "Friendly Sentry",
  "block.taczammobox.sentry_neutral": "Neutral Sentry",
  "block.taczammobox.sentry_hostile": "Hostile Sentry"
}
''')

print("skeleton written")
