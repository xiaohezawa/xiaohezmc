package bck.xahz.fabricmc.demo.def.damage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;

/**
 * 肉棒剑的护甲穿透伤害源：继承原版 {@link DamageSource}，只改死亡提示。
 *
 * <p>伤害类型借用原版瞬间伤害那一支（{@code minecraft:magic}），它在原版就已经被标进
 * {@code #minecraft:bypasses_armor}，所以伤害天然无视护甲，不需要额外造一个伤害类型、
 * 也不用去覆盖原版的标签文件。</p>
 */
public class MeatSwordDamageSource extends DamageSource {
    public MeatSwordDamageSource(RegistryEntry<DamageType> type, Entity attacker) {
        super(type, attacker);
    }

    @Override
    public Text getDeathMessage(LivingEntity entity) {
        Entity attacker = this.getAttacker();
        String key = attacker == null ? "death.attack.xiaohez.meat_sword" : "death.attack.xiaohez.meat_sword.player";
        return Text.translatable(key, entity.getDisplayName(), attacker == null ? "" : attacker.getDisplayName());
    }
}
