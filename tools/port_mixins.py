import json
import pathlib
import re

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
main = base / "src" / "main" / "java" / "com" / "taczammobox"
pend = base / "src" / "pending" / "java" / "com" / "taczammobox"
res = base / "src" / "main" / "resources"

mixins = [
    "AbstractGunItemReloadMixin",
    "AnimationStateMachineMixin",
    "AttachmentDataUtilsMixin",
    "AttachmentsTagMixin",
    "DeployerBlockEntityMixin",
    "DeployerHandlerMixin",
    "GunDataShootIntervalMixin",
    "LocalPlayerShootChamberMixin",
    "ModernKineticGunBoltMixin",
    "SoundPlayManagerMixin",
]

server, client = [], []
for name in mixins:
    src = pend / "mixin" / (name + ".java")
    if not src.exists():
        print("missing", name)
        continue
    t = src.read_text(encoding="utf-8")
    # 1.21 import paths
    t = t.replace("net.minecraftforge.eventbus.api", "net.neoforged.bus.api")
    t = t.replace("net.minecraftforge.api.distmarker", "net.neoforged.api.distmarker")
    t = t.replace("net.minecraftforge.fml.common.Mod", "net.neoforged.fml.common.Mod")
    t = t.replace("net.minecraftforge.registries", "net.neoforged.neoforge.registries")
    dst = main / "mixin" / (name + ".java")
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(t, encoding="utf-8", newline=NL)
    (client if name in ("AnimationStateMachineMixin", "SoundPlayManagerMixin",
                        "LocalPlayerShootChamberMixin") else server).append(name)
    print("ported", name)

config = {
    "required": True,
    "minVersion": "0.8",
    "package": "com.taczammobox.mixin",
    "compatibilityLevel": "JAVA_21",
    "mixins": server,
    "client": client,
    "injectors": {"defaultRequire": 1},
}
(res / "taczammobox.mixins.json").write_text(json.dumps(config, indent=2) + NL, encoding="utf-8", newline=NL)
print("mixin config written")

# register the config in the mod metadata
meta = res / "META-INF" / "neoforge.mods.toml"
t = meta.read_text(encoding="utf-8")
if "taczammobox.mixins.json" not in t:
    t += NL + '[[mixins]]' + NL + 'config="taczammobox.mixins.json"' + NL
    meta.write_text(t, encoding="utf-8", newline=NL)
    print("mods.toml updated")
