import pathlib
import re

NL = chr(10)
src = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- simple renames
simple = [
    ("org.jetbrains.annotations.Nullable", "javax.annotation.Nullable"),
    ("org.jetbrains.annotations.NotNull", "javax.annotation.Nonnull"),
    ("net.minecraftforge.items.ItemHandlerHelper", "net.neoforged.neoforge.items.ItemHandlerHelper"),
    ("net.minecraftforge.items.ItemStackHandler", "net.neoforged.neoforge.items.ItemStackHandler"),
    ("net.minecraftforge.items.IItemHandler", "net.neoforged.neoforge.items.IItemHandler"),
    ("net.minecraftforge.items.wrapper", "net.neoforged.neoforge.items.wrapper"),
]

for path in src.rglob("*.java"):
    t = path.read_text(encoding="utf-8")
    original = t
    for old, new in simple:
        t = t.replace(old, new)
    if t != original:
        path.write_text(t, encoding="utf-8", newline=NL)

print("imports normalised")


def find_matching(text, start, open_char='{', close_char='}'):
    """Index of the brace that closes the block opened at or after `start`."""
    i = text.find(open_char, start)
    if i < 0:
        return -1
    depth = 0
    while i < len(text):
        ch = text[i]
        if ch == open_char:
            depth += 1
        elif ch == close_char:
            depth -= 1
            if depth == 0:
                return i
        i += 1
    return -1


# ---------------------------------------------------------------- capability blocks
method_pat = re.compile(r'@Override\s*\n\s*public\s*<T>\s*LazyOptional<T>\s*getCapability\([^)]*\)\s*\{')
invalidate_pat = re.compile(r'@Override\s*\n\s*public\s*void\s*invalidateCaps\(\)\s*\{')

for path in src.rglob("*.java"):
    t = path.read_text(encoding="utf-8")
    original = t
    # drop the getCapability override entirely: capabilities are registered from the mod bus
    while True:
        m = method_pat.search(t)
        if not m:
            break
        end = find_matching(t, m.end() - 1)
        if end < 0:
            break
        # swallow the trailing newline
        cut_end = end + 1
        while cut_end < len(t) and t[cut_end] in " \t":
            cut_end += 1
        if cut_end < len(t) and t[cut_end] == "\n":
            cut_end += 1
        t = t[:m.start()] + t[cut_end:]

    while True:
        m = invalidate_pat.search(t)
        if not m:
            break
        end = find_matching(t, m.end() - 1)
        if end < 0:
            break
        cut_end = end + 1
        while cut_end < len(t) and t[cut_end] in " \t":
            cut_end += 1
        if cut_end < len(t) and t[cut_end] == "\n":
            cut_end += 1
        t = t[:m.start()] + t[cut_end:]

    # LazyOptional field declarations hold the handler; keep only the wrapped value
    t = re.sub(r'\n\s*private final LazyOptional<IItemHandler(?:Modifiable)?> \w+ = LazyOptional\.of\(\(\) -> [^;]+\);',
               '', t)
    t = re.sub(r'\n\s*private final Map<Direction, LazyOptional<IItemHandler>> \w+ = new EnumMap<>\(Direction\.class\);',
               '', t)
    t = re.sub(r'\n\s*\w+\.put\(direction, LazyOptional\.of\(\(\) -> new SideHandler\(direction\)\)\);',
               '', t)

    if t != original:
        path.write_text(t, encoding="utf-8", newline=NL)

print("capability overrides removed")

# ---------------------------------------------------------------- neighbour lookups
lookup = re.compile(
    r'(?P<be>[\w.]+)\.getCapability\(ForgeCapabilities\.ITEM_HANDLER,\s*(?P<side>[^)]+)\)\.ifPresent\('
    r'(?P<name>\w+)\s*->\s*\{')

for path in src.rglob("*.java"):
    t = path.read_text(encoding="utf-8")
    original = t
    while True:
        m = lookup.search(t)
        if not m:
            break
        end = find_matching(t, m.end() - 1)
        if end < 0:
            break
        # end points at the '}' of the lambda body; the call closes with ')' and ';'
        close = t.index(')', end)
        body = t[m.end():end]
        replacement = (
            "net.neoforged.neoforge.items.IItemHandler " + m.group('name')
            + " = this.level == null ? null : this.level.getCapability("
            + "net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, "
            + m.group('be') + ".getBlockPos(), " + m.group('side') + ");" + NL
            + "            if (" + m.group('name') + " != null) {" + body + "}")
        t = t[:m.start()] + replacement + t[close + 1:]
    if t != original:
        path.write_text(t, encoding="utf-8", newline=NL)

print("neighbour lookups rewritten")
