package bck.xahz.fabricmc.demo.def.damage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;

/**
 * Fruit 的范围伤害源：继承原版 {@link DamageSource}，只改死亡提示。
 *
 * <p>和肉棒剑一样借用原版的 {@code minecraft:magic} 伤害类型——它在原版就属于
 * {@code #minecraft:bypasses_armor}，所以「每个生物扣 50 血」是实打实的 50 点，不会被护甲吃掉。</p>
 */
public class FruitDamageSource extends DamageSource {
    public FruitDamageSource(RegistryEntry<DamageType> type, Entity attacker) {
        super(type, attacker);
    }

    @Override
    public Text getDeathMessage(LivingEntity entity) {
        Entity attacker = this.getAttacker();
        String key = attacker == null ? "death.attack.xiaohez.fruit" : "death.attack.xiaohez.fruit.player";
        return Text.translatable(key, entity.getDisplayName(), attacker == null ? "" : attacker.getDisplayName());
    }
}
