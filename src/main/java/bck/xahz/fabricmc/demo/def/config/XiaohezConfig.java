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

/**
 * Tiny JSON config stored at {@code config/xiaohez.json}.
 */
public final class XiaohezConfig {
    public static final int DEFAULT_QI_RANGE = 5;
    public static final int MIN_QI_RANGE = 1;
    public static final int MAX_QI_RANGE = 128;

    /** Damage interval of qi_effect, in ticks. Default 40 ticks = 2 seconds. */
    public static final int DEFAULT_QI_EFFECT_INTERVAL_TICKS = 40;
    public static final int MIN_QI_EFFECT_INTERVAL_TICKS = 1;
    public static final int MAX_QI_EFFECT_INTERVAL_TICKS = 1200;

    /** Duration of qi_effect when applied, in ticks. Default 60 ticks = 3 seconds. */
    public static final int DEFAULT_QI_EFFECT_DURATION_TICKS = 60;
    public static final int MIN_QI_EFFECT_DURATION_TICKS = 1;
    public static final int MAX_QI_EFFECT_DURATION_TICKS = 72000;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "xiaohez.json";

    private static XiaohezConfig instance;

    /**
     * Radius in blocks around a qi entity that triggers the effects.
     */
    @SerializedName("qi_range")
    private int qiRange = DEFAULT_QI_RANGE;

    /**
     * How often qi_effect deals damage while active, in ticks.
     */
    @SerializedName("qi_effect_interval_ticks")
    private int qiEffectIntervalTicks = DEFAULT_QI_EFFECT_INTERVAL_TICKS;

    /**
     * How long qi_effect lasts when (re)applied by a qi entity, in ticks.
     */
    @SerializedName("qi_effect_duration_ticks")
    private int qiEffectDurationTicks = DEFAULT_QI_EFFECT_DURATION_TICKS;

    private XiaohezConfig() {
    }

    public static XiaohezConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static int getQiRange() {
        return get().qiRange;
    }

    public static void setQiRange(int value) {
        get().qiRange = clamp(value, MIN_QI_RANGE, MAX_QI_RANGE);
        save();
    }

    public static int getQiEffectIntervalTicks() {
        return get().qiEffectIntervalTicks;
    }

    public static void setQiEffectIntervalTicks(int value) {
        get().qiEffectIntervalTicks = clamp(value, MIN_QI_EFFECT_INTERVAL_TICKS, MAX_QI_EFFECT_INTERVAL_TICKS);
        save();
    }

    public static int getQiEffectDurationTicks() {
        return get().qiEffectDurationTicks;
    }

    public static void setQiEffectDurationTicks(int value) {
        get().qiEffectDurationTicks = clamp(value, MIN_QI_EFFECT_DURATION_TICKS, MAX_QI_EFFECT_DURATION_TICKS);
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
        instance.qiRange = clamp(instance.qiRange, MIN_QI_RANGE, MAX_QI_RANGE);
        instance.qiEffectIntervalTicks = clamp(instance.qiEffectIntervalTicks,
                MIN_QI_EFFECT_INTERVAL_TICKS, MAX_QI_EFFECT_INTERVAL_TICKS);
        instance.qiEffectDurationTicks = clamp(instance.qiEffectDurationTicks,
                MIN_QI_EFFECT_DURATION_TICKS, MAX_QI_EFFECT_DURATION_TICKS);

        if (!Files.exists(path)) {
            save();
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
