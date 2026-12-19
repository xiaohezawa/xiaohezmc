package bck.xahz.fabricmc.demo.def;

import bck.xahz.fabricmc.demo.def.block.ModBlocks;
import bck.xahz.fabricmc.demo.def.command.XhzCommand;
import bck.xahz.fabricmc.demo.def.funny.FunnyMode;
import bck.xahz.fabricmc.demo.def.enchantment.ModEnchantments;
import bck.xahz.fabricmc.demo.def.funny.FunnyChestFeature;
import bck.xahz.fabricmc.demo.def.config.XiaohezConfig;
import bck.xahz.fabricmc.demo.def.effect.InstantDeathEffect;
import bck.xahz.fabricmc.demo.def.effect.ModEffects;
import bck.xahz.fabricmc.demo.def.entity.ModEntities;
import bck.xahz.fabricmc.demo.def.item.ModItemGroups;
import bck.xahz.fabricmc.demo.def.loot.EndLoot;
import bck.xahz.fabricmc.demo.def.enderman.EndermanTaming;
import bck.xahz.fabricmc.demo.def.item.ModItems;
import bck.xahz.fabricmc.demo.def.network.ModPackets;
import bck.xahz.fabricmc.demo.def.wand.ManaManager;
import bck.xahz.fabricmc.demo.def.wand.ModSpells;
import bck.xahz.fabricmc.demo.def.life.DauntlessEvents;
import bck.xahz.fabricmc.demo.def.life.LifeGemEvents;
import bck.xahz.fabricmc.demo.def.potion.ModPotions;
import bck.xahz.fabricmc.demo.def.recipe.ModCraftingRecipes;
import bck.xahz.fabricmc.demo.def.recipe.ModRecipes;
import bck.xahz.fabricmc.demo.def.village.ModVillagers;
import bck.xahz.fabricmc.demo.def.village.VillagerBarter;
import bck.xahz.fabricmc.demo.def.waterproof.WaterproofEvents;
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
        ModEnchantments.init();
        ModEntities.init();
        ModItems.init();
        ModItemGroups.init();
        ModSpells.init();
        FunnyMode.init();
        ManaManager.init();
        ModPackets.registerServer();
        ModPotions.init();
        ModRecipes.init();
        ModBlocks.init();
        FunnyChestFeature.init();
        ModVillagers.init();
        VillagerBarter.init();
        LifeGemEvents.init();
        DauntlessEvents.init();
        InstantDeathEffect.init();
        WaterproofEvents.init();
        ModCraftingRecipes.init();
        EndLoot.init();
        EndermanTaming.init();
        bck.xahz.fabricmc.demo.def.wand.SpellXp.init();
        bck.xahz.fabricmc.demo.def.world.VolandoGeneration.init();
        bck.xahz.fabricmc.demo.def.world.VolandoPortal.init();
        bck.xahz.fabricmc.demo.def.command.PortalTestCommand.register();
        XhzCommand.register();
        LOGGER.info("XiaohezMC loaded.");
    }
}
