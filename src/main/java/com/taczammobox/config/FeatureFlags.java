package com.taczammobox.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.api.item.IAttachment;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.util.AmmoChainHelper;
import com.taczammobox.util.AutoFireTier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Feature switches for the parts of the mod that hook into other mods.
 *
 * <p>Everything defaults to on, so an untouched install behaves exactly like 0.3.0.
 * Turning a switch off leaves the content in place but stops the corresponding
 * injection from doing anything, which is the escape hatch when a TACZ or Create
 * update breaks one specific behaviour.</p>
 */
public final class FeatureFlags {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static boolean autoFire = true;
    private static boolean capacityOverride = true;
    private static boolean rpmOverride = true;
    private static boolean belt = true;
    private static boolean ammoChain = true;
    private static boolean ammoFactory = true;
    private static boolean easterEggTab = true;
    private static boolean createCompat = true;
    private static boolean safeMode = false;
    /** Forge Energy for machines and sentries; off by default. */
    private static boolean energy = false;

    private FeatureFlags() {
    }

    /** Auto-fire magazine behaviour (tags, bolt skip, capacity/RPM overrides, animations). */
    public static boolean autoFire() {
        return autoFire && !safeMode;
    }

    /** 30/45/60 magazine capacity override. */
    public static boolean capacityOverride() {
        return capacityOverride && autoFire() && !safeMode;
    }

    /** 400/600/800 RPM override. */
    public static boolean rpmOverride() {
        return rpmOverride && autoFire() && !safeMode;
    }

    /** Ammo belt auto-feeding. */
    public static boolean belt() {
        return belt && !safeMode;
    }

    /** Feed belt: reload from boxed/crated ammo instead of TACZ ammo boxes. */
    public static boolean ammoChain() {
        return ammoChain && !safeMode;
    }

    /** Ammo assembler and its intermediate items. */
    public static boolean ammoFactory() {
        return ammoFactory && !safeMode;
    }

    /** Show the easter-egg creative tab contents. */
    public static boolean easterEggTab() {
        return easterEggTab;
    }

    /** Create deployer compatibility. */
    public static boolean createCompat() {
        return createCompat && !safeMode;
    }

    /** Master switch: all cross-mod behaviour off, items and machines still work. */
    public static boolean safeMode() {
        return safeMode;
    }

    /** Forge Energy gate for the machines and sentries (config: taczammobox-common.toml). */
    public static boolean energy() {
        return energy && !safeMode;
    }

    /**
     * Runtime-only shutdown of the auto-fire feature, used by the compatibility self check
     * when a TACZ update removed something we rely on. The file is left untouched so the
     * user can still see their configured value.
     */
    public static void disableAutoFire(String reason) {
        if (autoFire) {
            autoFire = false;
            capacityOverride = false;
            rpmOverride = false;
            TaczAmmoBoxMod.LOGGER.warn("[taczammobox] auto-fire disabled at runtime: {}", reason);
        }
    }

    /** Client-side apply of the server's values; never writes the local file. */
    public static void applyFromServer(boolean autoFireValue, boolean capacityOverrideValue,
            boolean rpmOverrideValue, boolean beltValue, boolean easterEggTabValue,
            boolean createCompatValue, boolean safeModeValue) {
        autoFire = autoFireValue;
        capacityOverride = capacityOverrideValue;
        rpmOverride = rpmOverrideValue;
        belt = beltValue;
        easterEggTab = easterEggTabValue;
        createCompat = createCompatValue;
        safeMode = safeModeValue;
    }

    public static void load() {
        TomlConfig config = ConfigFile.load();
        autoFire = config.getBool("features.auto_fire", autoFire);
        capacityOverride = config.getBool("features.capacity_override", capacityOverride);
        rpmOverride = config.getBool("features.rpm_override", rpmOverride);
        belt = config.getBool("features.belt", belt);
        ammoChain = config.getBool("features.ammo_chain", ammoChain);
        ammoFactory = config.getBool("features.ammo_factory", ammoFactory);
        easterEggTab = config.getBool("features.easter_egg_tab", easterEggTab);
        createCompat = config.getBool("features.create_compat", createCompat);
        safeMode = config.getBool("features.safe_mode", safeMode);
        energy = config.getBool("features.energy", energy);
    }

    /** Writes the current flags back (the file is shared with the energy settings). */
    private static void save() {
        ConfigFile.save();
    }

    /** Called by {@link ConfigFile#save()}; appends the [features] section. */
    static void appendSections(StringBuilder builder) {
        builder.append("\n#Master switches for the behaviour of the mod / 模组各功能的总开关\n");
        builder.append("[features]\n");
        ConfigFile.entry(builder, "auto_fire", String.valueOf(autoFire),
                "Auto-fire magazines (bolt skip, capacity and RPM overrides)",
                "自动击发弹匣（跳过拉栓、容量与射速覆盖）");
        ConfigFile.entry(builder, "capacity_override", String.valueOf(capacityOverride),
                "Apply the magazine capacity override", "应用弹匣容量覆盖");
        ConfigFile.entry(builder, "rpm_override", String.valueOf(rpmOverride),
                "Apply the magazine RPM override", "应用弹匣射速覆盖");
        ConfigFile.entry(builder, "belt", String.valueOf(belt),
                "Ammo belt auto-feeding", "自动供弹弹链");
        ConfigFile.entry(builder, "ammo_chain", String.valueOf(ammoChain),
                "Reload from boxed/crated ammo with the chain", "弹链从盒装/箱装弹药换弹");
        ConfigFile.entry(builder, "ammo_factory", String.valueOf(ammoFactory),
                "Ammo assembler and its intermediate items", "弹药装配机与中间物品");
        ConfigFile.entry(builder, "easter_egg_tab", String.valueOf(easterEggTab),
                "Show the easter-egg items in the creative tab", "创造栏显示彩蛋物品");
        ConfigFile.entry(builder, "create_compat", String.valueOf(createCompat),
                "Create deployer compatibility", "Create 部署器兼容");
        ConfigFile.entry(builder, "safe_mode", String.valueOf(safeMode),
                "Disable all cross-mod behaviour (items and machines keep working)",
                "关闭所有跨模组行为（物品与机器仍可用）");
        ConfigFile.entry(builder, "energy", String.valueOf(energy),
                "Forge Energy for machines and sentries; blocks placed before enabling must be replaced",
                "机器/炮台消耗 FE；开启前已放下的方块需要拆掉重放");
    }

    /** Human readable snapshot for the startup log. */
    public static String describe() {
        return "autoFire=" + autoFire() + ", capacity=" + capacityOverride() + ", rpm=" + rpmOverride()
                + ", belt=" + belt() + ", easterEgg=" + easterEggTab() + ", create=" + createCompat()
                + ", safeMode=" + safeMode;
    }

    // ---------------------------------------------------------------------
    // Bridge for the mixins that are merged into TACZ classes.
    //
    // An injected body physically lives inside the target class, so every class it
    // references is resolved by TACZ's own module class loader. Going through this
    // single class (and catching Throwable in the hooks) keeps a refused lookup from
    // escalating into NoClassDefFoundError: the one behaviour goes quiet instead.
    // ---------------------------------------------------------------------

    /**
     * Capacity override for the tier magazine in {@code stack}, or {@code -1} when it is
     * not one, or when the tier is infinite: the easter magazine keeps the gun's own
     * capacity (plus the level III extended-magazine effect) instead of a fixed number.
     */
    public static int tierCapacityFor(ItemStack stack) {
        AutoFireTier tier = AutoFireTier.of(stack);
        if (tier == null || tier.isInfinite()) {
            return -1;
        }
        return tier.capacity();
    }

    /** Shot interval in milliseconds of the tier magazine in {@code stack}, or {@code -1}. */
    public static long tierIntervalFor(ItemStack stack) {
        AutoFireTier tier = AutoFireTier.of(stack);
        return tier == null ? -1L : tier.shootInterval();
    }

    /**
     * True when {@code stack} is one of our auto-fire magazines, either as a loose
     * attachment item or mounted on a gun.
     */
    public static boolean isTierMagazine(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof IAttachment attachment) {
            return AutoFireTier.of(attachment.getAttachmentId(stack)) != null;
        }
        return AutoFireTier.of(stack) != null;
    }

    /** Attachment ids of every tier, for the allow-attachment tag rewrite. */
    public static List<String> tierAttachmentIds() {
        List<String> ids = new ArrayList<>();
        for (AutoFireTier tier : AutoFireTier.all()) {
            ids.add(tier.id().toString());
        }
        return ids;
    }

    /** True only for the creative-only (easter-egg) magazine set. */
    public static boolean isEasterTierMagazine(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        AutoFireTier tier = stack.getItem() instanceof IAttachment attachment
                ? AutoFireTier.of(attachment.getAttachmentId(stack))
                : AutoFireTier.of(stack);
        return tier != null && tier.isEasterEgg();
    }

    /** Feed belt lookup, kept here so the reload mixin only talks to this class. */

    public static boolean chainHasReloadSource(Player player, ItemStack gunStack) {
        return ammoChain() && AmmoChainHelper.hasReloadSource(player, gunStack);
    }

    /**
     * Clears TACZ's synced bolting flag.
     *
     * <p>1.21 keeps the bolt state both in {@code ShooterDataHolder} and in a synced data
     * key; the shoot gate looks at the synced copy, so clearing only the holder fields left
     * the gun asking for a bolt after every shot. Errors are ignored: on a TACZ build
     * without the key the holder fields above still do most of the work.</p>
     */
    public static void clearBolting(net.minecraft.world.entity.LivingEntity shooter) {
        try {
            com.tacz.guns.entity.sync.ModSyncedEntityData.IS_BOLTING_KEY.setValue(shooter, false);
        } catch (Throwable ignored) {
            // Key missing or renamed; nothing else to do.
        }
    }
}
