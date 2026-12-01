package com.taczammobox.config;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * One common config file for the mod, written in the usual Forge TOML style:
 * {@code [section]} headers, tab-indented keys and a bilingual comment above each key.
 *
 * <p>Feature flags and the energy rates share this file so players have a single place to
 * look; {@link #save()} asks each settings class to append its own sections.</p>
 */
public final class ConfigFile {
    private static boolean loading;

    private ConfigFile() {
    }

    public static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve(TaczAmmoBoxMod.MOD_ID + "-common.toml");
    }

    public static TomlConfig load() {
        loading = true;
        try {
            return TomlConfig.read(path());
        } finally {
            loading = false;
        }
    }

    /** Rewrites the whole file from the current in-memory values. */
    public static void save() {
        if (loading) {
            return;
        }
        if (TomlConfig.lastReadFailed() && java.nio.file.Files.exists(path())) {
            // Writing the defaults back would erase whatever the player had; leave the
            // broken file alone so it can be fixed by hand.
            TaczAmmoBoxMod.LOGGER.warn(
                    "[taczammobox] not rewriting {} because reading it failed", path());
            return;
        }
        Path file = path();
        try {
            Files.createDirectories(file.getParent());
            StringBuilder builder = new StringBuilder();
            builder.append("# TACZ Ammo Box — common config\n");
            builder.append("# 修改后可用 /taczammobox reload 重新读取；带 energy 的开关需要拆掉重放方块才会挂上能量口。\n");
            builder.append("# Edit values freely; /taczammobox reload re-reads them. The energy port is attached when a block is placed.\n");
            WasteSettings.appendSections(builder);
            FeatureFlags.appendSections(builder);
            EnergySettings.appendSections(builder);
            Files.writeString(file, builder.toString(), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            TaczAmmoBoxMod.LOGGER.error("[taczammobox] could not write {}", file, exception);
        }
    }

    /** Comment block helper: English line, then the Chinese one, then the key. */
    static void entry(StringBuilder builder, String key, String value, String commentEn, String commentCn) {
        builder.append('\t').append("# ").append(commentEn).append('\n');
        builder.append('\t').append("# ").append(commentCn).append('\n');
        builder.append('\t').append(key).append(" = ").append(value).append('\n');
    }
}
