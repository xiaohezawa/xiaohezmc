package bck.xahz.fabricmc.demo.def.client.config;

import bck.xahz.fabricmc.demo.def.client.PrankResourcePack;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.Map;

/**
 * Cloth Config 生成的总设置界面，只在客户端加载。
 *
 * <p>控件直接来自 {@link XiaohezConfig#settings()}，也就是 {@code /xhz config} 用的同一张键表，
 * 所以界面里能改的东西和命令能改的东西永远一致；保存时调用 {@link XiaohezConfig#save()}，
 * 写回同一份 {@code config/xiaohez.json}。</p>
 */
public final class XiaohezConfigScreen {
    private XiaohezConfigScreen() {
    }

    public static Screen create(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.translatable("xiaohez.config.title"))
                .setSavingRunnable(() -> {
                    XiaohezConfig.save();
                    // 整蛊模式开关会决定假贴图资源包挂不挂上。
                    PrankResourcePack.syncAndReload();
                });

        ConfigEntryBuilder entries = builder.entryBuilder();

        // funny.enabled 是布尔开关，不在整型键表里（命令是 /xhz config funny enabled <true|false>）。
        ConfigCategory funnyCategory = builder.getOrCreateCategory(Text.translatable("xiaohez.config.category.funny"));
        funnyCategory.addEntry(entries
                .startBooleanToggle(Text.literal("enabled"), XiaohezConfig.funny().enabled)
                .setDefaultValue(false)
                .setTooltip(Text.literal("/xhz config funny enabled <true|false>"))
                .setSaveConsumer(value -> XiaohezConfig.funny().enabled = value)
                .build());

        for (Map.Entry<String, Map<String, XiaohezConfig.IntSetting>> group : XiaohezConfig.settings().entrySet()) {
            String category = group.getKey();
            ConfigCategory target = builder.getOrCreateCategory(
                    Text.translatable("xiaohez.config.category." + category));
            for (XiaohezConfig.IntSetting setting : group.getValue().values()) {
                int current = setting.get().getAsInt();
                target.addEntry(entries
                        .startIntSlider(Text.literal(setting.key()), current, setting.min(), setting.max())
                        .setDefaultValue(current)
                        .setTooltip(Text.literal("/xhz config " + category + " " + setting.key()
                                + " <" + setting.min() + "~" + setting.max() + ">"))
                        .setSaveConsumer(setting.set()::accept)
                        .build());
            }
        }
        return builder.build();
    }
}
