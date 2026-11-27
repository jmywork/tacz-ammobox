import pathlib

NL = chr(10)
res = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\resources")
assets = res / "assets" / "taczammobox"


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline=NL)


# The block model must be invisible: the block entity renderer draws the model, so the
# block itself only contributes its particle texture.
for variant in ("friendly", "neutral", "hostile"):
    write(assets / "blockstates" / f"sentry_{variant}.json",
          '{' + NL + '  "variants": {' + NL + '    "facing=north": { "model": "taczammobox:block/sentry_particle_' + variant + '" },' + NL +
          '    "facing=east": { "model": "taczammobox:block/sentry_particle_' + variant + '", "y": 90 },' + NL +
          '    "facing=south": { "model": "taczammobox:block/sentry_particle_' + variant + '", "y": 180 },' + NL +
          '    "facing=west": { "model": "taczammobox:block/sentry_particle_' + variant + '", "y": 270 }' + NL +
          '  }' + NL + '}' + NL)
    write(assets / "models" / "block" / f"sentry_particle_{variant}.json",
          '{' + NL + '  "textures": {' + NL + '    "particle": "taczammobox:block/sentry_' + variant + '"' + NL +
          '  },' + NL + '  "elements": []' + NL + '}' + NL)
    # the item form is drawn by the block entity without level renderer
    write(assets / "models" / "item" / f"sentry_{variant}.json",
          '{' + NL + '  "parent": "builtin/entity"' + NL + '}' + NL)

print("blockstates, particle models and item models refreshed")
