package com.taczammobox.config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tiny reader for Forge-style TOML config files: {@code [section]} headers plus
 * {@code key = value} lines, with {@code #} comments and dotted section names.
 *
 * <p>Keeping the parser local lets the mod reload its config with
 * {@code /taczammobox reload} (Forge's own spec objects are only refreshed on world load),
 * while the files still look and behave like a normal Forge config.</p>
 */
public final class TomlConfig {
    /** True when the last {@link #read(Path)} hit a read/parse error. */
    private static volatile boolean failed;

    public static boolean lastReadFailed() {
        return failed;
    }

    private final Map<String, String> values = new LinkedHashMap<>();

    private TomlConfig() {
    }

    public static TomlConfig read(Path file) {
        failed = false;
        TomlConfig config = new TomlConfig();
        if (!Files.exists(file)) {
            return config;
        }
        try {
            String section = "";
            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.substring(1, line.length() - 1).trim();
                    continue;
                }
                int equals = line.indexOf('=');
                if (equals < 0) {
                    continue;
                }
                String key = line.substring(0, equals).trim();
                String value = line.substring(equals + 1).trim();
                int comment = value.indexOf('#');
                if (comment >= 0) {
                    value = value.substring(0, comment).trim();
                }
                config.values.put(section.isEmpty() ? key : section + "." + key, value);
            }
        } catch (Exception exception) {
            // A broken file falls back to the defaults the caller passes in, but the
            // player must be able to see why their settings were ignored - and the
            // caller must not write the defaults back over the broken file.
            failed = true;
            com.taczammobox.TaczAmmoBoxMod.LOGGER.warn(
                    "[taczammobox] could not read {}; using defaults", file, exception);
        }
        return config;
    }

    public boolean getBool(String key, boolean fallback) {
        String value = this.values.get(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    public int getInt(String key, int fallback) {
        String value = this.values.get(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    public double getDouble(String key, double fallback) {
        String value = this.values.get(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    /** Parses a simple {@code ["a", "b"]} array of quoted strings. */
    public java.util.List<String> getStringList(String key, java.util.List<String> fallback) {
        String value = this.values.get(key);
        if (value == null || !value.startsWith("[")) {
            return fallback;
        }
        String body = value.substring(1, value.endsWith("]") ? value.length() - 1 : value.length());
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String part : body.split(",")) {
            String token = part.trim();
            if (token.isEmpty()) {
                continue;
            }
            if (token.length() >= 2 && token.startsWith("\"") && token.endsWith("\"")) {
                token = token.substring(1, token.length() - 1);
            }
            out.add(token);
        }
        return out;
    }

    public String getString(String key, String fallback) {
        String value = this.values.get(key);
        if (value == null) {
            return fallback;
        }
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
