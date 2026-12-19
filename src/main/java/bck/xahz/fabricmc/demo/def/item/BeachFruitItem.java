package bck.xahz.fabricmc.demo.def.item;

import net.minecraft.item.ItemStack;

/**
 * 热带水果（{@code xiaohez:beach_fruit}）：1 个 Fruit + 8 个沙子合成，
 * 继承 {@link FruitItem}，除了伤害拉到 500 之外和 Fruit 一模一样
 * （同样的前方锥形范围、无视护甲、击退、冷却、爆炸音效）。
 */
public class BeachFruitItem extends FruitItem {
    /** 每个目标扣的血量。 */
    public static final float DAMAGE = 500.0F;

    public BeachFruitItem(Settings settings) {
        super(settings);
    }

    @Override
    public float getAoeDamage() {
        return DAMAGE;
    }

    /** 和原版附魔金苹果一样带附魔光效（贴图本身就是金苹果 + 光效）。 */
    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }
}
