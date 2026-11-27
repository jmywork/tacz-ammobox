import pathlib
import shutil

NL = chr(10)
wt = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
src = wt / "src" / "main" / "java" / "com" / "taczammobox"
pending = wt / "src" / "pending" / "java" / "com" / "taczammobox"

keep = {
    "TaczAmmoBoxMod.java",
    "block/SentryBlock.java",
    "block/SentryBlockEntity.java",
    "client/ClientSetup.java",
    "client/SentryAnchorRenderer.java",
    "client/SentryBlockRenderer.java",
    "client/SentryGeometry.java",
    "client/SentryItemRenderer.java",
    "client/SentryItemClient.java",
    "client/SentryRenderConfig.java",
    "client/SentryScreen.java",
    "client/model/SentryModel.java",
    "client/ui/TechTheme.java",
    "config/SentryConfig.java",
    "entity/SentryAnchorEntity.java",
    "entity/SentryVariant.java",
    "compat/FtbTeamsCompat.java",
    "item/EntityWhitelistItem.java",
    "item/SentryBlockItem.java",
    "menu/SentryMenu.java",
    "menu/SlotItemHandlerFiltered.java",
    "network/ModNetwork.java",
    "registry/ModAttributes.java",
    "registry/ModBlockEntities.java",
    "registry/ModBlocks.java",
    "registry/ModCreativeTabs.java",
    "registry/ModEntities.java",
    "registry/ModItems.java",
    "registry/ModMenus.java",
    "registry/ModSounds.java",
    "util/Debug.java",
    "util/SentryScanner.java",
    "util/SentryTargets.java",
}
keep = {k.replace("/", "\\") for k in keep}

moved = 0
for path in list(src.rglob("*.java")):
    rel = str(path.relative_to(src))
    if rel in keep:
        continue
    dst = pending / rel
    dst.parent.mkdir(parents=True, exist_ok=True)
    if dst.exists():
        dst.unlink()
    shutil.move(str(path), str(dst))
    moved += 1

print("parked", moved, "files;", len(keep), "kept")
