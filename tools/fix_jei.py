import pathlib
import re

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
main = base / "src" / "main" / "java" / "com" / "taczammobox"
pend = base / "src" / "pending" / "java" / "com" / "taczammobox"

# the auto-fire tier table is not ported yet, so its JEI page goes with it
src = main / "compat" / "jei" / "AutoFireCategory.java"
if src.exists():
    dst = pend / "compat" / "jei" / "AutoFireCategory.java"
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(src.read_text(encoding="utf-8"), encoding="utf-8", newline=NL)
    src.unlink()
    print("AutoFireCategory parked")

p = main / "compat" / "jei" / "TaczAmmoBoxJeiPlugin.java"
t = p.read_text(encoding="utf-8")
pattern = re.compile(r"        if \(com\.taczammobox\.config\.FeatureFlags\.autoFire\(\)\) \{.*?\n        \}", re.S)
t, n = pattern.subn("        // The auto-fire tier table is still parked, so its JEI page is disabled for now.",
                    t, count=1)
p.write_text(t, encoding="utf-8", newline=NL)
print("JEI plugin trimmed:", n)
