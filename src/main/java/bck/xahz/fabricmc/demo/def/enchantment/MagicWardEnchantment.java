package bck.xahz.fabricmc.demo.def.enchantment;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentTarget;
import net.minecraft.entity.EquipmentSlot;

/** 祛魔：给头盔/胸甲/护腿/靴子附，每件按等级替穿戴者挡下模组魔法伤害。 */
public class MagicWardEnchantment extends Enchantment {
    /** 每个等级每次命中最多挡下多少点（下标 = 等级）。 */
    public static final int[] BLOCK_PER_LEVEL = {0, 50, 125, 200, 300, 500};

    public MagicWardEnchantment() {
        super(Rarity.RARE, EnchantmentTarget.ARMOR,
                new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET});
    }

    @Override
    public int getMaxLevel() {
        return BLOCK_PER_LEVEL.length - 1;
    }

    @Override
    public int getMinPower(int level) {
        return 10 + (level - 1) * 11;
    }

    @Override
    public int getMaxPower(int level) {
        return getMinPower(level) + 22;
    }

    @Override
    public boolean isTreasure() {
        return false;
    }

    @Override
    public boolean isAvailableForEnchantedBookOffer() {
        return true;
    }

    @Override
    public boolean isAvailableForRandomSelection() {
        return true;
    }
}
