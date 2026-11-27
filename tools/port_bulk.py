import pathlib

NL = chr(10)
wt = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
legacy = wt / "src" / "legacy" / "java" / "com" / "taczammobox"
target = wt / "src" / "main" / "java" / "com" / "taczammobox"

# files already ported by hand, or that cannot work on 1.21.1 yet
skip = {
    "TaczAmmoBoxMod.java",
    "block/SentryBlock.java",
    "block/SentryBlockEntity.java",
    "menu/SentryMenu.java",
    "menu/SlotItemHandlerFiltered.java",
    "registry/ModBlocks.java",
    "registry/ModItems.java",
    "registry/ModBlockEntities.java",
    "registry/ModEntities.java",
    "registry/ModMenus.java",
    "registry/ModSounds.java",
    "registry/ModAttributes.java",
    "client/SentryGeometry.java",
    "entity/SentryVariant.java",
    "entity/SentryAnchorEntity.java",
    "compat/FtbTeamsCompat.java",
    "config/SentryConfig.java",
    "util/Debug.java",
    "util/SentryScanner.java",
    "util/SentryTargets.java",
    "item/EntityWhitelistItem.java",
    "item/SentryBlockItem.java",
}

replacements = [
    ("net.minecraftforge.eventbus.api.SubscribeEvent", "net.neoforged.bus.api.SubscribeEvent"),
    ("net.minecraftforge.eventbus.api.EventPriority", "net.neoforged.bus.api.EventPriority"),
    ("net.minecraftforge.eventbus.api.IEventBus", "net.neoforged.bus.api.IEventBus"),
    ("net.minecraftforge.eventbus.api.Cancelable", "net.neoforged.bus.api.Event"),
    ("net.minecraftforge.fml.common.Mod", "net.neoforged.fml.common.Mod"),
    ("net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext", "net.neoforged.fml.ModContainer"),
    ("net.minecraftforge.fml.loading.FMLPaths", "net.neoforged.fml.loading.FMLPaths"),
    ("net.minecraftforge.fml.ModList", "net.neoforged.fml.ModList"),
    ("net.minecraftforge.fml.ModLoadingContext", "net.neoforged.fml.ModLoadingContext"),
    ("net.minecraftforge.registries.ForgeRegistries", "net.minecraft.core.registries.BuiltInRegistries"),
    ("net.minecraftforge.registries.DeferredRegister", "net.neoforged.neoforge.registries.DeferredRegister"),
    ("net.minecraftforge.registries.RegistryObject", "net.neoforged.neoforge.registries.DeferredHolder"),
    ("net.minecraftforge.items.IItemHandlerModifiable", "net.neoforged.neoforge.items.IItemHandlerModifiable"),
    ("net.minecraftforge.items.IItemHandler", "net.neoforged.neoforge.items.IItemHandler"),
    ("net.minecraftforge.items.ItemStackHandler", "net.neoforged.neoforge.items.ItemStackHandler"),
    ("net.minecraftforge.items.SlotItemHandler", "net.neoforged.neoforge.items.SlotItemHandler"),
    ("net.minecraftforge.items.wrapper", "net.neoforged.neoforge.items.wrapper"),
    ("net.minecraftforge.common.capabilities", "net.neoforged.neoforge.capabilities"),
    ("net.minecraftforge.common.crafting", "net.neoforged.neoforge.common.crafting"),
    ("net.minecraftforge.common.ForgeConfigSpec", "net.neoforged.neoforge.common.ModConfigSpec"),
    ("net.minecraftforge.api.distmarker.Dist", "net.neoforged.api.distmarker.Dist"),
    ("net.minecraftforge.api.distmarker.OnlyIn", "net.neoforged.api.distmarker.OnlyIn"),
    ("net.minecraftforge.client.event", "net.neoforged.neoforge.client.event"),
    ("net.minecraftforge.client", "net.neoforged.neoforge.client"),
    ("net.minecraftforge.event.entity", "net.neoforged.neoforge.event.entity"),
    ("net.minecraftforge.event.level", "net.neoforged.neoforge.event.level"),
    ("net.minecraftforge.event.server", "net.neoforged.neoforge.event.server"),
    ("net.minecraftforge.event", "net.neoforged.neoforge.event"),
    ("net.minecraftforge.network", "net.neoforged.neoforge.network"),
    ("net.minecraftforge.common", "net.neoforged.neoforge.common"),
    ("NumericArgument.of(", "IntegerArgumentType.integer("),
]

copied = 0
for src in legacy.rglob("*.java"):
    rel = src.relative_to(legacy).as_posix()
    if rel in skip:
        continue
    text = src.read_text(encoding="utf-8")
    for old, new in replacements:
        text = text.replace(old, new)
    text = text.replace("new ResourceLocation(TaczAmmoBoxMod.MOD_ID,",
                        "ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID,")
    text = text.replace("new ResourceLocation(", "ResourceLocation.parse(")
    dst = target / rel
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(text, encoding="utf-8", newline=NL)
    copied += 1

print("copied", copied, "legacy files")
