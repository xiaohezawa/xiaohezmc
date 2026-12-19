package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * 圆石护甲材质：护甲值总和 13（皮革 7、铁 15，正好夹在中间），耐久倍率取 10（皮革 5、铁 15 之间）。
 *
 * <p>贴图层名固定是 {@code stone}。原版 {@code HumanoidArmorLayer#getArmorLocation} 是用
 * {@code new ResourceLocation(String)} 拼路径的（只有一个参数的构造器，命名空间默认
 * {@code minecraft}），所以客户端找的是
 * {@code assets/minecraft/textures/models/armor/stone_layer_1.png} 与 {@code _layer_2.png}——
 * 放在 {@code assets/xiaohez/} 下是找不到的，穿上会变成紫黑缺失贴图。</p>
 */
public final class StoneArmorMaterial implements ArmorMaterial {
    public static final StoneArmorMaterial INSTANCE = new StoneArmorMaterial();

    /** 耐久倍率：皮革 5、铁 15，这里取中间的 10。 */
    private static final int DURABILITY_MULTIPLIER = 10;

    private StoneArmorMaterial() {
    }

    @Override
    public int getDurability(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 11 * DURABILITY_MULTIPLIER;
            case CHESTPLATE -> 16 * DURABILITY_MULTIPLIER;
            case LEGGINGS -> 15 * DURABILITY_MULTIPLIER;
            case BOOTS -> 13 * DURABILITY_MULTIPLIER;
        };
    }

    /** 头盔 2 / 胸甲 5 / 护腿 4 / 靴子 2，合计 13（皮革 7、铁 15）。 */
    @Override
    public int getProtection(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 2;
            case CHESTPLATE -> 5;
            case LEGGINGS -> 4;
            case BOOTS -> 2;
        };
    }

    /** 附魔性：皮革 15、铁 9，取中间的 12。 */
    @Override
    public int getEnchantability() {
        return 12;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ITEM_ARMOR_EQUIP_GENERIC;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.ofItems(Items.COBBLESTONE);
    }

    @Override
    public String getName() {
        return "stone";
    }

    @Override
    public float getToughness() {
        return 0.0F;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
