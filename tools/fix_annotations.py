import pathlib
import shutil

NL = chr(10)
wt = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
src = wt / "src" / "main" / "java" / "com" / "taczammobox"
pending = wt / "src" / "pending" / "java" / "com" / "taczammobox"

# annotation leftovers
fixed = 0
for path in src.rglob("*.java"):
    t = path.read_text(encoding="utf-8")
    o = t
    t = t.replace("Mod.EventBusSubscriber.Bus.MOD", "EventBusSubscriber.Bus.MOD")
    t = t.replace("Mod.EventBusSubscriber.Bus.FORGE", "EventBusSubscriber.Bus.GAME")
    t = t.replace("import net.minecraftforge.server.ServerLifecycleHooks;",
                  "import net.neoforged.neoforge.server.ServerLifecycleHooks;")
    t = t.replace("net.minecraftforge.server.ServerLifecycleHooks",
                  "net.neoforged.neoforge.server.ServerLifecycleHooks")
    if t != o:
        path.write_text(t, encoding="utf-8", newline=NL)
        fixed += 1
print("annotation/server fixes:", fixed)

# park the custom ingredient (needs the ICustomIngredient rewrite) and its consumer
for rel in ("crafting", "client/ClientConfigCheck.java"):
    p = src / rel
    if p.exists():
        dst = pending / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        if p.is_dir():
            if dst.exists():
                shutil.rmtree(dst)
            shutil.move(str(p), str(dst))
        else:
            if dst.exists():
                dst.unlink()
            shutil.move(str(p), str(dst))
        print("parked", rel)

# restore the hand-port of the creative tab (the bulk copy overwrote it)
(src / "registry" / "ModCreativeTabs.java").write_text('''package com.taczammobox.registry;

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
''', encoding="utf-8", newline=NL)
print("creative tab restored")
