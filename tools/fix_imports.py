import pathlib
import re

NL = chr(10)
src = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

dead_imports = [
    "import net.neoforged.neoforge.capabilities.ForgeCapabilities;" + NL,
    "import net.neoforged.neoforge.capabilities.Capability;" + NL,
    "import net.neoforged.neoforge.common.util.LazyOptional;" + NL,
    "import net.minecraftforge.fml.DistExecutor;" + NL,
    "import net.minecraftforge.fml.LogicalSide;" + NL,
    "import net.minecraftforge.fml.ModLoadingContext;" + NL,
    "import net.neoforged.neoforge.network.NetworkEvent;" + NL,
    "import net.neoforged.neoforge.network.NetworkRegistry;" + NL,
    "import net.neoforged.neoforge.network.simple.SimpleChannel;" + NL,
    "import net.minecraftforge.network.simple.SimpleChannel;" + NL,
    "import net.neoforged.neoforge.event.TickEvent;" + NL,
    "import net.neoforged.neoforge.event.tick.TickEvent;" + NL,
    "import net.minecraftforge.api.distmarker.Dist;" + NL,
    "import net.neoforged.neoforge.client.event.ContainerScreenEvent;" + NL,
]

tick_map = [
    ("TickEvent.ClientTickEvent", "net.neoforged.neoforge.client.event.ClientTickEvent"),
    ("TickEvent.ServerTickEvent", "net.neoforged.neoforge.event.tick.ServerTickEvent"),
    ("TickEvent.LevelTickEvent", "net.neoforged.neoforge.event.tick.LevelTickEvent"),
    ("TickEvent.PlayerTickEvent", "net.neoforged.neoforge.event.tick.PlayerTickEvent"),
]

changed = 0
for path in src.rglob("*.java"):
    t = path.read_text(encoding="utf-8")
    original = t

    for imp in dead_imports:
        t = t.replace(imp, "")

    for old, new in tick_map:
        if old in t:
            t = t.replace(old, new)
            if "import " + new + ";" not in t:
                t = t.replace("import net.neoforged.bus.api.SubscribeEvent;",
                              "import " + new + ";" + NL + "import net.neoforged.bus.api.SubscribeEvent;")

    # EventBusSubscriber annotation moved out of Mod
    if "@Mod.EventBusSubscriber" in t:
        t = t.replace("@Mod.EventBusSubscriber", "@EventBusSubscriber")
        if "import net.neoforged.fml.common.EventBusSubscriber;" not in t:
            t = t.replace("import net.neoforged.fml.common.Mod;",
                          "import net.neoforged.fml.common.Mod;" + NL
                          + "import net.neoforged.fml.common.EventBusSubscriber;")

    if t != original:
        path.write_text(t, encoding="utf-8", newline=NL)
        changed += 1

print("cleaned", changed, "files")
