import json
import pathlib

NL = chr(10)
lang = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\resources\assets\taczammobox\lang")

additions = {
    "zh_cn.json": {
        "container.taczammobox.ammo_packer": "弹药打包机",
        "container.taczammobox.ammo_loader": "弹药装填机",
        "container.taczammobox.ammo_assembler": "弹药装配机",
        "item.taczammobox.box.rounds": "内含 %s 发",
    },
    "en_us.json": {
        "container.taczammobox.ammo_packer": "Ammo Packer",
        "container.taczammobox.ammo_loader": "Ammo Loader",
        "container.taczammobox.ammo_assembler": "Ammo Assembler",
        "item.taczammobox.box.rounds": "Holds %s rounds",
    },
}

for name, extra in additions.items():
    path = lang / name
    data = json.loads(path.read_text(encoding="utf-8"))
    changed = 0
    for key, value in extra.items():
        if key not in data:
            data[key] = value
            changed += 1
    if changed:
        path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + NL, encoding="utf-8", newline=NL)
    print(name, "added", changed, "keys")
