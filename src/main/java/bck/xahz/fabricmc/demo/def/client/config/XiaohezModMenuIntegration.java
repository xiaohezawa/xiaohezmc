package bck.xahz.fabricmc.demo.def.client.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Mod Menu 的「配置」按钮入口。只有装了 Mod Menu 才会加载这个类。
 */
public class XiaohezModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return XiaohezConfigScreen::create;
    }
}
