package bck.xahz.fabricmc.demo.def.enchantment;

import bck.xahz.fabricmc.demo.def.XiaohezMod;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEnchantments {
    /** 祛魔：1~5 级，每次命中按等级抵挡模组魔法伤害。 */
    public static final Enchantment MAGIC_WARD = new MagicWardEnchantment();

    private ModEnchantments() {
    }

    public static void init() {
        Registry.register(Registries.ENCHANTMENT, XiaohezMod.id("magic_ward"), MAGIC_WARD);
    }
}
