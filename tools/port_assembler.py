import pathlib
import re

NL = chr(10)
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- assembler block: menu ctor takes data
p = main / "block" / "AmmoAssemblerBlock.java"
t = p.read_text(encoding="utf-8")
t = t.replace("(id, inventory, p) -> new com.taczammobox.menu.AmmoAssemblerMenu(id, inventory, machine),",
              "(id, inventory, p) -> new com.taczammobox.menu.AmmoAssemblerMenu(id, inventory, machine, machine.getData()),")
p.write_text(t, encoding="utf-8", newline=NL)
print("assembler block patched")

# ---------------------------------------------------------------- assembler BE
p = main / "block" / "AmmoAssemblerBlockEntity.java"
t = p.read_text(encoding="utf-8")
t = t.replace("com.taczammobox.config.FeatureFlags.ammoFactory()", "true")
t = t.replace("import com.taczammobox.config.FeatureFlags;" + NL, "")
old = """            neighbour.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite())
                    .ifPresent(source -> {
                        AutoIoHelper.pull(input, source);
                    });"""
new = """            net.neoforged.neoforge.items.IItemHandler source = this.level == null ? null
                    : this.level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                            neighbour.getBlockPos(), direction.getOpposite());
            if (source != null) {
                AutoIoHelper.pull(input, source);
            }"""
t = t.replace(old, new)
old2 = """            neighbour.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite())
                    .ifPresent(target -> {
                        ItemStack remainder = ItemHandlerHelper.insertItem(target, outputStack.copy(), false);
                        output.setStackInSlot(0, remainder);
                    });"""
new2 = """            net.neoforged.neoforge.items.IItemHandler target = this.level == null ? null
                    : this.level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                            neighbour.getBlockPos(), direction.getOpposite());
            if (target != null) {
                ItemStack remainder = net.neoforged.neoforge.items.ItemHandlerHelper
                        .insertItem(target, outputStack.copy(), false);
                output.setStackInSlot(0, remainder);
            }"""
t = t.replace(old2, new2)
p.write_text(t, encoding="utf-8", newline=NL)
print("assembler BE patched")

# ---------------------------------------------------------------- recipes: holders and settings
p = main / "util" / "AssemblerRecipes.java"
t = p.read_text(encoding="utf-8")
t = t.replace("""                for (GunSmithTableRecipe recipe : manager.getAllRecipesFor(
                        ModRecipe.GUN_SMITH_TABLE_CRAFTING.get())) {""",
"""                for (var holder : manager.getAllRecipesFor(
                        com.tacz.guns.crafting.ModRecipe.GUN_SMITH_TABLE_CRAFTING.get())) {
                    GunSmithTableRecipe recipe = holder.value();""")
t = t.replace(".add(new Entry(recipe.getId(), output.copy(), List.copyOf(inputs),",
              ".add(new Entry(holder.id(), output.copy(), List.copyOf(inputs),")
t = t.replace("AmmoFactorySettings.ticksFor(ammoId)", "40")
t = t.replace("import com.taczammobox.config.AmmoFactorySettings;" + NL, "")
p.write_text(t, encoding="utf-8", newline=NL)
print("assembler recipes patched")
