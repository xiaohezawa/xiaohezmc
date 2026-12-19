package bck.xahz.fabricmc.demo.def.config;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * JSON 配置，存在 {@code config/xiaohez.json}。
 *
 * <p>4.0.0 起按分类存放：{@code qi}（启）、{@code magic}（法术）、{@code funny}（整蛊模式），
 * 命令形式是 {@code /xhz config <分类> <键> <值>}。这里同时是命令的键表来源，
 * 所以「命令里能改的」和「配置文件里有的」永远一致。</p>
 *
 * <p>2.x 的扁平键（{@code qi_range} 等）读取时会自动迁移到新结构，迁移后置空、不再写出。</p>
 */
public final class XiaohezConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "xiaohez.json";

    private static XiaohezConfig instance;

    @SerializedName("qi")
    private QiSettings qi = new QiSettings();

    @SerializedName("magic")
    private MagicSettings magic = new MagicSettings();

    @SerializedName("funny")
    private FunnySettings funny = new FunnySettings();

    /** 2.x 老键，只用来迁移一次。 */
    @SerializedName("qi_range")
    private Integer legacyQiRange;
    @SerializedName("qi_effect_interval_ticks")
    private Integer legacyQiInterval;
    @SerializedName("qi_effect_duration_ticks")
    private Integer legacyQiDuration;

    private XiaohezConfig() {
    }

    public static XiaohezConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static QiSettings qi() {
        return get().qi;
    }

    public static MagicSettings magic() {
        return get().magic;
    }

    public static FunnySettings funny() {
        return get().funny;
    }

    /** 启相关。 */
    public static final class QiSettings {
        /** 触发效果的半径（格）。 */
        @SerializedName("range")
        public int range = 5;

        /** 效果每隔多久造成一次伤害（tick）。 */
        @SerializedName("effect_interval_ticks")
        public int effectIntervalTicks = 40;

        /** 效果每次被附加时的持续时间（tick）。 */
        @SerializedName("effect_duration_ticks")
        public int effectDurationTicks = 60;
    }

    /** 法术与魔力相关，全部可在 {@code /xhz config magic <键> <值>} 里改。 */
    public static final class MagicSettings {
        @SerializedName("mana_max")
        public int manaMax = 100;
        @SerializedName("mana_regen_ticks")
        public int manaRegenTicks = 10;

        /** 「法术提升」每次回魔间隔额外回复的魔力量（点）。 */
        @SerializedName("spell_power_mana_bonus")
        public int spellPowerManaBonus = 1;

        /** 「法术提升」给伤害型法术额外增加的伤害（点）。 */
        @SerializedName("spell_power_damage_bonus")
        public int spellPowerDamageBonus = 50;

        /** 玩家死亡（未被「死而不生」挡下时）复活后自动发放的生命之石数量。 */
        @SerializedName("death_life_gem_grant")
        public int deathLifeGemGrant = 10;

        @SerializedName("quake_palm_mana")
        public int quakePalmMana = 18;
        @SerializedName("quake_palm_max_level")
        public int quakePalmMaxLevel = 3;
        @SerializedName("quake_palm_damage_1")
        public int quakePalmDamage1 = 100;
        @SerializedName("quake_palm_damage_2")
        public int quakePalmDamage2 = 225;
        @SerializedName("quake_palm_damage_3")
        public int quakePalmDamage3 = 450;
        @SerializedName("quake_palm_range")
        public int quakePalmRange = 5;

        @SerializedName("sacrifice_mana")
        public int sacrificeMana = 10;
        @SerializedName("sacrifice_max_level")
        public int sacrificeMaxLevel = 2;
        @SerializedName("sacrifice_repair_per_level")
        public int sacrificeRepairPerLevel = 10;

        @SerializedName("ignite_mana")
        public int igniteMana = 8;
        @SerializedName("ignite_max_level")
        public int igniteMaxLevel = 1;
        @SerializedName("enderstep_mana")
        public int enderstepMana = 10;
        @SerializedName("enderstep_max_level")
        public int enderstepMaxLevel = 3;
        @SerializedName("voidgaze_mana")
        public int voidgazeMana = 14;
        @SerializedName("voidgaze_max_level")
        public int voidgazeMaxLevel = 2;

        @SerializedName("weather_mana")
        public int weatherMana = 10;
        @SerializedName("weather_max_level")
        public int weatherMaxLevel = 3;
        @SerializedName("weather_seconds_per_level")
        public int weatherSecondsPerLevel = 60;

        @SerializedName("lightning_mana")
        public int lightningMana = 15;
        @SerializedName("lightning_max_level")
        public int lightningMaxLevel = 3;
        @SerializedName("lightning_bolts_per_level")
        public int lightningBoltsPerLevel = 1;
        @SerializedName("lightning_range")
        public int lightningRange = 24;

        @SerializedName("summon_mana")
        public int summonMana = 15;
        @SerializedName("summon_max_level")
        public int summonMaxLevel = 3;
        @SerializedName("summon_health_per_level")
        public int summonHealthPerLevel = 3;
        @SerializedName("summon_count_per_level")
        public int summonCountPerLevel = 1;

        @SerializedName("hukou_mana")
        public int hukouMana = 5;
        @SerializedName("hukou_max_level")
        public int hukouMaxLevel = 2;
        @SerializedName("hukou_seconds_per_level")
        public int hukouSecondsPerLevel = 7;
        @SerializedName("hukou_range")
        public int hukouRange = 5;

        /** 撼地掌的等级伤害；超过 3 级时沿用 3 级的数值。 */
        public int quakePalmDamage(int level) {
            return switch (Math.max(1, level)) {
                case 1 -> quakePalmDamage1;
                case 2 -> quakePalmDamage2;
                default -> quakePalmDamage3;
            };
        }
    }

    /** 整蛊模式：默认关闭，关闭时模组不干预任何原版行为与战利品。 */
    public static final class FunnySettings {
        @SerializedName("enabled")
        public boolean enabled = false;

        /** 每个宝箱额外刷几件整蛊物。 */
        @SerializedName("chest_rolls")
        public int chestRolls = 2;

        /** 晚上牲畜打人的伤害。 */
        @SerializedName("animal_damage")
        public int animalDamage = 2;

        /** 僵尸每 2 秒丢钻石的概率（百分比）。 */
        @SerializedName("zombie_diamond_chance")
        public int zombieDiamondChance = 15;

        /** 每箱额外给一件「真货」的概率（百分比）：0 = 纯整蛊，默认 60。 */
        public int realLootWeight = 60;

        /** 地形宝箱：候选点真正放下箱子的百分比概率（0~100），只在整蛊模式里生效。 */
        @SerializedName("chest_chance")
        public int chestChance = 8;
    }

    // ---------------- 命令键表 ----------------

    /** 一个可在命令里读写的整数配置项。 */
    public record IntSetting(String category, String key, int min, int max, IntSupplier get, IntConsumer set) {
    }

    private static final Map<String, Map<String, IntSetting>> SETTINGS = buildSettings();

    /** 分类 -> 键 -> 配置项，顺序稳定，命令列表直接用。 */
    public static Map<String, Map<String, IntSetting>> settings() {
        return SETTINGS;
    }

    private static Map<String, Map<String, IntSetting>> buildSettings() {
        Map<String, Map<String, IntSetting>> all = new LinkedHashMap<>();

        Map<String, IntSetting> qi = new LinkedHashMap<>();
        add(qi, "qi", "range", 1, 128, () -> qi().range, v -> qi().range = v);
        add(qi, "qi", "effect_interval_ticks", 1, 72000,
                () -> qi().effectIntervalTicks, v -> qi().effectIntervalTicks = v);
        add(qi, "qi", "effect_duration_ticks", 1, 72000,
                () -> qi().effectDurationTicks, v -> qi().effectDurationTicks = v);
        all.put("qi", qi);

        Map<String, IntSetting> magic = new LinkedHashMap<>();
        add(magic, "magic", "mana_max", 1, 100000, () -> magic().manaMax, v -> magic().manaMax = v);
        add(magic, "magic", "mana_regen_ticks", 1, 72000,
                () -> magic().manaRegenTicks, v -> magic().manaRegenTicks = v);
        add(magic, "magic", "quake_palm_mana", 0, 100000,
                () -> magic().quakePalmMana, v -> magic().quakePalmMana = v);
        add(magic, "magic", "quake_palm_max_level", 1, 10,
                () -> magic().quakePalmMaxLevel, v -> magic().quakePalmMaxLevel = v);
        add(magic, "magic", "quake_palm_damage_1", 0, 100000,
                () -> magic().quakePalmDamage1, v -> magic().quakePalmDamage1 = v);
        add(magic, "magic", "quake_palm_damage_2", 0, 100000,
                () -> magic().quakePalmDamage2, v -> magic().quakePalmDamage2 = v);
        add(magic, "magic", "quake_palm_damage_3", 0, 100000,
                () -> magic().quakePalmDamage3, v -> magic().quakePalmDamage3 = v);
        add(magic, "magic", "quake_palm_range", 1, 64,
                () -> magic().quakePalmRange, v -> magic().quakePalmRange = v);
        add(magic, "magic", "sacrifice_mana", 0, 100000,
                () -> magic().sacrificeMana, v -> magic().sacrificeMana = v);
        add(magic, "magic", "sacrifice_max_level", 1, 10,
                () -> magic().sacrificeMaxLevel, v -> magic().sacrificeMaxLevel = v);
        add(magic, "magic", "sacrifice_repair_per_level", 0, 100000,
                () -> magic().sacrificeRepairPerLevel, v -> magic().sacrificeRepairPerLevel = v);
        add(magic, "magic", "ignite_mana", 0, 100000, () -> magic().igniteMana, v -> magic().igniteMana = v);
        add(magic, "magic", "ignite_max_level", 1, 10,
                () -> magic().igniteMaxLevel, v -> magic().igniteMaxLevel = v);
        add(magic, "magic", "enderstep_mana", 0, 100000, () -> magic().enderstepMana, v -> magic().enderstepMana = v);
        add(magic, "magic", "enderstep_max_level", 1, 10,
                () -> magic().enderstepMaxLevel, v -> magic().enderstepMaxLevel = v);
        add(magic, "magic", "voidgaze_mana", 0, 100000, () -> magic().voidgazeMana, v -> magic().voidgazeMana = v);
        add(magic, "magic", "voidgaze_max_level", 1, 10,
                () -> magic().voidgazeMaxLevel, v -> magic().voidgazeMaxLevel = v);
        add(magic, "magic", "weather_mana", 0, 100000, () -> magic().weatherMana, v -> magic().weatherMana = v);
        add(magic, "magic", "weather_max_level", 1, 10,
                () -> magic().weatherMaxLevel, v -> magic().weatherMaxLevel = v);
        add(magic, "magic", "weather_seconds_per_level", 1, 86400,
                () -> magic().weatherSecondsPerLevel, v -> magic().weatherSecondsPerLevel = v);
        add(magic, "magic", "lightning_mana", 0, 100000,
                () -> magic().lightningMana, v -> magic().lightningMana = v);
        add(magic, "magic", "lightning_max_level", 1, 10,
                () -> magic().lightningMaxLevel, v -> magic().lightningMaxLevel = v);
        add(magic, "magic", "lightning_bolts_per_level", 1, 32,
                () -> magic().lightningBoltsPerLevel, v -> magic().lightningBoltsPerLevel = v);
        add(magic, "magic", "lightning_range", 1, 128,
                () -> magic().lightningRange, v -> magic().lightningRange = v);
        add(magic, "magic", "summon_mana", 0, 100000, () -> magic().summonMana, v -> magic().summonMana = v);
        add(magic, "magic", "summon_max_level", 1, 10,
                () -> magic().summonMaxLevel, v -> magic().summonMaxLevel = v);
        add(magic, "magic", "summon_health_per_level", 1, 100000,
                () -> magic().summonHealthPerLevel, v -> magic().summonHealthPerLevel = v);
        add(magic, "magic", "summon_count_per_level", 1, 32,
                () -> magic().summonCountPerLevel, v -> magic().summonCountPerLevel = v);
        add(magic, "magic", "hukou_mana", 0, 100000, () -> magic().hukouMana, v -> magic().hukouMana = v);
        add(magic, "magic", "hukou_max_level", 1, 10,
                () -> magic().hukouMaxLevel, v -> magic().hukouMaxLevel = v);
        add(magic, "magic", "hukou_seconds_per_level", 1, 86400,
                () -> magic().hukouSecondsPerLevel, v -> magic().hukouSecondsPerLevel = v);
        add(magic, "magic", "hukou_range", 1, 64,
                () -> magic().hukouRange, v -> magic().hukouRange = v);
        all.put("magic", magic);

        Map<String, IntSetting> funny = new LinkedHashMap<>();
        add(funny, "funny", "chest_rolls", 0, 16, () -> funny().chestRolls, v -> funny().chestRolls = v);
        add(funny, "funny", "animal_damage", 0, 1000,
                () -> funny().animalDamage, v -> funny().animalDamage = v);
        add(funny, "funny", "zombie_diamond_chance", 0, 100,
                () -> funny().zombieDiamondChance, v -> funny().zombieDiamondChance = v);
        add(funny, "funny", "real_loot_weight", 0, 100,
                () -> funny().realLootWeight, v -> funny().realLootWeight = v);
        add(funny, "funny", "chest_chance", 0, 100,
                () -> funny().chestChance, v -> funny().chestChance = v);
        all.put("funny", funny);

        return all;
    }

    private static void add(Map<String, IntSetting> target, String category, String key,
                            int min, int max, IntSupplier get, IntConsumer set) {
        target.put(key, new IntSetting(category, key, min, max, get, set));
    }

    public static void setFunny(boolean value) {
        get().funny.enabled = value;
        save();
    }

    public static void load() {
        Path path = configPath();
        XiaohezConfig loaded = null;

        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, XiaohezConfig.class);
            } catch (Exception exception) {
                XiaohezMod.LOGGER.warn("Could not read {}, falling back to defaults", path, exception);
            }
        }

        instance = loaded == null ? new XiaohezConfig() : loaded;

        // 2.x 扁平键迁移到分类结构。
        if (instance.legacyQiRange != null) {
            instance.qi.range = instance.legacyQiRange;
        }
        if (instance.legacyQiInterval != null) {
            instance.qi.effectIntervalTicks = instance.legacyQiInterval;
        }
        if (instance.legacyQiDuration != null) {
            instance.qi.effectDurationTicks = instance.legacyQiDuration;
        }
        instance.legacyQiRange = null;
        instance.legacyQiInterval = null;
        instance.legacyQiDuration = null;

        clampAll();

        if (!Files.exists(path)) {
            save();
        }
    }

    /** 把每个配置项夹回它自己的合法区间。 */
    private static void clampAll() {
        for (Map<String, IntSetting> category : SETTINGS.values()) {
            for (IntSetting setting : category.values()) {
                int value = clamp(setting.get().getAsInt(), setting.min(), setting.max());
                setting.set().accept(value);
            }
        }
    }

    public static void save() {
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(get(), writer);
            }
        } catch (IOException exception) {
            XiaohezMod.LOGGER.warn("Could not save {}", path, exception);
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
