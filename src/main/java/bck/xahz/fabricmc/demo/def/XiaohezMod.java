package bck.xahz.fabricmc.demo.def;

import bck.xahz.fabricmc.demo.def.command.XhzCommand;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import bck.xahz.fabricmc.demo.def.entity.ModEntities;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class XiaohezMod implements ModInitializer {
    public static final String MOD_ID = "xiaohez";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        XiaohezConfig.load();
        ModEffects.init();
        ModEntities.init();
        ModItems.init();
        XhzCommand.register();
        LOGGER.info("XiaohezMC loaded.");
    }
}
